package com.kolaytelefon.system

import android.app.Activity
import android.content.Context
import expo.modules.core.interfaces.Package
import expo.modules.core.interfaces.ReactActivityLifecycleListener

/**
 * Expo autolinking bu sınıfı kendiliğinden bulur (adı "...Package" ile biter). Ana uygulama
 * etkinliğinin (ayarlar ekranı) yaşam döngüsüne bağlanmak için kullanılır.
 */
class KolaySystemPackage : Package {
    override fun createReactActivityLifecycleListeners(activityContext: Context): List<ReactActivityLifecycleListener> =
        listOf(
            object : ReactActivityLifecycleListener {
                override fun onResume(activity: Activity) = SystemBars.useDarkIcons(activity)
            },
        )
}
