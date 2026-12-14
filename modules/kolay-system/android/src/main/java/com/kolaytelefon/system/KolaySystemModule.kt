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
import android.provider.Settings
import android.util.Base64
import android.util.Log
import expo.modules.kotlin.Promise
import expo.modules.kotlin.exception.Exceptions
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import java.io.ByteArrayOutputStream

/**
 * JS ile telefon sistemi arasındaki köprü. Ayar uygulama / geri yükleme mantığının tamamı
 * Kotlin tarafında ([ActivationManager]) çalışır; JS yalnızca arayüzü çizer.
 */
class KolaySystemModule : Module() {

    private val context: Context
        get() = appContext.reactContext?.applicationContext ?: throw Exceptions.ReactContextLost()

    private var pendingContactPick: Promise? = null

    override fun definition() = ModuleDefinition {
        Name("KolaySystem")

        // ----------------------------------------------------------------- Profil ve Kolay mod

        Function("getProfile") {
            ProfileStore.get(context).current.toJson()
        }

        /** Profili kaydeder. Kolay mod açıksa değişen ayarlar anında telefona uygulanır. */
        Function("updateProfile") { json: String ->
            val (old, new) = ProfileStore.get(context).replace(Profile.fromJson(json))
            ActivationManager.get(context).onProfileChanged(old, new).toMap()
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

        OnActivityResult { _, payload ->
            if (payload.requestCode != REQ_PICK_CONTACT) return@OnActivityResult
            val promise = pendingContactPick ?: return@OnActivityResult
            pendingContactPick = null
            val uri = if (payload.resultCode == Activity.RESULT_OK) payload.data?.data else null
            promise.resolve(uri?.let { readPickedContact(it) }?.toMap())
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
    }
}
