package com.kolaytelefon.system

import android.app.Activity
import androidx.core.view.WindowInsetsControllerCompat

internal object SystemBars {
    /**
     * Ekranlarımızın zemini açık renk: durum çubuğu ve gezinme simgeleri koyu olsun.
     *
     * Temadaki windowLightStatusBar ilk açılışta yeterlidir. Ama React Native'in açılır pencereleri
     * (Modal) bu ayarı WindowInsetsController'dan kopyalar ve yalnızca temadan gelen değer orada
     * görünmeyebilir. Ayrıca etkinlik yeniden oluşturulunca JS tarafındaki StatusBar ayarı yeniden
     * uygulanmaz. Bu yüzden ayarı her ekran açılışında açıkça veririz.
     */
    fun useDarkIcons(activity: Activity) {
        val window = activity.window ?: return
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
    }
}
