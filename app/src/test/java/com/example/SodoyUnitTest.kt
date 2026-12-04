package com.example

import com.example.domain.model.RouteDay
import com.example.utils.AdminSecurityManager
import com.example.utils.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SodoyUnitTest {

    @Test
    fun `exact six routes match Saturday through Thursday`() {
        val routes = RouteDay.ALL_ROUTES
        assertEquals(6, routes.size)
        assertEquals(
            listOf("Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday"),
            routes.map { it.routeName }
        )
    }

    @Test
    fun `admin security verifies password and locks cleanly`() {
        val security = AdminSecurityManager()
        assertFalse(security.isUnlocked.value)
        assertFalse(security.verifyPassword("wrong"))
        assertFalse(security.isUnlocked.value)
        assertTrue(security.verifyPassword("544154Ariful"))
        assertTrue(security.isUnlocked.value)
        security.lock()
        assertFalse(security.isUnlocked.value)
    }

    @Test
    fun `bangladesh phone validation and normalization work`() {
        assertTrue(FormatUtils.isValidBdPhone("01711223344"))
        assertTrue(FormatUtils.isValidBdPhone("+8801819-334455"))
        assertEquals("01819334455", FormatUtils.normalizeBdPhone("+8801819-334455"))
        assertFalse(FormatUtils.isValidBdPhone("12345"))
        assertFalse(FormatUtils.isValidBdPhone("01111223344"))
    }
}
