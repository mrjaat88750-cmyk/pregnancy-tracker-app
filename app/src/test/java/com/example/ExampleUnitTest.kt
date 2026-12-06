package com.example

import com.example.data.model.DailyCheckIn
import com.example.data.model.PackStatus
import com.example.data.model.TestingPack
import com.example.data.model.TrustLevel
import com.example.util.DateTimeUtils
import com.example.util.Validators
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.concurrent.TimeUnit

class ExampleUnitTest {

    @Test
    fun `android package and Google Play URL validation rules`() {
        assertTrue(Validators.isValidPackageName("com.testcircle.focuspulse"))
        assertFalse(Validators.isValidPackageName("invalidpackage"))
        assertFalse(Validators.isValidPackageName("Com.UpperCase.App"))

        assertTrue(
            Validators.isValidPlayStoreUrl(
                "https://play.google.com/store/apps/details?id=com.testcircle.focuspulse"
            )
        )
        assertFalse(Validators.isValidPlayStoreUrl("http://play.google.com/store/apps/details?id=com.a.b"))
        assertFalse(Validators.isValidPlayStoreUrl("https://evil.example.com/download.apk"))
    }

    @Test
    fun `chat content blocker rejects executable files and spam`() {
        assertTrue(Validators.containsBlockedChatContent("Check out build-v2.apk"))
        assertTrue(Validators.containsBlockedChatContent("Run setup.exe now"))
        assertFalse(Validators.containsBlockedChatContent("Tested the login flow on Pixel 8, works smoothly."))
        assertTrue(Validators.isSpamRepeatedText("aaaaaaaaaaaaaaaaaaaaaaaaa"))
    }

    @Test
    fun `14 day timeline maps checked-in, missed, today, and upcoming days accurately`() {
        val startMillis = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(2)
        val pack = TestingPack(
            id = "pack_1",
            status = PackStatus.ACTIVE.name,
            durationDays = 14,
            startDate = Timestamp(Date(startMillis))
        )
        val checkIns = listOf(
            DailyCheckIn(id = "c1", packId = "pack_1", dayNumber = 1)
        )
        val timeline = DateTimeUtils.build14DayTimeline(
            pack = pack,
            userCheckIns = checkIns,
            nowMillis = startMillis + TimeUnit.DAYS.toMillis(2)
        )

        assertEquals(14, timeline.size)
        assertEquals("CHECKED_IN", timeline[0].status)
        assertEquals("MISSED", timeline[1].status)
        assertEquals("TODAY", timeline[2].status)
        assertEquals("UPCOMING", timeline[3].status)
    }

    @Test
    fun `trust score thresholds resolve expected community levels`() {
        assertEquals(TrustLevel.NEWCOMER, TrustLevel.fromScore(50))
        assertEquals(TrustLevel.RELIABLE, TrustLevel.fromScore(65))
        assertEquals(TrustLevel.TRUSTED, TrustLevel.fromScore(80))
        assertEquals(TrustLevel.GUARDIAN, TrustLevel.fromScore(95))
    }

    @Test
    fun `firebase config helper detects missing and placeholder values`() {
        assertTrue(com.example.data.remote.FirebaseConfigHelper.isPlaceholderValue(null))
        assertTrue(com.example.data.remote.FirebaseConfigHelper.isPlaceholderValue(""))
        assertTrue(com.example.data.remote.FirebaseConfigHelper.isPlaceholderValue("remixed-project-id"))
        assertTrue(com.example.data.remote.FirebaseConfigHelper.isPlaceholderValue("YOUR_WEB_CLIENT_ID"))
        assertFalse(
            com.example.data.remote.FirebaseConfigHelper.isPlaceholderValue(
                "224260998877-9lvnqbqp630n0o8bhb02v0lu5uskert8.apps.googleusercontent.com"
            )
        )
    }
}
