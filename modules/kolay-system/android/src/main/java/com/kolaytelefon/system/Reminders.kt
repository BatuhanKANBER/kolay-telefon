package com.kolaytelefon.system

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.util.Calendar

/**
 * Hatırlatıcılar (ör. ilaç saati): zamanı gelince alarm sesi çalar ve ekranda büyük bir
 * pencere ([ReminderActivity]) açılır.
 *
 * Yalnızca Kolay mod açıkken kuruludur ([ActivationManager]); KAPAT'a basınca hepsi silinir ve
 * telefon yine eski haline döner.
 *
 * Ses önce "ısrarcı" (FLAG_INSISTENT) bir bildirimden gelir; pencere ekrana gelince sesi pencere
 * devralır ([onScreenShown]). Her iki durumda da kullanıcı TAMAM ya da "10 dk sonra" diyene kadar
 * (en çok [RING_MS] boyunca) tekrar eder ve alarm ses düzeyini kullanır.
 */
object Reminders {

    private const val TAG = "KolayTelefon"
    private const val CHANNEL = "kolay_hatirlatici"
    private const val CHANNEL_RINGING = "kolay_hatirlatici_caliyor"
    private const val PREFS = "reminders"
    private const val KEY_SCHEDULED = "scheduled_ids"
    private const val RING_MS = 10 * 60_000L
    const val SNOOZE_MS = 10 * 60_000L

    const val ACTION_FIRE = "com.kolaytelefon.reminder.FIRE"
    const val ACTION_DISMISS = "com.kolaytelefon.reminder.DISMISS"
    const val ACTION_SNOOZE = "com.kolaytelefon.reminder.SNOOZE"

    private const val KIND_REGULAR = "regular"
    private const val KIND_SNOOZE = "snooze"

    /** Açık olan [ReminderActivity]; bildirimden kapatılınca pencere de kapansın diye. */
    @Volatile
    internal var onStopped: ((String) -> Unit)? = null

    // ------------------------------------------------------------------------- Kurma / silme

