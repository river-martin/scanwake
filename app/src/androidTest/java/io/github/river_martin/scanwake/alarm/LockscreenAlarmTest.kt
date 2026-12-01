package io.github.river_martin.scanwake.alarm

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import io.github.river_martin.scanwake.data.model.Alarm
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LockscreenAlarmTest {

    @Test
    fun testAlarmSchedulesAndWakesScreenAfterFewSeconds() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val context = instrumentation.targetContext

        // 1. Put device screen to sleep
        device.sleep()
        device.waitForIdle()
        assertTrue("Screen should be off", !device.isScreenOn)

        // 2. Schedule an alarm 3 seconds in the future using AlarmScheduler
        val scheduler = AlarmScheduler(context)
        val testAlarm = Alarm(
            id = 999L,
            hour = 8,
            minute = 30,
            isEnabled = true,
            label = "Future Test Alarm",
            barcodeValue = "12345678"
        )

        val triggerTime = System.currentTimeMillis() + 3000
        scheduler.schedule(testAlarm, triggerTime)

        // 3. Wait 5 seconds for AlarmManager to trigger the alarm
        Thread.sleep(5000)

        // 4. Wake device to ensure process is unfrozen and inspect state
        device.wakeUp()
        device.waitForIdle()

        // 5. Verify screen is on
        assertTrue("Screen should be on after alarm triggers", device.isScreenOn)
    }
}
