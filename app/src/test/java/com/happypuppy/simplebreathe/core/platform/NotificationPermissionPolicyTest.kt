package com.happypuppy.simplebreathe.core.platform

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPermissionPolicyTest {

    @Test
    fun `does not request permission below API 33`() {
        assertFalse(
            shouldRequestNotificationPermission(
                sdkInt = 32,
                isAudioActive = true,
                isGranted = false,
                alreadyRequested = false,
            ),
        )
    }

    @Test
    fun `requests permission on API 33 when audio active and not granted or requested`() {
        assertTrue(
            shouldRequestNotificationPermission(
                sdkInt = 33,
                isAudioActive = true,
                isGranted = false,
                alreadyRequested = false,
            ),
        )
    }

    @Test
    fun `requests permission above API 33 when audio active and not granted or requested`() {
        assertTrue(
            shouldRequestNotificationPermission(
                sdkInt = 36,
                isAudioActive = true,
                isGranted = false,
                alreadyRequested = false,
            ),
        )
    }

    @Test
    fun `does not request permission during silent session`() {
        assertFalse(
            shouldRequestNotificationPermission(
                sdkInt = 33,
                isAudioActive = false,
                isGranted = false,
                alreadyRequested = false,
            ),
        )
    }

    @Test
    fun `does not request permission when already granted`() {
        assertFalse(
            shouldRequestNotificationPermission(
                sdkInt = 33,
                isAudioActive = true,
                isGranted = true,
                alreadyRequested = false,
            ),
        )
    }

    @Test
    fun `does not request permission when already requested in session`() {
        assertFalse(
            shouldRequestNotificationPermission(
                sdkInt = 33,
                isAudioActive = true,
                isGranted = false,
                alreadyRequested = true,
            ),
        )
    }
}
