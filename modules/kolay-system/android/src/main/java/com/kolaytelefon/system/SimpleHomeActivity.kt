package com.kolaytelefon.system

import android.content.Intent
import android.os.Bundle
import com.facebook.react.ReactActivity
import com.facebook.react.ReactActivityDelegate
import com.facebook.react.defaults.DefaultReactActivityDelegate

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

    /** Ana ekranda geri tuşu hiçbir şey yapmaz (JS tarafı da tuşu yutar). */
    override fun invokeDefaultOnBackPressed() = Unit

    override fun onResume() {
        super.onResume()
        SystemBars.useDarkIcons(this)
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
}
