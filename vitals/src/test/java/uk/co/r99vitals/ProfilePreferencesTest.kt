package uk.co.r99vitals

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ProfilePreferencesTest {
    @Test fun `profile edits preserve independent units and clear a previously chosen skin tone`() {
        val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("profile", Context.MODE_PRIVATE)
        val profile = Profile(
            name = "Alex", sex = Sex.Female, birthday = 7305, heightCm = 169, weightKg = 61,
            heightMetric = false, distanceMetric = true, weightUnit = WeightUnit.Kg,
            skinTone = SkinTone.entries.first()
        )
        profile.write(prefs)
        assertEquals(profile, Profile.read(prefs))

        val cleared = profile.copy(name = "", skinTone = null)
        cleared.write(prefs)
        assertEquals(cleared, Profile.read(prefs))
    }
}
