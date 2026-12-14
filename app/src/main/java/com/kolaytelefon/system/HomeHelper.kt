package com.kolaytelefon.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import com.kolaytelefon.ui.home.SimpleHomeActivity

/** Ana ekran (launcher) ve uygulama bilgileriyle ilgili yardımcılar. */
object HomeHelper {

    private fun simpleHome(ctx: Context) = ComponentName(ctx, SimpleHomeActivity::class.java)

    fun setSimpleHomeEnabled(ctx: Context, enabled: Boolean) {
        val state = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        ctx.packageManager.setComponentEnabledSetting(simpleHome(ctx), state, PackageManager.DONT_KILL_APP)
    }

    /** Şu an varsayılan ana ekran olan uygulamanın paketi; seçilmemişse null. */
    fun currentDefaultHomePackage(ctx: Context): String? {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val pkg = resolve(ctx.packageManager, intent)?.activityInfo?.packageName ?: return null
        // "android" = sistemin "hangi uygulamayla açılsın?" seçicisi, yani varsayılan yok.
        return pkg.takeUnless { it == "android" }
    }

    fun isOurHomeDefault(ctx: Context) = currentDefaultHomePackage(ctx) == ctx.packageName

    fun appLabel(ctx: Context, pkg: String): String? = try {
        val pm = ctx.packageManager
        pm.getApplicationLabel(appInfo(pm, pkg)).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    fun launchableApps(ctx: Context): List<String> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val infos: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return infos.map { it.activityInfo.packageName }.distinct().filter { it != ctx.packageName }
    }

    private fun resolve(pm: PackageManager, intent: Intent): ResolveInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }

    private fun appInfo(pm: PackageManager, pkg: String): ApplicationInfo =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(pkg, 0)
        }
}