    /** Profildeki hatırlatıcıları yeniden kurar (Kolay mod açıkken çağrılır). */
    @Synchronized
    fun sync(context: Context, profile: Profile) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val enabled = profile.reminders.filter { it.on }
        val enabledIds = enabled.map { it.id }.toSet()
        for (id in scheduledIds(context)) {
            am.cancel(firePending(context, id, KIND_REGULAR))
            if (id !in enabledIds) {
                am.cancel(firePending(context, id, KIND_SNOOZE))
                cancelNotification(context, id)
            }
        }
        enabled.forEach { scheduleNext(context, it) }
        saveScheduledIds(context, enabledIds)
    }

    /** Tüm hatırlatıcıları ve çalan alarmı kaldırır (Kolay mod kapanınca). */
    @Synchronized
    fun cancelAll(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        for (id in scheduledIds(context)) {
            am.cancel(firePending(context, id, KIND_REGULAR))
            am.cancel(firePending(context, id, KIND_SNOOZE))
            cancelNotification(context, id)
        }
        saveScheduledIds(context, emptySet())
    }

    /** Hatırlatıcının bir sonraki zamanına alarm kurar. */
    fun scheduleNext(context: Context, reminder: Reminder) {
        val at = nextTrigger(reminder, System.currentTimeMillis()) ?: return
        setAlarm(context, firePending(context, reminder.id, KIND_REGULAR), at)
    }

    /** Verilen andan sonraki ilk uygun zaman (gün seçimi dikkate alınır). */
    fun nextTrigger(reminder: Reminder, now: Long): Long? {
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, reminder.hour)
            set(Calendar.MINUTE, reminder.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        repeat(8) {
            if (cal.timeInMillis > now && (reminder.days.isEmpty() || isoDay(cal) in reminder.days)) {
                return cal.timeInMillis
            }
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return null
    }

    /** Pazartesi = 1 … Pazar = 7 */
    private fun isoDay(cal: Calendar) = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1

    private fun setAlarm(context: Context, operation: PendingIntent, at: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exact) {
            // Alarm saati gibi davranır: Doze'da bile tam zamanında çalar, durum çubuğunda saat simgesi görünür.
            val show = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), operation)
        } else {
            // Tam zamanlı alarm izni yoksa: birkaç dakika gecikebilir ama yine çalar.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
        }
    }

    private fun firePending(context: Context, id: String, kind: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ACTION_FIRE)
            .setData(Uri.parse("kolay-reminder://$kind/${Uri.encode(id)}"))
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    internal fun isSnooze(intent: Intent) = intent.data?.host == KIND_SNOOZE

    private fun scheduledIds(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_SCHEDULED, emptySet()).orEmpty().toSet()

    private fun saveScheduledIds(context: Context, ids: Set<String>) {
        prefs(context).edit().putStringSet(KEY_SCHEDULED, ids).apply()
    }

    private fun addScheduledId(context: Context, id: String) = saveScheduledIds(context, scheduledIds(context) + id)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ------------------------------------------------------------------------- Çalma / susturma

    /** Alarmı çalar: tam ekran pencere + alarm sesiyle tekrarlayan bildirim. */
    fun ring(context: Context, reminder: Reminder) {
        // Aynı hatırlatıcı önceki çalışında süresi dolup kendiliğinden sustuysa: yeniden başlat.
        if (ringingId == reminder.id) {
            stopSound()
            ringingId = null
        }
        ensureChannels(context)
        val time = "%02d:%02d".format(reminder.hour, reminder.minute)
        val title = reminder.label.ifBlank { "Hatırlatma" }
        val screen = screenPending(context, reminder.id, title, time)

        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText("Saat $time")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(screen)
            .setFullScreenIntent(screen, true)
            .addAction(0, "TAMAM", actionPending(context, ACTION_DISMISS, reminder.id))
            .addAction(0, "10 dk sonra", actionPending(context, ACTION_SNOOZE, reminder.id))
            .setTimeoutAfter(RING_MS)
            // Android 8 öncesi (kanal yok) için ses ve titreşim:
            .setSound(Settings.System.DEFAULT_ALARM_ALERT_URI, AudioManager.STREAM_ALARM)
            .setVibrate(VIBRATION)
            .build()
            .apply { flags = flags or Notification.FLAG_INSISTENT }

        notify(context, reminder.id, notification)
        // Ekran açıkken ve ana ekranımız öndeyken pencere doğrudan açılabilir; Android izin
        // vermezse bildirimdeki tam ekran pencere / dokunma yine açar.
        runCatching { context.startActivity(ReminderActivity.intent(context, reminder.id, title, time)) }
    }

    /**
     * Alarm penceresi ekranda: sesi artık pencere çalar ve sesli bildirim, sessiz bir "çalıyor"
     * bildirimine döner. Yoksa Android bildirimi pencerenin üstünde sabit tutar ve saati örter.
     * Sessiz bildirim, pencereden çıkılırsa (ör. ana ekran tuşu) alarmı susturmak ya da
     * pencereye dönmek için kalır.
     */
    fun onScreenShown(context: Context, id: String, title: String, time: String) {
        if (ringingId == id) return // zaten pencere çalıyor (ör. pencereye geri dönüldü)
        ensureChannels(context)
        cancelNotification(context, id) // sesli bildirimi ve sesini kaldırır
        val quiet = NotificationCompat.Builder(context, CHANNEL_RINGING)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText("Saat $time – çalıyor")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(screenPending(context, id, title, time))
            .addAction(0, "TAMAM", actionPending(context, ACTION_DISMISS, id))
            .addAction(0, "10 dk sonra", actionPending(context, ACTION_SNOOZE, id))
            .setTimeoutAfter(RING_MS)
            .build()
        notify(context, id, quiet)
        startSound(context)
        ringingId = id
    }

    /** Çalan alarmı susturur. */
    fun stop(context: Context, id: String) {
        cancelNotification(context, id)
        if (ringingId == id) {
            stopSound()
            ringingId = null
        }
        onStopped?.invoke(id)
    }

    /** Alarmı susturur ve [SNOOZE_MS] sonra yeniden çaldırır. */
    fun snooze(context: Context, id: String) {
        stop(context, id)
        setAlarm(context, firePending(context, id, KIND_SNOOZE), System.currentTimeMillis() + SNOOZE_MS)
        addScheduledId(context, id)
    }

    /** "Dene" düğmesi: alarmı hemen çaldırır. */
    fun test(context: Context, label: String) {
        val now = Calendar.getInstance()
        ring(
            context,
            Reminder(TEST_ID, label, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), emptyList(), true),
        )
    }

    const val TEST_ID = "deneme"

    private fun notify(context: Context, id: String, notification: Notification) {
        if (!canPostNotifications(context)) return
        try {
            NotificationManagerCompat.from(context).notify(notificationId(id), notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Hatırlatma bildirimi gösterilemedi", e)
        }
    }

    private fun screenPending(context: Context, id: String, title: String, time: String): PendingIntent =
        PendingIntent.getActivity(
            context,
            notificationId(id),
            ReminderActivity.intent(context, id, title, time),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun actionPending(context: Context, action: String, id: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("kolay-reminder://action/${Uri.encode(id)}"))
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun cancelNotification(context: Context, id: String) {
        NotificationManagerCompat.from(context).cancel(notificationId(id))
    }

    private fun notificationId(id: String) = 0x4B00_0000 or (id.hashCode() and 0x00FF_FFFF)

    private val VIBRATION = longArrayOf(0, 800, 600, 800, 600, 800)

    // ------------------------------------------------------------------------- Pencerenin sesi

    /** Penceresi ekranda olan (sesi pencerenin çaldığı) hatırlatıcı. */
    @Volatile
    private var ringingId: String? = null
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val handler by lazy { Handler(Looper.getMainLooper()) }
    private val stopAfterTimeout = Runnable { stopSound() }

    private val ALARM_AUDIO: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    /** Alarm sesini (yoksa zil / bildirim sesini) döngüde çalar ve titreştirir; [RING_MS] sonra susar. */
    @Synchronized
    private fun startSound(context: Context) {
        stopSound()
        val sounds = listOf(
            Settings.System.DEFAULT_ALARM_ALERT_URI,
            Settings.System.DEFAULT_RINGTONE_URI,
            Settings.System.DEFAULT_NOTIFICATION_URI,
        )
        for (uri in sounds) {
            val p = MediaPlayer()
            try {
                p.setAudioAttributes(ALARM_AUDIO)
                p.setDataSource(context, uri)
                p.isLooping = true
                p.prepare()
                p.start()
                player = p
                break
            } catch (e: Exception) {
                Log.w(TAG, "Alarm sesi çalınamadı: $uri", e)
                p.release()
            }
        }
        val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
        if (v != null && v.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                @Suppress("DEPRECATION")
                v.vibrate(VibrationEffect.createWaveform(VIBRATION, 0), ALARM_AUDIO)
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(VIBRATION, 0, ALARM_AUDIO)
            }
            vibrator = v
        }
        handler.postDelayed(stopAfterTimeout, RING_MS)
    }

    @Synchronized
    private fun stopSound() {
        handler.removeCallbacks(stopAfterTimeout)
        player?.let { p -> runCatching { p.stop() }; p.release() }
        player = null
        vibrator?.cancel()
        vibrator = null
    }

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Hatırlatıcılar", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "İlaç gibi hatırlatmalar: alarm sesiyle çalar."
                    setSound(Settings.System.DEFAULT_ALARM_ALERT_URI, ALARM_AUDIO)
                    enableVibration(true)
                    vibrationPattern = VIBRATION
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setBypassDnd(true) // yalnızca Rahatsız Etmeyin erişimi verildiyse etkili olur
                },
            )
        }
        if (nm.getNotificationChannel(CHANNEL_RINGING) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_RINGING, "Çalan hatırlatıcı", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Hatırlatma penceresi açıkken bildirimde kalan TAMAM / 10 dk sonra düğmeleri."
                    setSound(null, null)
                    enableVibration(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                },
            )
        }
    }

    // ------------------------------------------------------------------------- İzin durumu

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun canUseFullScreen(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() != false

    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() != false
}
