package com.lenswise.app.presentation.navigation.model

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * 導航堆疊狀態容器 (NavBackStack)。
 * 封裝不可變的 [entries] 列表與所有堆疊異動操作，保證：
 * 1. 堆疊永不為空（根路由受保護無法 pop）。
 * 2. 每次 pop / replace 精確回傳被移除的 [NavEntry]，供宿主清理 SaveableStateHolder。
 * 3. 純 Kotlin 實作，支援 100% JVM 單元測試與系統狀態還原。
 */
@Stable
class NavBackStack(
    initialEntries: List<NavEntry>
) {
    init {
        require(initialEntries.isNotEmpty()) { "NavBackStack must contain at least one root entry." }
    }

    var entries: List<NavEntry> by mutableStateOf(initialEntries)
        private set

    val topEntry: NavEntry
        get() = entries.last()

    val canPop: Boolean
        get() = entries.size > 1

    fun visibleEntries(windowSize: Int = 2): List<NavEntry> {
        require(windowSize > 0) { "windowSize must be positive." }
        return entries.takeLast(windowSize)
    }

    fun push(route: AppRoute): NavEntry {
        val newEntry = NavEntry(route = route)
        entries = entries + newEntry
        return newEntry
    }

    fun pop(): NavEntry? {
        if (entries.size <= 1) return null
        val popped = entries.last()
        entries = entries.dropLast(1)
        return popped
    }

    fun replace(route: AppRoute): NavEntry? {
        val replaced = entries.lastOrNull()
        val newEntry = NavEntry(route = route)
        entries = if (entries.size > 1) {
            entries.dropLast(1) + newEntry
        } else {
            listOf(newEntry)
        }
        return replaced
    }

    companion object {
        fun saver(): Saver<NavBackStack, ArrayList<NavEntry>> = Saver(
            save = { stack -> ArrayList(stack.entries) },
            restore = { saved ->
                NavBackStack(saved.ifEmpty { listOf(NavEntry(route = AppRoute.Scanner)) })
            }
        )
    }
}

@Composable
fun rememberNavBackStack(initialRoute: AppRoute = AppRoute.Scanner): NavBackStack {
    val stackSaver = remember { NavBackStack.saver() }
    return rememberSaveable(saver = stackSaver) {
        NavBackStack(listOf(NavEntry(route = initialRoute)))
    }
}
