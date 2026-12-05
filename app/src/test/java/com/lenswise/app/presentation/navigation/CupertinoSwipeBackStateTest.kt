package com.lenswise.app.presentation.navigation

import com.lenswise.app.presentation.navigation.components.CupertinoMotionState
import com.lenswise.app.presentation.navigation.components.CupertinoSwipeBackState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CupertinoSwipeBackStateTest {

    @Test
    fun `push commits immediately when screenWidthPx is zero`() = runBlocking {
        val state = CupertinoSwipeBackState(CoroutineScope(Dispatchers.Unconfined))
        var commitCount = 0

        state.push { commitCount++ }

        assertEquals(1, commitCount)
        assertEquals(CupertinoMotionState.IDLE, state.motionState)
    }

    @Test
    fun `push is ignored while already transitioning`() = runBlocking {
        val state = CupertinoSwipeBackState(CoroutineScope(Dispatchers.Unconfined))
        state.screenWidthPx = 1080f
        assertTrue(state.onDragStart(canPop = true))
        assertTrue(state.isTransitioning)

        var commitCount = 0
        state.push { commitCount++ }

        assertEquals(0, commitCount)
        assertEquals(CupertinoMotionState.DRAGGING, state.motionState)
    }

    @Test
    fun `onDragStart rejects when canPop is false`() {
        val state = CupertinoSwipeBackState(CoroutineScope(Dispatchers.Unconfined))
        state.screenWidthPx = 1080f

        assertFalse(state.onDragStart(canPop = false))
        assertEquals(CupertinoMotionState.IDLE, state.motionState)
    }

    @Test
    fun `snapToIdle resets offset and motionState`() {
        val state = CupertinoSwipeBackState(CoroutineScope(Dispatchers.Unconfined))
        state.screenWidthPx = 1080f
        state.onDragStart(canPop = true)
        state.setDragOffset(300f)

        state.snapToIdle()

        assertEquals(0f, state.currentOffset, 0.001f)
        assertEquals(CupertinoMotionState.IDLE, state.motionState)
        assertFalse(state.isTransitioning)
    }
}
