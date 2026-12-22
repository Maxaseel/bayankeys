package com.example.ocr

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.MainActivity
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 29, 33, 34])
class LegacyCaptureRequestTest {
    @Test @Config(sdk = [24, 29, 33])
    fun consentLaunchDoesNotJoinTheMainTask() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val packageManager = context.packageManager
        val host = ComponentName(context, LegacyCapturePermissionActivity::class.java)
        val hostInfo = packageManager.getActivityInfo(host, 0)
        val mainInfo = packageManager.getActivityInfo(ComponentName(context, MainActivity::class.java), 0)
        assertTrue(hostInfo.taskAffinity.isNullOrEmpty())
        assertFalse(mainInfo.taskAffinity.isNullOrEmpty())

        // Stop the request at the launch boundary; no system dialog is needed for this test.
        val stoppingContext = object : android.content.ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                assertEquals(host, intent.component)
                assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
                throw android.content.ActivityNotFoundException()
            }
        }
        assertNull(requestLegacyCapture(stoppingContext))
    }

    @Test fun replacingOrCancellingARequestCannotDeliverAnOldConsent() = runBlocking {
        val first = LegacyCaptureRequests.create()
        val second = LegacyCaptureRequests.create()
        try {
            assertNull(first.second.await())
            assertFalse(LegacyCaptureRequests.isPending(first.first))
            assertTrue(LegacyCaptureRequests.isPending(second.first))
            LegacyCaptureRequests.complete(first.first, null)
            assertTrue(LegacyCaptureRequests.isPending(second.first))
            LegacyCaptureRequests.cancel(first.first)
            assertTrue(LegacyCaptureRequests.isPending(second.first))
            LegacyCaptureRequests.cancel(second.first)
            assertNull(second.second.await())
            assertFalse(LegacyCaptureRequests.isPending(second.first))
        } finally {
            LegacyCaptureRequests.cancel(second.first)
        }
    }

    @Test @Config(sdk = [24, 29, 33])
    fun denyingSystemConsentCancelsTheSingleCapture() = runBlocking {
        val request = LegacyCaptureRequests.create()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(context, LegacyCapturePermissionActivity::class.java)
            .putExtra(LegacyCapturePermissionActivity.REQUEST_ID, request.first)
        val controller = Robolectric.buildActivity(LegacyCapturePermissionActivity::class.java, intent).create()
        try {
            val activity = controller.get()
            val shadow = Shadows.shadowOf(activity)
            assertNotNull(shadow.nextStartedActivityForResult)
            shadow.callOnActivityResult(1, android.app.Activity.RESULT_CANCELED, null)
            assertTrue(activity.isFinishing)
            assertNull(request.second.await())
            assertFalse(LegacyCaptureRequests.isPending(request.first))
        } finally {
            controller.destroy()
            LegacyCaptureRequests.cancel(request.first)
        }
    }

    @Test @Config(sdk = [34])
    fun android14DoesNotStartLegacyConsent() {
        val request = LegacyCaptureRequests.create()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(context, LegacyCapturePermissionActivity::class.java)
            .putExtra(LegacyCapturePermissionActivity.REQUEST_ID, request.first)
        val controller = Robolectric.buildActivity(LegacyCapturePermissionActivity::class.java, intent).create()
        try {
            assertTrue(controller.get().isFinishing)
        } finally {
            controller.destroy()
            LegacyCaptureRequests.cancel(request.first)
        }
    }
}
