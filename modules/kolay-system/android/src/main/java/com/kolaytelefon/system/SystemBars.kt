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
    fun useDarkIcons(activity: Activity, dark: Boolean = true) {
        val window = activity.window ?: return
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }

    /** Zemin rengi koyu mu? (koyuysa üstüne açık renk simge/yazı gerekir) */
    fun isDark(color: Int): Boolean =
        0.299 * android.graphics.Color.red(color) + 0.587 * android.graphics.Color.green(color) +
            0.114 * android.graphics.Color.blue(color) < 128
}
