package com.kolaytelefon.system

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Telephony
import android.telecom.TelecomManager
import android.util.Log
import android.widget.Toast

/** Ana ekrandaki düğmelerin açtığı uygulamalar ve aramalar. */
object Actions {

    fun hasCallPermission(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

    fun hasContactsPermission(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    /**
     * İzin varsa doğrudan arar, yoksa numarayı tuşlanmış olarak telefon uygulamasını açar.
     * (112 gibi acil numaralarda Android, izin olsa da tuş takımını açar.)
     */
    fun call(ctx: Context, number: String) {
        val uri = Uri.fromParts("tel", number, null)
        if (hasCallPermission(ctx) && placeCall(ctx, uri)) return
        ctx.startFirst(
            listOfNotNull(
                if (hasCallPermission(ctx)) Intent(Intent.ACTION_CALL, uri) else null,
                Intent(Intent.ACTION_DIAL, uri),
            ),
        )
    }

    /** Aramayı doğrudan sisteme verir; araya başka bir uygulama ya da "hangisiyle açılsın" penceresi girmez. */
    private fun placeCall(ctx: Context, uri: Uri): Boolean {
        if (!ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) return false
        val telecom = ctx.getSystemService(TelecomManager::class.java) ?: return false
        return try {
            telecom.placeCall(uri, null)
            true
        } catch (e: RuntimeException) {
            Log.w("KolayTelefon", "Doğrudan arama başlatılamadı", e)
            false
        }
    }

    fun openTile(ctx: Context, tile: HomeTile) {
        val candidates = when (tile) {
            HomeTile.PHONE -> listOf(Intent(Intent.ACTION_DIAL))
            HomeTile.MESSAGES -> listOfNotNull(
                Telephony.Sms.getDefaultSmsPackage(ctx)?.let { ctx.packageManager.getLaunchIntentForPackage(it) },
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING),
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            )
            HomeTile.CAMERA -> listOf(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            HomeTile.GALLERY -> listOf(
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY),
                Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI),
            )
            HomeTile.CONTACTS -> listOf(
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CONTACTS),
                Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI),
            )
        }
        ctx.startFirst(candidates)
    }

    fun openApp(ctx: Context, pkg: String) {
        ctx.startFirst(listOfNotNull(ctx.packageManager.getLaunchIntentForPackage(pkg)))
    }
}

/** Listedeki ilk açılabilen intent'i başlatır; hiçbiri açılamazsa kullanıcıya söyler. */
fun Context.startFirst(intents: List<Intent>): Boolean {
    for (intent in intents) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return true
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        }
    }
    val appContext = applicationContext
    Handler(Looper.getMainLooper()).post {
        Toast.makeText(appContext, "Bu uygulama açılamadı", Toast.LENGTH_LONG).show()
    }
    return false
}
