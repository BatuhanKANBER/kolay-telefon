package com.kolaytelefon.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Hatırlatıcı alarmları ve bildirimdeki TAMAM / "10 dk sonra" düğmeleri. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.data?.lastPathSegment ?: return
        when (intent.action) {
            Reminders.ACTION_FIRE -> {
                // "Dene" ile çalınan alarm ertelendiyse: yine çalsın.
                if (id == Reminders.TEST_ID) return Reminders.test(context, "Hatırlatma (deneme)")
                if (!ActivationManager.get(context).isActive) return
                val reminder = ProfileStore.get(context).current.reminders.firstOrNull { it.id == id && it.on } ?: return
                Reminders.ring(context, reminder)
                // Tekrarlayan hatırlatıcının bir sonraki zamanını kur (erteleme tek seferliktir).
                if (!Reminders.isSnooze(intent)) Reminders.scheduleNext(context, reminder)
            }
            Reminders.ACTION_DISMISS -> Reminders.stop(context, id)
            Reminders.ACTION_SNOOZE -> Reminders.snooze(context, id)
        }
    }
}

/**
 * Telefon yeniden başlayınca, uygulama güncellenince ya da saat / saat dilimi değişince Android
 * kurulu alarmları siler veya kaydırır: hatırlatıcıları yeniden kurar.
 */
class ReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> if (ActivationManager.get(context).isActive) {
                Reminders.sync(context, ProfileStore.get(context).current)
            }
        }
    }
}
