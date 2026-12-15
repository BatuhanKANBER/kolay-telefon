package com.kolaytelefon.system

import android.app.Activity
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.Base64
import android.util.Log
import expo.modules.kotlin.Promise
import expo.modules.kotlin.exception.Exceptions
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import java.io.ByteArrayOutputStream
import kotlin.concurrent.thread

/**
 * JS ile telefon sistemi arasındaki köprü. Ayar uygulama / geri yükleme mantığının tamamı
 * Kotlin tarafında ([ActivationManager]) çalışır; JS yalnızca arayüzü çizer.
 */
class KolaySystemModule : Module() {

    private val context: Context
        get() = appContext.reactContext?.applicationContext ?: throw Exceptions.ReactContextLost()

    private var pendingContactPick: Promise? = null
    private var pendingPhotoPick: Promise? = null

    override fun definition() = ModuleDefinition {
        Name("KolaySystem")

        /** Ana ekranın arkasındaki hava sahnesi (güneş, bulut, yağmur, kar…). */
        View(WeatherSceneView::class) {
            Prop("kind") { view: WeatherSceneView, value: String -> view.kind = value }
            Prop("heavy") { view: WeatherSceneView, value: Double -> view.heavy = value.toFloat() }
            Prop("isDay") { view: WeatherSceneView, value: Boolean -> view.isDay = value }
            Prop("topInset") { view: WeatherSceneView, value: Double -> view.topInset = value.toFloat() }
        }

        // ----------------------------------------------------------------- Profil ve Kolay mod

        Function("getProfile") {
            ProfileStore.get(context).current.toJson()
        }

        /** Profili kaydeder. Kolay mod açıksa değişen ayarlar anında telefona uygulanır. */
        Function("updateProfile") { json: String ->
            val ctx = context
            val (old, new) = ProfileStore.get(ctx).replace(Profile.fromJson(json))
            ContactPhotos.prune(ctx, new)
            ActivationManager.get(ctx).onProfileChanged(old, new).toMap()
        }

        /** Ana ekranın arka planı hava durumuna göre değişince (null: seçilen renge dön). */
        Function("setHomeBackground") { color: String? ->
            SimpleHomeActivity.setDynamicBackground(color)
        }

        /** Küçük önbellek (ör. son hava durumu): internet yokken de son bilgi gösterilebilsin. */
        Function("getCache") { key: String ->
            context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE).getString(key, null)
        }

