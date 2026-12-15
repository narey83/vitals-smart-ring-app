package uk.co.r99vitals

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * The battery warnings are small decisions made over and over on every battery answer. What goes
 * wrong quietly is repetition or silence — a warning on every two-minute poll, or one that never
 * re-arms after the ring has been charged — so that is what is tested here, without a ring.
 */
@RunWith(RobolectricTestRunner::class)
class BatteryAlertsTest {

    private fun prefs() =
        RuntimeEnvironment.getApplication().getSharedPreferences("ring", Context.MODE_PRIVATE)

    @Before fun clear() = prefs().edit().clear().apply()

    @Test fun `both levels default to something useful and survive a round trip`() {
        assertEquals(BatteryAlerts(20, 0), BatteryAlerts.read(prefs()))
        BatteryAlerts(35, 90).write(prefs())
        assertEquals(BatteryAlerts(35, 90), BatteryAlerts.read(prefs()))
    }

    /** A corrupt or old preference must not turn a warning into one per poll. */
    @Test fun `a stored value outside the range is clamped on reading`() {
        prefs().edit().putInt("batteryLow", 140).putInt("batteryCharged", -8).apply()
        assertEquals(BatteryAlerts(100, 0), BatteryAlerts.read(prefs()))
    }

    @Test fun `the low warning fires below the level, once, and not while charging`() {
        assertFalse(BatteryWarnings.lowDue(25, false, 20, false))
        assertTrue(BatteryWarnings.lowDue(20, false, 20, false))
        assertTrue(BatteryWarnings.lowDue(0, false, 20, false))
        assertFalse(BatteryWarnings.lowDue(19, false, 20, true))
        assertFalse(BatteryWarnings.lowDue(19, true, 20, false))
    }

    @Test fun `the charged warning fires when the target is reached, once, and only while charging`() {
        assertFalse(BatteryWarnings.chargedDue(89, true, 90, false))
        assertTrue(BatteryWarnings.chargedDue(90, true, 90, false))
        assertTrue(BatteryWarnings.chargedDue(100, true, 90, false))
        assertFalse(BatteryWarnings.chargedDue(90, true, 90, true))
        assertFalse(BatteryWarnings.chargedDue(90, false, 90, false))
    }

    @Test fun `zero means off for either warning`() {
        assertFalse(BatteryWarnings.lowDue(0, false, 0, false))
        assertFalse(BatteryWarnings.chargedDue(100, true, 0, false))
    }

    @Test fun `an episode re-arms only when the level crosses back`() {
        assertFalse(BatteryWarnings.clearLow(19, false, 20))
        assertTrue(BatteryWarnings.clearLow(19, true, 20))
        assertTrue(BatteryWarnings.clearLow(21, false, 20))
        assertFalse(BatteryWarnings.clearCharged(91, true, 90))
        assertTrue(BatteryWarnings.clearCharged(91, false, 90))
        assertTrue(BatteryWarnings.clearCharged(89, true, 90))
    }

    /** The extremes are also how the two paths are checked quickly against a real ring. */
    @Test fun `the extremes can be used to check both warnings at once`() {
        assertTrue(BatteryWarnings.lowDue(100, false, 100, false))
        assertTrue(BatteryWarnings.chargedDue(1, true, 1, false))
        assertFalse(BatteryWarnings.lowDue(100, true, 100, false))
        assertFalse(BatteryWarnings.chargedDue(1, false, 1, false))
    }

    /**
     * The regression behind the review: the same frame carries the level and the charging state.
     * A low level arriving in the instant the ring goes on charge must not announce a flat ring —
     * the fresh charging state has to be part of the decision, not the one from the last answer.
     */
    @Test fun `a low ring going on the charger does not announce a low battery`() {
        val alerts = BatteryAlerts(low = 50, charged = 100)
        val justPlugged = BatteryWarnings.evaluate(20, true, alerts, lowAnnounced = false, chargedAnnounced = false)
        assertFalse(justPlugged.warnLow)
        assertFalse(justPlugged.lowAnnounced)
        assertFalse(justPlugged.warnCharged) // still below the charge target
        // Once the target is reached the charged warning takes over instead.
        val reached = BatteryWarnings.evaluate(100, true, alerts, lowAnnounced = false, chargedAnnounced = false)
        assertFalse(reached.warnLow)
        assertTrue(reached.warnCharged)
        assertTrue(reached.chargedAnnounced)
    }

    /** Charging also clears a low warning that had already been given, without repeating it. */
    @Test fun `charging re-arms an announced low warning without posting it again`() {
        val alerts = BatteryAlerts(low = 50, charged = 80)
        val outcome = BatteryWarnings.evaluate(85, true, alerts, lowAnnounced = true, chargedAnnounced = false)
        assertFalse(outcome.warnLow)
        assertFalse(outcome.lowAnnounced)
        assertTrue(outcome.warnCharged)
    }

    /** Unplugging clears the charge warning, so the next charge is a fresh episode. */
    @Test fun `unplugging re-arms an announced charge warning`() {
        val alerts = BatteryAlerts(low = 20, charged = 90)
        val outcome = BatteryWarnings.evaluate(95, false, alerts, lowAnnounced = false, chargedAnnounced = true)
        assertFalse(outcome.warnCharged)
        assertFalse(outcome.chargedAnnounced)
        assertFalse(outcome.warnLow)
    }
}
