package io.github.river_martin.scanwake.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi
import io.github.river_martin.scanwake.MainActivity
import io.github.river_martin.scanwake.data.model.Alarm
import java.util.Calendar

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(alarm: Alarm, triggerMillisOverride: Long? = null) {
        if (!alarm.isEnabled) {
            return
        }

        val triggerTimeMillis = triggerMillisOverride ?: calculateNextTriggerTime(alarm)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

        io.github.river_martin.scanwake.util.FileLogger.log(
            "ScanWake",
            "AlarmScheduler.schedule() called: ID=${alarm.id}, time=${alarm.hour}:${alarm.minute}, triggerMillis=$triggerTimeMillis, canScheduleExactAlarms=$canExact, days=${alarm.daysOfWeek}, label=${alarm.label}"
        )

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_ALARM_LABEL, alarm.label)
            putExtra(EXTRA_BARCODE_VALUE, alarm.barcodeValue)
            putExtra(EXTRA_RINGTONE_URI, alarm.ringtoneUri)
            putExtra(EXTRA_VIBRATE, alarm.vibrate)
            putExtra(EXTRA_BARCODE_LABEL, alarm.barcodeLabel)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Show intent for when user taps alarm icon in status bar
        val showIntent = Intent(context, MainActivity::class.java)
        val showPendingIntent = PendingIntent.getActivity(
            context,
            alarm.id.toInt(),
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerTimeMillis, showPendingIntent)
            alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "Successfully scheduled alarm ID ${alarm.id} for trigger time $triggerTimeMillis (exact alarm clock set)")
        } catch (e: Exception) {
            io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "Failed to schedule alarm ID ${alarm.id} at trigger time $triggerTimeMillis", e)
        }
    }

    fun cancel(alarm: Alarm) {
        io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "AlarmScheduler.cancel() called for ID=${alarm.id}, label=${alarm.label}")
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
            io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "Successfully canceled alarm ID ${alarm.id}")
        } else {
            io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "No pending broadcast intent found to cancel for alarm ID ${alarm.id}")
        }
    }

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_ALARM_LABEL = "extra_alarm_label"
        const val EXTRA_BARCODE_VALUE = "extra_barcode_value"
        const val EXTRA_RINGTONE_URI = "extra_ringtone_uri"
        const val EXTRA_VIBRATE = "extra_vibrate"
        const val EXTRA_BARCODE_LABEL = "extra_barcode_label"

        fun calculateNextTriggerTime(alarm: Alarm, now: Calendar = Calendar.getInstance()): Long {
            val target = (now.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val daysSet = alarm.getDaysSet()

            if (daysSet.isEmpty()) {
                // One-time alarm
                if (target.before(now) || target == now) {
                    target.add(Calendar.DAY_OF_YEAR, 1)
                }
                return target.timeInMillis
            }

            // Repeating alarm
            for (i in 0..7) {
                val dayOfWeek = target.get(Calendar.DAY_OF_WEEK)
                if (daysSet.contains(dayOfWeek) && target.after(now)) {
                    return target.timeInMillis
                }
                target.add(Calendar.DAY_OF_YEAR, 1)
            }

            return target.timeInMillis
        }
    }
}
