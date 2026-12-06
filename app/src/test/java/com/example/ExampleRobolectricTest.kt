package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.remote.FirebaseConfigHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("TestCircle", appName)
    }

    @Test
    fun `firebase config and applicationId match google-services json`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("com.aistudio.testcircle", BuildConfig.APPLICATION_ID)
        val status = FirebaseConfigHelper.inspect(context)
        assertTrue("Expected FirebaseApp initialized", status.hasFirebaseApp)
        assertTrue("Expected google_app_id from google-services.json", status.hasGoogleAppId)
        assertTrue("Expected default_web_client_id from google-services.json", status.hasWebClientId)
        assertEquals(
            "287592373567-ommsjgopvderbob9j964lajf94muuov1.apps.googleusercontent.com",
            FirebaseConfigHelper.getWebClientId(context)
        )
        assertTrue("Expected Firebase to be configured: ${status.missingItems}", status.isConfigured)
    }
}
