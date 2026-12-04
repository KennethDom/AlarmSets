package com.app.alarmsets.platform

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** El manifiesto y el código dicen lo mismo: cada evento del sistema llega y tiene un motivo. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ManifestTest {
    private val context = RuntimeEnvironment.getApplication()
    private val pm = context.packageManager
    private val pkg = context.packageName

    @Test fun everySystemEventReachesTheReceiverWithAReason() {
        val actions = listOf(
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_LOCKED_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
        for (action in actions) {
            val receivers = pm.queryBroadcastReceivers(Intent(action).setPackage(pkg), 0).map { it.activityInfo.name }
            assertEquals(action, listOf(SystemEventsReceiver::class.java.name), receivers)
            assertNotNull("sin motivo en el código: $action", reasonFor(action))
        }
    }

    @Test fun alarmPathIsPrivateAndRunsBeforeFirstUnlock() {
        val flags = PackageManager.GET_RECEIVERS or PackageManager.GET_SERVICES or PackageManager.GET_ACTIVITIES
        val info = pm.getPackageInfo(pkg, flags)
        val components = info.receivers.orEmpty().toList() + info.services.orEmpty() + info.activities.orEmpty()
        val byName = components.associateBy { it.name }
        for (name in listOf(AlarmReceiver::class.java.name, RingingService::class.java.name, Actions.RING_ACTIVITY)) {
            val c = requireNotNull(byName[name]) { "falta en el manifiesto: $name" }
            assertFalse("$name no se exporta", c.exported)
            assertTrue("$name corre antes del primer desbloqueo", c.directBootAware)
        }
        assertTrue(byName.getValue(SystemEventsReceiver::class.java.name).directBootAware)
    }
}
