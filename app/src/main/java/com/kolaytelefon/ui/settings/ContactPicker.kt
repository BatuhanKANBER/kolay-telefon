package com.kolaytelefon.ui.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log
import androidx.activity.result.contract.ActivityResultContract
import com.kolaytelefon.data.QuickContact

/**
 * Rehberden bir telefon numarası seçtirir. Sistem, seçilen satırı okumak için geçici izin
 * verdiği için READ_CONTACTS izni gerekmez.
 */
class PickPhoneContact : ActivityResultContract<Unit, Uri?>() {
    override fun createIntent(context: Context, input: Unit) =
        Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        if (resultCode == Activity.RESULT_OK) intent?.data else null
}

fun readPickedContact(ctx: Context, uri: Uri): QuickContact? = runCatching {
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER,
    )
    ctx.contentResolver.query(uri, projection, null, null, null)?.use { c ->
        if (!c.moveToFirst()) return@use null
        val number = c.getString(1)?.trim().orEmpty()
        if (number.isEmpty()) return@use null
        QuickContact(name = c.getString(0)?.trim().orEmpty().ifEmpty { number }, number = number)
    }
}.onFailure { Log.w(TAG, "Seçilen kişi okunamadı: $uri", it) }.getOrNull()

private const val TAG = "KolayTelefon"
