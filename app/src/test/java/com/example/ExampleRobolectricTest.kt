package com.example

import android.content.ComponentName
import android.content.Context
import android.content.pm.ServiceInfo
import android.speech.tts.TextToSpeech
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.test.core.app.ApplicationProvider
import com.example.firebase.EmailOtpAuthHelper
import com.example.service.KruzoOverlayService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34, 36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `api 34 and 36 overlay photo picker tts and otp helper are valid`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val serviceInfo = context.packageManager.getServiceInfo(
      ComponentName(context, KruzoOverlayService::class.java),
      0
    )
    assertEquals(
      ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      serviceInfo.foregroundServiceType and ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
    )

    val pickerIntent = ActivityResultContracts.PickVisualMedia().createIntent(
      context,
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    )
    assertTrue(pickerIntent.action != null)

    assertTrue(runCatching { TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE.isNotBlank() }.getOrDefault(false))
    val base = EmailOtpAuthHelper.resolveBaseUrl()
    assertTrue(base.startsWith("https://"))
    assertEquals("$base/verify-otp", EmailOtpAuthHelper.buildEndpointUrl(base, "verify-otp"))
  }
}
