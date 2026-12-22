package com.kolaytelefon.system

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.ContactsContract.PhoneLookup
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min

/**
 * Hızlı arama kişilerinin fotoğrafları.
 *
 * Seçilen görüntü kare olarak kırpılır, küçültülür ve uygulamanın kendi klasörüne kopyalanır.
 * Böylece galeriden fotoğraf silinse ya da geçici okuma izni bitse bile ana ekranda görünmeye
 * devam eder; depolama izni de gerekmez.
 */
object ContactPhotos {

    private const val TAG = "KolayTelefon"
    private const val DIR = "contact-photos"
    private const val SIZE = 512
    private const val PRUNE_GRACE_MS = 60_000L
    private val TR_NUMBER = Regex("(?:\\+90|0090|90|0)?([2-5]\\d{9})")

    private fun dir(context: Context) = File(context.filesDir, DIR)

    /** Görüntüyü içe alır; "file://..." adresini, okunamazsa null döndürür. Ana iş parçacığında çağırmayın. */
    fun import(context: Context, uri: Uri): String? = runCatching {
        val resolver = context.contentResolver

        // Yalnızca boyutları okur (inJustDecodeBounds iken decodeStream her zaman null döndürür).
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val header = resolver.openInputStream(uri) ?: return null
        header.use { BitmapFactory.decodeStream(it, null, bounds) }
        val shortSide = min(bounds.outWidth, bounds.outHeight)
        if (shortSide <= 0) return null

        // Belleği korumak için gerekenden çok büyük görüntüleri çözerken küçült.
        var sample = 1
        while (shortSide / (sample * 2) >= SIZE) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        val orientation = resolver.openInputStream(uri)?.use {
            runCatching { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
                .getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val side = min(decoded.width, decoded.height)
        val matrix = Matrix().apply {
            val scale = min(1f, SIZE.toFloat() / side)
            postScale(scale, scale)
            applyExif(orientation)
        }
        val square = Bitmap.createBitmap(
            decoded,
            (decoded.width - side) / 2,
            (decoded.height - side) / 2,
            side,
            side,
            matrix,
            true,
        )

        val folder = dir(context).apply { mkdirs() }
        val file = File(folder, "${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { square.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        Uri.fromFile(file).toString()
    }.onFailure { Log.w(TAG, "Fotoğraf içe alınamadı: $uri", it) }.getOrNull()

    /**
     * Numaranın rehberde kayıtlı fotoğrafını içe alır. Fotoğraf yoksa ya da READ_CONTACTS izni
     * verilmediyse null döner. Ana iş parçacığında çağırmayın.
     */
    fun importFromContacts(context: Context, number: String): String? {
        if (number.isBlank() || !Actions.hasContactsPermission(context)) return null
        val photo = spellings(number).firstNotNullOfOrNull { findPhotoUri(context, it) } ?: return null
        return import(context, Uri.parse(photo))
    }

    private fun findPhotoUri(context: Context, number: String): String? = runCatching {
        val lookup = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        context.contentResolver.query(lookup, arrayOf(PhoneLookup.PHOTO_URI), null, null, null)?.use { c ->
            generateSequence { if (c.moveToNext()) c.getString(0).orEmpty() else null }.firstOrNull { it.isNotEmpty() }
        }
    }.onFailure { Log.w(TAG, "Rehber fotoğrafı aranamadı", it) }.getOrNull()

    /**
     * Numaranın olası yazımları. Android "0555…" ile "+90555…" numaralarını yalnızca telefonun
     * ülkesi Türkiye ise eşleştirir; SIM'siz ya da yurt dışı ayarlı telefonda da bulunsun.
     */
    private fun spellings(number: String): List<String> {
        val local = TR_NUMBER.matchEntire(number.filter { it.isDigit() || it == '+' })?.groupValues?.get(1)
        return if (local == null) listOf(number) else listOf(number, "+90$local", "0$local", local)
    }

    /** Profilde artık kullanılmayan fotoğraf dosyalarını siler (yeni alınıp henüz kaydedilmemiş olanlara dokunmaz). */
    fun prune(context: Context, profile: Profile) {
        val keep = (profile.contacts.map { it.photo } + profile.emergencyContact?.photo)
            .mapNotNull { it?.let(Uri::parse)?.lastPathSegment }
            .toSet()
        val before = System.currentTimeMillis() - PRUNE_GRACE_MS
        dir(context).listFiles()?.filter { it.name !in keep && it.lastModified() < before }?.forEach { it.delete() }
    }

    /** EXIF yönünü (telefon yan tutularak çekilen fotoğraflar) düzeltir. */
    private fun Matrix.applyExif(orientation: Int) {
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(-90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(-90f)
        }
    }
}
