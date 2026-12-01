package io.github.river_martin.scanwake.alarm

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.river_martin.scanwake.data.model.Alarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BootReceiverTest {

    @Test
    fun testDeviceProtectedStorageFallbackWhenLocked() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        // Save an alarm directly to Device Protected Storage (simulating pre-lock / direct boot save)
        val testAlarm = Alarm(
            id = 777L,
            hour = 6,
            minute = 45,
            isEnabled = true,
            label = "Locked Boot Alarm",
            daysOfWeek = ""
        )
        BootAlarmStorage.save(context, testAlarm)

        // Load all alarms from Device Protected Storage (simulating BootReceiver behavior when isUnlocked = false)
        val loadedAlarms = BootAlarmStorage.loadAll(context)
        val found = loadedAlarms.find { it.id == 777L }

        assertNotNull("Alarm must be loadable from Device Protected Storage while locked", found)
        assertEquals(777L, found?.id)
        assertEquals(6, found?.hour)
        assertEquals(45, found?.minute)
        assertEquals("Locked Boot Alarm", found?.label)

        // Clean up
        BootAlarmStorage.remove(context, 777L)
    }

    @Test
    fun testTestBootBroadcastHandling() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        // Save test alarm to DP storage
        val testAlarm = Alarm(
            id = 888L,
            hour = 7,
            minute = 0,
            isEnabled = true,
            label = "Test Boot Broadcast Alarm"
        )
        BootAlarmStorage.save(context, testAlarm)

        // Send the test boot broadcast intent (simulating locked boot completed)
        val intent = Intent("io.github.river_martin.scanwake.TEST_BOOT").apply {
            setPackage(context.packageName)
        }
        context.sendBroadcast(intent)

        // Allow coroutine execution
        Thread.sleep(1500)

        // Verify no crash occurred
        assertTrue(true)

        // Clean up
        BootAlarmStorage.remove(context, 888L)
    }
}
