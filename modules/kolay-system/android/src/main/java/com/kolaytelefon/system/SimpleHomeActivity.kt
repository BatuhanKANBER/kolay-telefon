package com.kolaytelefon.system

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.facebook.react.ReactActivity
import com.facebook.react.ReactActivityDelegate
import com.facebook.react.defaults.DefaultReactActivityDelegate
import java.lang.ref.WeakReference

/**
 * Telefonun ana ekranı (HOME). Arayüzü React Native'deki "KolayHome" bileşenidir.
 *
 * Yalnızca Kolay mod açıkken ve "Basit ana ekran" seçiliyken etkindir; aksi halde kendini
 * kapatıp sistemi önceki ana ekrana yönlendirir.
 */
class SimpleHomeActivity : ReactActivity() {

    override fun getMainComponentName(): String = "KolayHome"

    override fun createReactActivityDelegate(): ReactActivityDelegate =
        DefaultReactActivityDelegate(this, mainComponentName)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Ana ekranın geri yüklenecek bir durumu yok (stateNotNeeded).
        super.onCreate(null)
    }

    /** Ana ekranda geri tuşu hiçbir şey yapmaz. */
    override fun invokeDefaultOnBackPressed() = Unit

    override fun onResume() {
        super.onResume()
        resumed = WeakReference(this)
        applyBackground()
        val shouldBeHome = ActivationManager.get(this).isActive && ProfileStore.get(this).current.simpleHomeOn
        if (!shouldBeHome) {
            // Tutarsız durum (ör. veri silindi): kendini kapat, eski ana ekrana dön.
            HomeHelper.setSimpleHomeEnabled(this, false)
            finish()
            startActivity(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    override fun onPause() {
        if (resumed?.get() === this) resumed = null
        super.onPause()
    }

    /**
     * Arka plan rengi (hava durumuna göre ya da seçilen renk): JS çizene kadar da aynı renk
     * görünsün, durum çubuğu simgeleri zemine göre okunaklı olsun.
     */
    private fun applyBackground() {
        val hex = dynamicBackground ?: ProfileStore.get(this).current.homeBackground
        val background = runCatching { Color.parseColor(hex) }.getOrDefault(Color.parseColor(Profile.DEFAULT_HOME_BACKGROUND))
        window.setBackgroundDrawable(ColorDrawable(background))
        SystemBars.useDarkIcons(this, dark = !SystemBars.isDark(background))
    }

    companion object {
        /** Hava durumuna göre arka plan (ekranın üst rengi, JS bildirir); null: profildeki renk. */
        @Volatile
        private var dynamicBackground: String? = null
        private var resumed: WeakReference<SimpleHomeActivity>? = null
        private val HEX = Regex("^#[0-9A-Fa-f]{6}$")

        fun setDynamicBackground(color: String?) {
            dynamicBackground = color?.takeIf { HEX.matches(it) }
            Handler(Looper.getMainLooper()).post { resumed?.get()?.applyBackground() }
        }
    }
}