        Function("setCache") { key: String, value: String ->
            context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE).edit().putString(key, value).apply()
        }

        Function("activate") {
            ActivationManager.get(context).activate(ProfileStore.get(context).current).toMap()
        }

        Function("deactivate") {
            ActivationManager.get(context).deactivate().toMap()
        }

        Function("getStatus") {
            val ctx = context
            val activation = ActivationManager.get(ctx)
            val profile = ProfileStore.get(ctx).current
            mapOf(
                "active" to activation.isActive,
                "needsWriteSettings" to Features.all.any { it.isOn(profile) && it.needsWriteSettings },
                "pendingRestore" to activation.pendingRestore,
                "writeSettings" to Settings.System.canWrite(ctx),
                "callPhone" to Actions.hasCallPermission(ctx),
                "dndAccess" to ctx.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted,
                "isDefaultHome" to HomeHelper.isOurHomeDefault(ctx),
                "defaultHomePackage" to HomeHelper.currentDefaultHomePackage(ctx),
                "notifications" to Reminders.canPostNotifications(ctx),
                "fullScreenAlarms" to Reminders.canUseFullScreen(ctx),
                "exactAlarms" to Reminders.canScheduleExact(ctx),
                "statusBarLock" to StatusBarLockService.isEnabled(ctx),
            )
        }

        // ----------------------------------------------------------------- Sistem ekranları

        Function("openWriteSettings") {
            context.startFirst(
                listOf(
                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}")),
                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS),
                ),
            )
        }

        Function("openDndSettings") {
            context.startFirst(listOf(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)))
        }

        Function("openNotificationSettings") {
            val ctx = context
            ctx.startFirst(
                listOf(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName),
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")),
                ),
            )
        }

        /** Android 14+: kilit ekranında tam ekran alarm penceresi izni. */
        Function("openFullScreenAlarmSettings") {
            val ctx = context
            val intents = buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    add(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${ctx.packageName}")))
                }
                add(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
            }
            ctx.startFirst(intents)
        }

        /** Android 12+: tam zamanında alarm izni (genelde zaten verilidir). */
        Function("openExactAlarmSettings") {
            val ctx = context
            val intents = buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    add(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
                }
                add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
            }
            ctx.startFirst(intents)
        }

        /**
         * "Üst menüyü kilitle" için Erişilebilirlik ayarları. (Hizmetin kendi sayfasını açan ekran
         * yalnızca sistem uygulamalarına açık; bu yüzden genel liste açılır.)
         */
        Function("openStatusBarLockSettings") {
            context.startFirst(listOf(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
        }

        /** Uygulama bilgisi sayfası (Android 13+: "Kısıtlanmış ayarlara izin ver" buradadır). */
        Function("openAppInfo") {
            val ctx = context
            ctx.startFirst(listOf(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))))
        }

        /** Hatırlatıcıyı hemen çaldırır ("Dene" düğmesi). */
        Function("testReminder") { label: String -> Reminders.test(context, label) }

        Function("openHomeSettings") {
            openHomeSettings()
        }

        /** Android 10+ için "varsayılan ana ekran yap" penceresi; eski sürümlerde ayarlar ekranı. */
        Function("requestDefaultHome") {
            val activity = appContext.currentActivity
            val rm = if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                activity.getSystemService(RoleManager::class.java)
                    ?.takeIf { it.isRoleAvailable(RoleManager.ROLE_HOME) && !it.isRoleHeld(RoleManager.ROLE_HOME) }
            } else {
                null
            }
            if (activity != null && rm != null) {
                activity.runOnUiThread {
                    try {
                        activity.startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), REQ_HOME_ROLE)
                    } catch (_: ActivityNotFoundException) {
                        openHomeSettings()
                    }
                }
            } else {
                openHomeSettings()
            }
        }

        /** Basit ana ekrandan ayarlar ekranını (ana uygulama) açar. */
        Function("openSettings") {
            val ctx = context
            ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.let { ctx.startFirst(listOf(it)) }
        }

        // ----------------------------------------------------------------- Ana ekran eylemleri

        Function("call") { number: String -> Actions.call(context, number) }

        Function("openTile") { tile: String ->
            HomeTile.entries.firstOrNull { it.name == tile }?.let { Actions.openTile(context, it) }
        }

        Function("openApp") { pkg: String -> Actions.openApp(context, pkg) }

        Function("getBattery") {
            val bm = context.getSystemService(BatteryManager::class.java)
            val percent = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            if (bm == null || percent !in 0..100) null else mapOf("percent" to percent, "charging" to bm.isCharging)
        }

        // ----------------------------------------------------------------- Uygulamalar

        Function("getAppLabel") { pkg: String -> HomeHelper.appLabel(context, pkg) }

        AsyncFunction("listApps") {
            val ctx = context
            HomeHelper.launchableApps(ctx).map { mapOf("pkg" to it, "label" to (HomeHelper.appLabel(ctx, it) ?: it)) }
        }

        /** Uygulama simgesini "data:image/png;base64,..." olarak döndürür. */
        AsyncFunction("getAppIcon") { pkg: String, size: Int ->
            try {
                val drawable = context.packageManager.getApplicationIcon(pkg)
                val px = size.coerceIn(16, 512)
                val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
                drawable.setBounds(0, 0, px, px)
                drawable.draw(Canvas(bitmap))
                val out = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            } catch (_: Exception) {
                null
            }
        }

        // ----------------------------------------------------------------- Rehberden kişi seçme

        /**
         * Rehberden bir telefon numarası seçtirir. Sistem seçilen satır için geçici okuma izni
         * verdiğinden READ_CONTACTS izni gerekmez. İptal edilirse null döner.
         */
        AsyncFunction("pickContact") { promise: Promise ->
            val activity = appContext.currentActivity
            if (activity == null) {
                promise.reject("NO_ACTIVITY", "Ekran hazır değil", null)
                return@AsyncFunction
            }
            pendingContactPick?.resolve(null)
            pendingContactPick = promise
            activity.runOnUiThread {
                try {
                    activity.startActivityForResult(
                        Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI),
                        REQ_PICK_CONTACT,
                    )
                } catch (e: ActivityNotFoundException) {
                    pendingContactPick = null
                    promise.reject("NO_CONTACTS_APP", "Rehber uygulaması bulunamadı", e)
                }
            }
        }

        // ----------------------------------------------------------------- Kişi fotoğrafı

        /**
         * Galeriden bir fotoğraf seçtirir ve uygulamanın klasörüne kopyalar ([ContactPhotos]).
         * Sistem seçicisi kullanıldığı için depolama izni gerekmez. İptal edilirse null döner.
         */
        AsyncFunction("pickPhoto") { promise: Promise ->
            val activity = appContext.currentActivity
            if (activity == null) {
                promise.reject("NO_ACTIVITY", "Ekran hazır değil", null)
                return@AsyncFunction
            }
            pendingPhotoPick?.resolve(null)
            pendingPhotoPick = promise
            val pickers = buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*"))
                }
                add(Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE))
            }
            activity.runOnUiThread {
                val started = pickers.any { intent ->
                    try {
                        activity.startActivityForResult(intent, REQ_PICK_PHOTO)
                        true
                    } catch (_: ActivityNotFoundException) {
                        false
                    }
                }
                if (!started) {
                    pendingPhotoPick = null
                    promise.reject("NO_PHOTO_PICKER", "Fotoğraf seçici bulunamadı", null)
                }
            }
        }

        OnActivityResult { _, payload ->
            val uri = if (payload.resultCode == Activity.RESULT_OK) payload.data?.data else null
            when (payload.requestCode) {
                REQ_PICK_CONTACT -> {
                    val promise = pendingContactPick ?: return@OnActivityResult
                    pendingContactPick = null
                    promise.resolve(uri?.let { readPickedContact(it) }?.toMap())
                }
                REQ_PICK_PHOTO -> {
                    val promise = pendingPhotoPick ?: return@OnActivityResult
                    pendingPhotoPick = null
                    if (uri == null) {
                        promise.resolve(null)
                        return@OnActivityResult
                    }
                    val ctx = context
                    thread(name = "kolay-photo") {
                        val photo = ContactPhotos.import(ctx, uri)
                        if (photo != null) promise.resolve(photo)
                        else promise.reject("PHOTO_UNREADABLE", "Fotoğraf okunamadı", null)
                    }
                }
            }
        }
    }

    private fun openHomeSettings() {
        context.startFirst(listOf(Intent(Settings.ACTION_HOME_SETTINGS), Intent(Settings.ACTION_SETTINGS)))
    }

    private fun readPickedContact(uri: Uri): QuickContact? = runCatching {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
        context.contentResolver.query(uri, projection, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return@use null
            val number = c.getString(1)?.trim().orEmpty()
            if (number.isEmpty()) return@use null
            QuickContact(name = c.getString(0)?.trim().orEmpty().ifEmpty { number }, number = number)
        }
    }.onFailure { Log.w(TAG, "Seçilen kişi okunamadı: $uri", it) }.getOrNull()

    private companion object {
        const val TAG = "KolayTelefon"
        const val REQ_PICK_CONTACT = 0x4B01
        const val REQ_HOME_ROLE = 0x4B02
        const val REQ_PICK_PHOTO = 0x4B03
        const val CACHE_PREFS = "kolay_cache"
    }
}
