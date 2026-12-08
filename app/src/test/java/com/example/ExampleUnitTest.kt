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

    @Test
    fun `extractPackageNameFromUrl parses id query param or falls back to app slug`() {
        assertEquals(
            "com.example.myapp",
            Validators.extractPackageNameFromUrl(
                "https://play.google.com/store/apps/details?id=com.example.myapp&hl=en",
                "My App"
            )
        )
        assertEquals(
            "com.testcircle.testcircle",
            Validators.extractPackageNameFromUrl(
                "https://play.google.com/store/apps/testing/123456",
                "Test Circle!"
            )
        )
    }

    @Test
    fun `formatCountdownHms formats remaining hours minutes seconds accurately`() {
        val now = 1_700_000_000_000L
        val target = Timestamp(Date(now + TimeUnit.HOURS.toMillis(23) + TimeUnit.MINUTES.toMillis(45) + TimeUnit.SECONDS.toMillis(9)))
        assertEquals("23:45:09", DateTimeUtils.formatCountdownHms(target, now))
        assertEquals("00:00:00", DateTimeUtils.formatCountdownHms(target, now + TimeUnit.HOURS.toMillis(25)))
    }

    @Test
    fun `app listing statuses, 220 coin listing cost, and expiry countdown work accurately`() {
        assertFalse(com.example.data.model.AppStatus.NOT_LISTED.isListed())
        assertTrue(com.example.data.model.AppStatus.LISTED.isListed())
        assertTrue(com.example.data.model.AppStatus.PUBLISHED.isListed())
        assertEquals(220, com.example.data.model.ListingPlan.FREE.costSparks)
        assertEquals(12, com.example.data.model.ListingPlan.FREE.maxTesters)

        val now = 1_700_000_000_000L
        val sixDaysLater = Timestamp(Date(now + TimeUnit.DAYS.toMillis(6)))
        assertEquals("Expires in 6 days", DateTimeUtils.formatExpiryCountdown(sixDaysLater, now))
        assertEquals("Listing expired", DateTimeUtils.formatExpiryCountdown(Timestamp(Date(now - 1000L)), now))
    }

    @Test
    fun `admin unlimited coins and economy constants match policy`() {
        assertTrue(com.example.util.AppVerificationHelper.isAdminEmail("mrjaat88750@gmail.com"))
        assertTrue(com.example.util.AppVerificationHelper.isAdminEmail("MRJAAT88750@GMAIL.COM"))
        assertFalse(com.example.util.AppVerificationHelper.isAdminEmail("tester@example.com"))

        assertEquals(
            "Unlimited ⚡",
            com.example.util.AppVerificationHelper.formatCoinsDisplay(500, "mrjaat88750@gmail.com")
        )
        assertEquals(
            "240 ⚡",
            com.example.util.AppVerificationHelper.formatCoinsDisplay(240, "tester@example.com")
        )

        assertEquals(20, com.example.util.AppVerificationHelper.HOME_TEST_REWARD_COINS)
        assertEquals(220, com.example.util.AppVerificationHelper.HOME_LISTING_COINS_COST)
        assertEquals(80, com.example.util.AppVerificationHelper.GROUP_ENTRY_COINS_COST)
        assertEquals(14, com.example.util.AppVerificationHelper.GROUP_DURATION_DAYS)
        assertEquals(30, com.example.util.AppVerificationHelper.ACTIVE_TEST_SECONDS_REQUIRED)
        assertEquals(500, com.example.util.AppVerificationHelper.EARLY_BIRD_USER_LIMIT)
        assertEquals(300, com.example.util.AppVerificationHelper.EARLY_BIRD_BONUS_COINS)
        assertEquals(100, com.example.util.AppVerificationHelper.GROUP_COMPLETE_REWARD_COINS)
        assertEquals(20, com.example.util.AppVerificationHelper.GROUP_MISS_DAY_PENALTY_COINS)
        assertEquals(100, com.example.util.AppVerificationHelper.GROUP_LEAVE_PENALTY_COINS)
    }

    @Test
    fun `world languages catalog provides global locales and search lookup`() {
        val all = com.example.util.WorldLanguages.all
        assertTrue(all.size >= 40)
        assertEquals("Hindi", com.example.util.WorldLanguages.findByCode("hi").englishName)
        assertEquals("हिन्दी", com.example.util.WorldLanguages.findByCode("hi").nativeName)
        assertEquals("English", com.example.util.WorldLanguages.findByCode("EN").englishName)
    }

    @Test
    fun `appStringsForCode provides full non-English translations including Hindi wizard and navigation`() {
        val hi = com.example.ui.i18n.appStringsForCode("hi")
        assertEquals("परीक्षण शुरू करने के लिए सेटअप पूरा करें", hi.wizardIntroTitle)
        assertEquals("परीक्षण शुरू करें →", hi.wizardStartTestingCta)
        assertEquals("क्विक ऐप्स", hi.quickAppsTitle)
        assertEquals("मेरे ऐप्स", hi.myAppsTitle)
        assertEquals("होम", hi.navHome)
        assertEquals("ग्रुप्स", hi.navGroups)
        assertEquals("प्रोफ़ाइल", hi.navProfile)
        assertEquals(4, hi.wizardGuideSteps.size)
        assertTrue(hi.faqItems.isNotEmpty())
        assertTrue(hi.wizardStep2UnlockHint.isNotBlank())

        val en = com.example.ui.i18n.appStringsForCode("en-US")
        assertEquals("Complete Setup to Start Testing", en.wizardIntroTitle)
        assertEquals("Start Testing →", en.wizardStartTestingCta)

        val es = com.example.ui.i18n.appStringsForCode("es")
        assertEquals("Apps Rápidas", es.quickAppsTitle)
        assertEquals("Mis Apps", es.myAppsTitle)

        val ar = com.example.ui.i18n.appStringsForCode("ar")
        assertEquals("تطبيقات سريعة", ar.quickAppsTitle)
        assertEquals("تطبيقاتي", ar.myAppsTitle)

        val hiExtras = com.example.ui.i18n.localizedExtrasForCode("hi")
        assertEquals("फ्री", hiExtras.freePlanName)
        assertEquals("एडमिन: असीमित ⚡", hiExtras.adminUnlimitedCoinsMsg)

        val itStrings = com.example.ui.i18n.appStringsForCode("it")
        assertEquals("App Rapide", itStrings.quickAppsTitle)
        assertEquals("Le mie App", itStrings.myAppsTitle)
    }

    @Test
    fun `on-device review hash, OCR readability check, and Play icon metadata extraction work accurately`() {
        val hash1 = com.example.util.ReviewScreenshotVerifier.sha256Hex("review screenshot bytes".toByteArray())
        val hash2 = com.example.util.ReviewScreenshotVerifier.sha256Hex("review screenshot bytes".toByteArray())
        val hash3 = com.example.util.ReviewScreenshotVerifier.sha256Hex("other bytes".toByteArray())
        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
        assertFalse(hash1 == hash3)
        assertTrue(hash1.matches(Regex("^[a-f0-9]{64}$")))

        assertTrue(com.example.util.ReviewScreenshotVerifier.isReadableReviewText("Great focus app! 5 stars"))
        assertFalse(com.example.util.ReviewScreenshotVerifier.isReadableReviewText("..."))
        assertFalse(com.example.util.ReviewScreenshotVerifier.isReadableReviewText(""))

        val html = """
            <html><head>
            <meta property="og:image" content="https://play-lh.googleusercontent.com/abc123_xyz=w240-h480-rw" />
            </head></html>
        """.trimIndent()
        val extracted = com.example.util.PlayStoreMetadataHelper.extractIconUrlFromHtml(html)
        assertEquals("https://play-lh.googleusercontent.com/abc123_xyz=w240-h480-rw", extracted)
        assertTrue(Validators.isValidIconUrl(extracted!!))
        assertFalse(Validators.isValidIconUrl("http://insecure.example.com/icon.png"))
        assertFalse(Validators.isValidIconUrl("javascript:alert(1)"))
    }
}
