package com.kolaytelefon.system

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * "Üst menüyü kilitle": Kolay mod açıkken ekranın üstünden aşağı çekilen bildirim / hızlı
 * ayarlar menüsünü açıldığı anda kapatır. Böylece Wi-Fi, uçak modu, ekran döndürme gibi ayarlar
 * yanlışlıkla değişmez.
 *
 * Android normal uygulamaların bu menüyü engellemesine izin vermez; bunun tek yolu kullanıcının
 * Erişilebilirlik ayarlarından açtığı bir erişilebilirlik hizmetidir. Hizmet yalnızca sistem
 * arayüzünün (com.android.systemui) pencere / içerik değişti olaylarını dinler, ekrandaki içeriği okumaz.
 *
 * Kolay mod kapalıyken ya da ayar kapalıyken hiçbir şey yapmaz. Telefon kilitliyken de bir şey
 * yapmaz: kilit ekranındaki şifre / PIN alanı yanlışlıkla kapanmasın, telefon her zaman açılabilsin.
 */
class StatusBarLockService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())

    /**
     * Parmak ekrandayken ve menü açılma animasyonu sürerken kapatma isteği yok sayılır; animasyon
     * bittiğinde de yeni bir olay gelmeyebilir. Bu yüzden her olaydan sonra kısa bir süre boyunca
     * aralıklarla yeniden denenir (menü zaten kapalıysa işlem etkisizdir).
     */
    private var watchUntil = 0L
    private var watching = false
    private val watch = object : Runnable {
        override fun run() {
            if (!lockActive() || SystemClock.uptimeMillis() > watchUntil) {
                watching = false
                return
            }
            collapse()
            handler.postDelayed(this, REPEAT_MS)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val e = event ?: return
        if (e.packageName != SYSTEM_UI || !lockActive()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Sistem arayüzü sık sık olay gönderir (saat, simgeler, menü animasyonu): her olay
            // izleme süresini uzatır; kapatma en çok REPEAT_MS'de bir yapılır. Yavaş telefonlarda
            // menü, olaylardan saniyeler sonra açılabildiği için izleme süresi uzun tutulur.
            watchUntil = SystemClock.uptimeMillis() + WATCH_MS
            if (!watching) {
                watching = true
                handler.post(watch)
            }
        } else if (e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && looksLikeShade(e)) {
            // Android 11 ve öncesi: menüyü kapatma yayını (güç menüsü vb. etkilenmesin diye
            // yalnızca açılan pencere bildirim menüsüne benziyorsa).
            @Suppress("DEPRECATION")
            sendBroadcast(Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS))
        }
    }

    /**
     * Kolay mod ve ayar açık, telefon kilitli değil. Kilit ekranında bir şey yapılmaz: şifre / PIN
     * alanı yanlışlıkla kapanmasın, telefon her zaman açılabilsin.
     */
    private fun lockActive(): Boolean =
        isLockWanted(this) && getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != true

    /** Yalnızca açılmış bildirim / hızlı ayarlar menüsünü kapatır; menü kapalıyken etkisizdir. */
    private fun collapse() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        watching = false
        super.onDestroy()
    }

    override fun onInterrupt() = Unit

    private fun looksLikeShade(e: AccessibilityEvent): Boolean {
        val cls = e.className?.toString().orEmpty()
        if (SHADE_CLASSES.any { cls.contains(it) }) return true
        val text = (e.text.joinToString(" ") + " " + (e.contentDescription ?: "")).lowercase()
        return SHADE_WORDS.any { text.contains(it) }
    }

    companion object {
        private const val SYSTEM_UI = "com.android.systemui"
        private const val REPEAT_MS = 200L
        private const val WATCH_MS = 4000L
        private val SHADE_CLASSES = listOf("StatusBarWindowView", "NotificationShade", "NotificationPanel", "QuickSettings", "QSContainer")
        private val SHADE_WORDS = listOf("notification shade", "quick settings", "bildirim gölgesi", "bildirim paneli", "hızlı ayarlar")

        private fun isLockWanted(context: Context): Boolean =
            ActivationManager.get(context).isActive && ProfileStore.get(context).current.statusBarLockOn

        /** Kullanıcı hizmeti Erişilebilirlik ayarlarından açtı mı? */
        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                ?: return false
            val me = ComponentName(context, StatusBarLockService::class.java)
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
        }
    }
}
