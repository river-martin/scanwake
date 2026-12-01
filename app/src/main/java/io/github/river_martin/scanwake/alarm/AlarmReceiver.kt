package io.github.river_martin.scanwake.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.river_martin.scanwake.data.local.ScanWakeDatabase
import io.github.river_martin.scanwake.data.repository.AlarmRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        val alarmLabel = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: ""
        val barcodeValue = intent.getStringExtra(AlarmScheduler.EXTRA_BARCODE_VALUE) ?: ""
        val ringtoneUri = intent.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_URI) ?: ""
        val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
        val barcodeLabel = intent.getStringExtra(AlarmScheduler.EXTRA_BARCODE_LABEL) ?: ""

        io.github.river_martin.scanwake.util.FileLogger.log(
            "ScanWake",
            "AlarmReceiver.onReceive() TRIGGERED: alarmId=$alarmId, label=$alarmLabel, action=${intent.action}, ringtone=$ringtoneUri, vibrate=$vibrate"
        )

        // 1. Start Foreground Service to play ringtone audio and vibrate
        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, alarmLabel)
            putExtra(AlarmScheduler.EXTRA_BARCODE_VALUE, barcodeValue)
            putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, ringtoneUri)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, vibrate)
            putExtra(AlarmScheduler.EXTRA_BARCODE_LABEL, barcodeLabel)
        }

        try {
            context.startForegroundService(serviceIntent)
            io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "AlarmReceiver successfully started AlarmService for alarmId=$alarmId")
        } catch (e: Exception) {
            io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "AlarmReceiver failed to start AlarmService for alarmId=$alarmId", e)
        }

        // 3. Update database: if one-time alarm, disable or reschedule if repeating
        if (alarmId != -1L) {
            BootAlarmStorage.remove(context, alarmId)

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val userManager = context.getSystemService(Context.USER_SERVICE) as android.os.UserManager
                    val isUnlocked = try {
                        userManager.isUserUnlocked
                    } catch (e: Exception) {
                        io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "Failed to query user unlock state, defaulting to false", e)
                        false
                    }
                    io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "AlarmReceiver DB update check: isUserUnlocked=$isUnlocked for alarmId=$alarmId")

                    if (isUnlocked) {
                        val db = ScanWakeDatabase.getDatabase(context)
                        val repo =
                            AlarmRepository(
                                db.alarmDao(),
                                db.savedBarcodeDao()
                            )
                        val alarm = repo.getAlarmById(alarmId)
                        if (alarm != null) {
                            if (alarm.daysOfWeek.isBlank()) {
                                // One-time alarm triggered -> disable
                                repo.updateAlarm(alarm.copy(isEnabled = false))
                                io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "Disabled triggered one-time alarm ID $alarmId")
                            } else {
                                // Repeating alarm -> schedule next recurrence
                                val scheduler = AlarmScheduler(context)
                                scheduler.schedule(alarm)
                                BootAlarmStorage.save(context, alarm)
                                io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "Rescheduled repeating alarm ID $alarmId")
                            }
                        } else {
                            io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "Alarm ID $alarmId not found in DB during onReceive update")
                        }
                    } else {
                        // CE storage locked -> queue pending database disable for when device unlocks
                        BootAlarmStorage.addPendingDisable(context, alarmId)
                        io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "CE storage locked in AlarmReceiver, queued pending disable for alarmId=$alarmId")
                    }
                } catch (e: Exception) {
                    io.github.river_martin.scanwake.util.FileLogger.log("ScanWake", "Error updating alarm DB in AlarmReceiver", e)
                    BootAlarmStorage.addPendingDisable(context, alarmId)
                }
            }
        }
    }
}
