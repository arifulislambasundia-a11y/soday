package com.example

import com.example.data.local.entity.MotivationalQuoteEntity
import com.example.data.local.entity.RouteScheduleOverrideEntity
import com.example.data.repository.SodoyRepository
import com.example.domain.model.QuoteDisplayMode
import com.example.domain.model.RouteDay
import com.example.domain.model.ShopProximityStatus
import com.example.utils.AdminSecurityManager
import com.example.utils.FormatUtils
import com.example.utils.LocationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class SodoyUnitTest {

    @Test
    fun `exact six routes match Saturday through Thursday`() {
        val routes = RouteDay.ALL_ROUTES
        assertEquals(6, routes.size)
        assertEquals(
            listOf("Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday"),
            routes.map { it.routeName }
        )
        assertEquals(
            listOf("Route 01", "Route 02", "Route 03", "Route 04", "Route 05", "Route 06"),
            routes.map { it.routeNumber }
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

    @Test
    fun `haversine distance proximity classification and bangla formatting work accurately`() {
        val samePoint = LocationHelper.haversineMeters(23.8069, 90.3687, 23.8069, 90.3687)
        assertEquals(0.0, samePoint, 0.01)

        // ~111m latitude delta (0.001 degree)
        val approx111m = LocationHelper.haversineMeters(23.8069, 90.3687, 23.8079, 90.3687)
        assertTrue(approx111m in 105.0..120.0)

        assertEquals(ShopProximityStatus.NEARBY, LocationHelper.classifyProximity(95.0, 100))
        assertEquals(ShopProximityStatus.UPCOMING, LocationHelper.classifyProximity(180.0, 100))
        assertEquals(ShopProximityStatus.FAR, LocationHelper.classifyProximity(900.0, 100))
        assertEquals(ShopProximityStatus.FAR, LocationHelper.classifyProximity(null, 100))

        assertEquals("১২০ মিটার", LocationHelper.formatBanglaDistance(120.0))
        assertEquals("১.৫০ কিমি", LocationHelper.formatBanglaDistance(1500.0))
    }

    @Test
    fun `automatic daily route selection maps Saturday to Thursday and Friday holiday plus overrides`() {
        val epoch = 20500L

        val satState = SodoyRepository.resolveTodayRouteState(emptyList(), epoch, Calendar.SATURDAY)
        assertFalse(satState.isHoliday)
        assertEquals(RouteDay.SATURDAY, satState.activeRoute)

        val thuState = SodoyRepository.resolveTodayRouteState(emptyList(), epoch, Calendar.THURSDAY)
        assertFalse(thuState.isHoliday)
        assertEquals(RouteDay.THURSDAY, thuState.activeRoute)

        val friState = SodoyRepository.resolveTodayRouteState(emptyList(), epoch, Calendar.FRIDAY)
        assertTrue(friState.isHoliday)
        assertNull(friState.scheduledRoute)

        // Admin overrides Friday to Route 03 (Monday route)
        val specialFriday = SodoyRepository.resolveTodayRouteState(
            overrides = listOf(
                RouteScheduleOverrideEntity(
                    dateEpochDay = epoch,
                    assignedRouteName = RouteDay.MONDAY.routeName,
                    isHoliday = false,
                    note = "ঈদ উপলক্ষে বিশেষ ডেলিভারি"
                )
            ),
            epochDay = epoch,
            dayOfWeek = Calendar.FRIDAY
        )
        assertFalse(specialFriday.isHoliday)
        assertTrue(specialFriday.isAdminOverridden)
        assertEquals(RouteDay.MONDAY, specialFriday.activeRoute)

        // Admin declares Saturday as holiday
        val holidaySaturday = SodoyRepository.resolveTodayRouteState(
            overrides = listOf(
                RouteScheduleOverrideEntity(
                    dateEpochDay = epoch,
                    assignedRouteName = null,
                    isHoliday = true,
                    note = "সরকারি ছুটি"
                )
            ),
            epochDay = epoch,
            dayOfWeek = Calendar.SATURDAY
        )
        assertTrue(holidaySaturday.isHoliday)
        assertTrue(holidaySaturday.isAdminOverridden)
    }

    @Test
    fun `motivational quote selector cycles sequentially and avoids immediate repeat in random mode`() {
        val quotes = listOf(
            MotivationalQuoteEntity(id = 1L, text = "উক্তি ১", sortOrder = 1),
            MotivationalQuoteEntity(id = 2L, text = "উক্তি ২", sortOrder = 2),
            MotivationalQuoteEntity(id = 3L, text = "উক্তি ৩", sortOrder = 3)
        )

        val first = SodoyRepository.selectQuoteCandidate(quotes, null, QuoteDisplayMode.SEQUENTIAL)
        val second = SodoyRepository.selectQuoteCandidate(quotes, first?.id, QuoteDisplayMode.SEQUENTIAL)
        val third = SodoyRepository.selectQuoteCandidate(quotes, second?.id, QuoteDisplayMode.SEQUENTIAL)
        val wrapped = SodoyRepository.selectQuoteCandidate(quotes, third?.id, QuoteDisplayMode.SEQUENTIAL)

        assertEquals(1L, first?.id)
        assertEquals(2L, second?.id)
        assertEquals(3L, third?.id)
        assertEquals(1L, wrapped?.id)

        val randomPick = SodoyRepository.selectQuoteCandidate(quotes, 2L, QuoteDisplayMode.RANDOM) { 0 }
        assertNotEquals(2L, randomPick?.id)
    }

    @Test
    fun `admin security stays unlocked during external picker flow and expires after inactivity timeout`() {
        var now = 1_000_000L
        val security = AdminSecurityManager(sessionPrefs = null, clock = { now })

        assertTrue(security.verifyPassword("544154Ariful"))
        assertTrue(security.isUnlocked.value)

        // Launch Gallery / Camera external picker
        security.beginExternalFlow()
        assertTrue(security.isExternalFlowActive())

        // Even if user spends 6 minutes browsing Gallery photos, external flow keeps session valid
        now += 6 * 60 * 1000L
        assertTrue(security.checkSessionValid())
        assertTrue(security.isUnlocked.value)

        // Returning from Gallery refreshes activity timestamp and ends external flow
        security.endExternalFlow()
        assertFalse(security.isExternalFlowActive())
        assertTrue(security.checkSessionValid())

        // After 5+ minutes of true inactivity (outside external flow), session locks automatically
        now += 5 * 60 * 1000L + 1L
        assertFalse(security.checkSessionValid())
        assertFalse(security.isUnlocked.value)
    }

    @Test
    fun `admin security restores via SavedStateHandle and revokes cleanly when edit session ends`() {
        var now = 2_000_000L
        val security = AdminSecurityManager(sessionPrefs = null, clock = { now })

        // Cold start must remain locked
        assertFalse(security.isUnlocked.value)

        // Ignored when SavedStateHandle flag is false
        security.restoreFromSavedState(false)
        assertFalse(security.isUnlocked.value)

        // Restores active edit session after Activity recreation (e.g. gallery return / config change)
        security.restoreFromSavedState(true)
        assertTrue(security.isUnlocked.value)
        assertTrue(security.checkSessionValid())

        // External picker launched inside restored edit session stays authorized
        security.beginExternalFlow()
        assertTrue(security.isExternalFlowActive())
        now += 2 * 60 * 1000L
        assertTrue(security.checkSessionValid())
        security.endExternalFlow()
        assertTrue(security.isUnlocked.value)

        // Leaving ProductEditScreen revokes session authorization
        security.lock()
        assertFalse(security.isUnlocked.value)
        assertFalse(security.checkSessionValid())
    }
}
