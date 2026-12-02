package io.scottmckenzie.brick.orientation

import android.content.res.Configuration
import io.scottmckenzie.brick.config.OrientationType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OrientationAndroidTest {
    @Test fun `portrait and landscape map to their types`() {
        assertEquals(OrientationType.PORTRAIT, OrientationAndroid.from(Configuration.ORIENTATION_PORTRAIT))
        assertEquals(OrientationType.LANDSCAPE, OrientationAndroid.from(Configuration.ORIENTATION_LANDSCAPE))
    }

    @Test fun `any other orientation maps to none`() {
        assertNull(OrientationAndroid.from(Configuration.ORIENTATION_UNDEFINED))
    }
}
