package uk.co.r99vitals

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * How often the collector runs a measurement purely to learn whether the ring is on a finger.
 *
 * This is the one thing Vitals does that costs the ring's sensor on a steady schedule: every probe
 * turns the optical sensor on, so the cadence is a direct trade between noticing a worn/unworn
 * change quickly and sparing the ring's battery. All active modes keep the same shape — eight fast
 * probes after a connection or a change, then a steady interval three times as long — and differ
 * only by a factor of two per step from [Fast].
 *
 * [Off] drops the probe altogether, as the collector did before wear detection was added: the
 * wearer's charging state is the only record left, so a ring taken off a finger may keep taking
 * readings of the case until it goes on charge or the mode is changed.
 */
enum class WearProbeMode(
    val fastMs: Long,
    val steadyMs: Long,
    val windowMs: Long
) {
    Off(0L, 0L, 0L),
    /** Four times slower than [Fast]: ~480 probes a day while steady. */
    Eco(60_000L, 180_000L, 480_000L),
    /** Twice as slow as [Fast]: ~960 probes a day while steady. The default. */
    Balanced(30_000L, 90_000L, 240_000L),
    /** The original adaptive cadence: 15 s / 45 s, ~1,920 probes a day while steady. */
    Fast(15_000L, 45_000L, 120_000L);

    companion object {
        const val PREF = "wearProbe"
        val DEFAULT = Balanced

        /** An unknown or corrupt value falls back to the default rather than a busy loop. */
        fun read(prefs: SharedPreferences): WearProbeMode =
            prefs.getString(PREF, null)?.let { name ->
                runCatching { valueOf(name) }.getOrNull()
            } ?: DEFAULT

        fun read(context: Context): WearProbeMode =
            read(context.getSharedPreferences("ring", Context.MODE_PRIVATE))

        fun write(prefs: SharedPreferences, mode: WearProbeMode) =
            prefs.edit { putString(PREF, mode.name) }
    }
}

/** The scheduling decisions, kept pure so the cadence can be checked without a ring. */
object WearProbe {

    /** The first probe after the collector starts, or null when probing is off. */
    fun firstAsk(mode: WearProbeMode): Long? =
        if (mode == WearProbeMode.Off) null else mode.fastMs

    /**
     * Delay to the next probe: fast while inside [fastUntil], steady once it has passed, and null
     * when probing is off — a null means the caller must not schedule the next run at all.
     */
    fun interval(mode: WearProbeMode, now: Long, fastUntil: Long): Long? =
        when {
            mode == WearProbeMode.Off -> null
            now < fastUntil -> mode.fastMs
            else -> mode.steadyMs
        }

    /** How long probing stays fast after a connection or a wear-state change. */
    fun window(mode: WearProbeMode): Long = mode.windowMs

    /**
     * The wear state to start with. Off has no probe that could ever learn the ring is back on a
     * finger, so an old "off finger" flag must not be carried over and suppress every live vital.
     */
    fun initialWorn(mode: WearProbeMode, savedWorn: Boolean): Boolean =
        savedWorn || mode == WearProbeMode.Off

    /** Whether measurement results may change the wear state at all. */
    fun tracksWorn(mode: WearProbeMode): Boolean = mode != WearProbeMode.Off
}
