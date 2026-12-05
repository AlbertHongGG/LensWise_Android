package com.lenswise.app.presentation.navigation.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import com.lenswise.app.presentation.navigation.contract.CupertinoNavigator
import com.lenswise.app.presentation.navigation.contract.LocalCupertinoNavigator
import com.lenswise.app.presentation.navigation.model.AppRoute
import com.lenswise.app.presentation.navigation.model.NavBackStack
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

fun Modifier.touchShield(enabled: Boolean): Modifier = if (!enabled) this else {
    this.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            }
        }
    }
}

/**
 * 企業級 iOS 風格平滑向右滑動返回容器 (CupertinoSwipeBackContainer)。
 *
 * 核心架構保證：
 * 1. Keyed Layer Stack：以 [NavEntry.id] 為 Compose key 渲染可見視窗 (最多 2 層)，
 *    頁面於底層與頂層間切換時，Composition 與 SaveableStateProvider 永不搬移或銷毀。
 * 2. 雙層視口效果：底層 33% 視差位移 + 25% 漸變深色 Scrim 遮罩 + 強制觸控護盾。
 * 3. 根座標手勢引擎：掛載於宿主靜止根節點，嚴格 36dp 邊緣閾值與斜率檢測。
 */
@Composable
fun CupertinoSwipeBackContainer(
    backStack: NavBackStack,
    modifier: Modifier = Modifier,
    content: @Composable (route: AppRoute) -> Unit
) {
    val saveableStateHolder = rememberSaveableStateHolder()
    val scope = rememberCoroutineScope()
    val state = rememberCupertinoSwipeBackState(coroutineScope = scope)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenWidthPx = constraints.maxWidth.toFloat()
        state.screenWidthPx = screenWidthPx

        val navigator = remember(state, backStack, saveableStateHolder) {
            object : CupertinoNavigator {
                override fun push(route: AppRoute) {
                    scope.launch {
                        state.push { backStack.push(route) }
                    }
                }

                override fun pop() {
                    scope.launch {
                        state.pop(backStack.canPop) {
                            backStack.pop()?.let { popped ->
                                saveableStateHolder.removeState(popped.id)
                            }
                        }
                    }
                }

                override fun replace(route: AppRoute) {
                    scope.launch {
                        state.snapToIdle()
                        backStack.replace(route)?.let { replaced ->
                            saveableStateHolder.removeState(replaced.id)
                        }
                    }
                }
            }
        }

        // 系統返回鍵攔截 (BackHandler)
        BackHandler(enabled = backStack.canPop && !state.isTransitioning) {
            scope.launch {
                state.pop(backStack.canPop) {
                    backStack.pop()?.let { popped ->
                        saveableStateHolder.removeState(popped.id)
                    }
                }
            }
        }

        val visibleEntries = backStack.visibleEntries(windowSize = 2)
        val topRoute = backStack.topEntry.route

        val topTranslationX = state.currentOffset
        val progress = state.progress
        val underlyingTranslationX = -screenWidthPx * 0.33f * (1f - progress)
        val scrimAlpha = 0.25f * (1f - progress)

        CompositionLocalProvider(LocalCupertinoNavigator provides navigator) {
            // Layer 3: Keyed Layer Stack Viewport (最多渲染底層與頂層共 2 層)
            visibleEntries.forEachIndexed { index, entry ->
                val isTop = index == visibleEntries.lastIndex
                key(entry.id) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = if (isTop) topTranslationX else underlyingTranslationX
                            }
                            .touchShield(enabled = !isTop)
                    ) {
                        saveableStateHolder.SaveableStateProvider(key = entry.id) {
                            content(entry.route)
                        }

                        // 頂層左側 16dp 縱深立體陰影
                        if (isTop && topTranslationX > 0f) {
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .fillMaxHeight()
                                    .align(Alignment.CenterStart)
                                    .offset(x = (-16).dp)
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.22f)
                                            )
                                        )
                                    )
                            )
                        }

                        // 底層漸變深色 Scrim 遮罩
                        if (!isTop && scrimAlpha > 0.001f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = scrimAlpha))
                            )
                        }
                    }
                }
            }

            // Layer 2: Root-Level Input Engine (根座標手勢引擎)
            if ((backStack.canPop && topRoute.isSwipeBackEnabled) || state.isTransitioning) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(36.dp)
                        .align(Alignment.CenterStart)
                        .pointerInput(state, backStack, saveableStateHolder) {
                            val velocityTracker = VelocityTracker()
                            val edgeThresholdPx = 36.dp.toPx()
                            val touchSlop = viewConfiguration.touchSlop

                            coroutineScope {
                                while (isActive) {
                                    awaitPointerEventScope {
                                        val down = awaitFirstDown(
                                            requireUnconsumed = false,
                                            pass = PointerEventPass.Initial
                                        )
                                        if (
                                            down.position.x > edgeThresholdPx ||
                                            state.isTransitioning ||
                                            !backStack.canPop ||
                                            !backStack.topEntry.route.isSwipeBackEnabled
                                        ) {
                                            return@awaitPointerEventScope
                                        }

                                        val startX = down.position.x
                                        val startY = down.position.y
                                        velocityTracker.resetTracking()
                                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                                        var isGestureClaimed = false

                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break

                                                if (!change.pressed) {
                                                    if (isGestureClaimed) {
                                                        change.consume()
                                                        val velocityX = velocityTracker.calculateVelocity().x
                                                        launch {
                                                            state.onDragEnd(velocityX) {
                                                                backStack.pop()?.let { popped ->
                                                                    saveableStateHolder.removeState(popped.id)
                                                                }
                                                            }
                                                        }
                                                    }
                                                    break
                                                }

                                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                val totalDeltaX = change.position.x - startX
                                                val totalDeltaY = change.position.y - startY

                                                if (!isGestureClaimed) {
                                                    if (totalDeltaX > touchSlop && totalDeltaX > kotlin.math.abs(totalDeltaY) * 1.1f) {
                                                        isGestureClaimed = state.onDragStart(backStack.canPop)
                                                        if (isGestureClaimed) {
                                                            change.consume()
                                                            state.setDragOffset(totalDeltaX - touchSlop)
                                                        }
                                                    } else if (kotlin.math.abs(totalDeltaY) > touchSlop) {
                                                        break
                                                    }
                                                } else {
                                                    change.consume()
                                                    state.setDragOffset(totalDeltaX - touchSlop)
                                                }
                                            }
                                        } finally {
                                            if (isGestureClaimed && state.motionState == CupertinoMotionState.DRAGGING) {
                                                launch {
                                                    state.onDragCancel()
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                )
            }
        }
    }
}
