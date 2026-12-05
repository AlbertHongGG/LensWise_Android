package com.lenswise.app.presentation.navigation

import com.lenswise.app.presentation.navigation.model.AppRoute
import com.lenswise.app.presentation.navigation.model.NavBackStack
import com.lenswise.app.presentation.navigation.model.NavEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavBackStackTest {

    @Test(expected = IllegalArgumentException::class)
    fun `empty initial entries throws IllegalArgumentException`() {
        NavBackStack(emptyList())
    }

    @Test
    fun `root entry cannot be popped and canPop is false`() {
        val stack = NavBackStack(listOf(NavEntry(route = AppRoute.Scanner)))
        assertFalse(stack.canPop)
        assertNull(stack.pop())
        assertEquals(1, stack.entries.size)
        assertEquals(AppRoute.Scanner, stack.topEntry.route)
    }

    @Test
    fun `pushing duplicate route types creates distinct NavEntry ids`() {
        val stack = NavBackStack(listOf(NavEntry(route = AppRoute.Scanner)))
        val first = stack.push(AppRoute.ApiLogDetail("log-1"))
        val second = stack.push(AppRoute.ApiLogDetail("log-2"))

        assertNotEquals(first.id, second.id)
        assertEquals(3, stack.entries.size)
        assertTrue(stack.canPop)
    }

    @Test
    fun `pop removes top entry and returns removed entry for state cleanup`() {
        val stack = NavBackStack(listOf(NavEntry(route = AppRoute.Scanner)))
        val historyEntry = stack.push(AppRoute.History)
        val detailEntry = stack.push(AppRoute.ApiLogDetail("log-1"))

        val popped = stack.pop()
        assertEquals(detailEntry, popped)
        assertEquals(historyEntry, stack.topEntry)
        assertEquals(2, stack.entries.size)
    }

    @Test
    fun `replace swaps top entry with new id and returns replaced entry`() {
        val stack = NavBackStack(listOf(NavEntry(route = AppRoute.Scanner)))
        val oldTop = stack.push(AppRoute.ApiLog)

        val replaced = stack.replace(AppRoute.History)
        assertEquals(oldTop, replaced)
        assertEquals(2, stack.entries.size)
        assertEquals(AppRoute.History, stack.topEntry.route)
        assertNotEquals(oldTop.id, stack.topEntry.id)
    }

    @Test
    fun `visibleEntries keeps at most windowSize trailing entries`() {
        val stack = NavBackStack(listOf(NavEntry(route = AppRoute.Scanner)))
        val history = stack.push(AppRoute.History)
        val detail = stack.push(AppRoute.ApiLogDetail("log-1"))

        val visible = stack.visibleEntries(windowSize = 2)
        assertEquals(listOf(history, detail), visible)
    }
}
