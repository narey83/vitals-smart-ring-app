package uk.co.r99vitals

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * The two battery warnings the wearer can set, both percentages from 0 to 100.
 *
 * Zero means "Off" rather than a level: a ring at 0% is too late to warn about, and a charge
 * target of 0% would fire the moment the charger was noticed. The wheel shows 0 as "Off", so
 * the settings never ask for a number the wearer did not mean.
 */
data class BatteryAlerts(
    /** Warn once when the ring falls to this level or below while off the charger. */
    val low: Int = 20,
    /**
     * Warn once when the ring reaches this level while on the charger.
     *
     * Off until set: existing wearers did not ask for a new interruption, and a fully charged ring
     * is not a problem the way a nearly flat one is.
     */
    val charged: Int = 0
) {
    init {
        require(low in 0..100) { "low must be 0..100, was $low" }
        require(charged in 0..100) { "charged must be 0..100, was $charged" }
    }

    fun write(prefs: SharedPreferences) = prefs.edit { putInt("batteryLow", low).putInt("batteryCharged", charged) }

    companion object {
        // A value written by a version that did not have these settings is clamped rather than
        // trusted, so a corrupt preference cannot turn either warning into a per-poll annoyance.
        fun read(prefs: SharedPreferences) = BatteryAlerts(
            low = prefs.getInt("batteryLow", 20).coerceIn(0, 100),
            charged = prefs.getInt("batteryCharged", 0).coerceIn(0, 100)
        )

        fun read(context: Context) = read(context.getSharedPreferences("ring", Context.MODE_PRIVATE))
    }
}

/**
 * The decision part of the battery warnings, kept pure so it can be tested without a ring.
 *
 * Each warning fires once per episode. An episode ends when the level crosses back: charging
 * clears a low warning, unplugging or falling below the target clears a charged one. The caller
 * keeps the two "announced" flags in SharedPreferences, so a collector restart does not announce
 * a warning that has already been given.
 */
object BatteryWarnings {
    /** The low level, including 0, which is the last warning there is still time to act on. */
    fun lowDue(percent: Int, charging: Boolean, threshold: Int, announced: Boolean): Boolean =
        threshold > 0 && !charging && percent in 0..threshold && !announced

    fun chargedDue(percent: Int, charging: Boolean, threshold: Int, announced: Boolean): Boolean =
        threshold > 0 && charging && percent >= threshold && !announced

    /** A low warning is re-armed once the ring is charging again or rises above the level. */
    fun clearLow(percent: Int, charging: Boolean, threshold: Int): Boolean =
        charging || percent > threshold

    /** A charged warning is re-armed once unplugged or the level has fallen below the target. */
    fun clearCharged(percent: Int, charging: Boolean, threshold: Int): Boolean =
        !charging || percent < threshold

    /** What a single battery answer leads to: which warnings to post and which flags to keep. */
    data class Outcome(
        val lowAnnounced: Boolean,
        val chargedAnnounced: Boolean,
        val warnLow: Boolean,
        val warnCharged: Boolean
    )

    /**
     * The whole decision for one answer, so the caller cannot evaluate a new percentage against a
     * stale charging state. [percent] and [charging] must both be the values from that answer.
     */
    fun evaluate(
        percent: Int,
        charging: Boolean,
        alerts: BatteryAlerts,
        lowAnnounced: Boolean,
        chargedAnnounced: Boolean
    ): Outcome {
        val low = lowAnnounced && !clearLow(percent, charging, alerts.low)
        val charged = chargedAnnounced && !clearCharged(percent, charging, alerts.charged)
        val warnLow = lowDue(percent, charging, alerts.low, low)
        val warnCharged = chargedDue(percent, charging, alerts.charged, charged)
        return Outcome(low || warnLow, charged || warnCharged, warnLow, warnCharged)
    }
}
