package com.kolaytelefon.system

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Ana ekranda tek dokunuşla aranacak kişi.
 *
 * [photo]: uygulamanın kendi klasörüne kopyalanmış fotoğrafın "file://" adresi ([ContactPhotos]).
 */
data class QuickContact(val name: String, val number: String, val photo: String? = null) {

    fun toJson(): JSONObject = JSONObject().put("name", name).put("number", number).apply {
        if (photo != null) put("photo", photo)
    }

    fun toMap(): Map<String, String?> = mapOf("name" to name, "number" to number, "photo" to photo)

    companion object {
        fun fromJson(o: JSONObject?): QuickContact? {
            if (o == null) return null
            val number = o.optString("number")
            if (number.isBlank()) return null
            // optString, JSON null için "null" yazısını döndürür.
            val photo = if (o.isNull("photo")) null else o.optString("photo").takeIf { it.startsWith("file://") }
            return QuickContact(o.optString("name").ifBlank { number }, number, photo)
        }
    }
}

/** Hızlı arama kişilerinin ana ekrandaki görünümü. İsimler JS tarafıyla aynı olmalı. */
enum class ContactLayout { LIST, GRID2, GRID3, GRID4 }

/** Basit ana ekranda gösterilebilecek hazır düğmeler. İsimler JS tarafıyla aynı olmalı. */
enum class HomeTile { PHONE, MESSAGES, CAMERA, GALLERY, CONTACTS }

/**
 * Kolay mod açıkken telefona uygulanacak ayarlar. Arayüz (JS) bu nesneyi JSON olarak okur/yazar.
 *
 * Her ayarın bir "...On" anahtarı vardır: kapalıysa uygulama o ayara hiç dokunmaz.
 * Kolay mod kapalıyken bu değerler yalnızca saklanır, telefona uygulanmaz.
 */
data class Profile(
    // Ekran
    val fontScaleOn: Boolean = true,
    val fontScale: Float = 1.3f,
    val brightnessOn: Boolean = false,
    val brightnessPercent: Int = 80,
    val screenTimeoutOn: Boolean = true,
    val screenTimeoutMs: Int = 5 * 60_000,
    val portraitLockOn: Boolean = true,
    val hapticOn: Boolean = true,
    // Ses
    val ringVolumeOn: Boolean = true,
    val ringVolumePercent: Int = 100,
    val callVolumeOn: Boolean = true,
    val callVolumePercent: Int = 100,
    val mediaVolumeOn: Boolean = false,
    val mediaVolumePercent: Int = 70,
    // Basit ana ekran
    val simpleHomeOn: Boolean = true,
    val sosButtonOn: Boolean = true,
    val homeTiles: List<HomeTile> = listOf(HomeTile.PHONE, HomeTile.MESSAGES, HomeTile.CAMERA, HomeTile.GALLERY),
    val apps: List<String> = emptyList(),
    val contacts: List<QuickContact> = emptyList(),
    val contactLayout: ContactLayout = ContactLayout.LIST,
    val emergencyContact: QuickContact? = null,
    val settingsPin: String = "",
) {

    fun toJson(): String = JSONObject().apply {
        put("fontScaleOn", fontScaleOn)
        put("fontScale", fontScale.toDouble())
        put("brightnessOn", brightnessOn)
        put("brightnessPercent", brightnessPercent)
        put("screenTimeoutOn", screenTimeoutOn)
        put("screenTimeoutMs", screenTimeoutMs)
        put("portraitLockOn", portraitLockOn)
        put("hapticOn", hapticOn)
        put("ringVolumeOn", ringVolumeOn)
        put("ringVolumePercent", ringVolumePercent)
        put("callVolumeOn", callVolumeOn)
        put("callVolumePercent", callVolumePercent)
        put("mediaVolumeOn", mediaVolumeOn)
        put("mediaVolumePercent", mediaVolumePercent)
        put("simpleHomeOn", simpleHomeOn)
        put("sosButtonOn", sosButtonOn)
        put("homeTiles", JSONArray(homeTiles.map { it.name }))
        put("apps", JSONArray(apps))
        put("contacts", JSONArray(contacts.map { it.toJson() }))
        put("contactLayout", contactLayout.name)
        put("emergencyContact", emergencyContact?.toJson() ?: JSONObject.NULL)
        put("settingsPin", settingsPin)
    }.toString()

    companion object {
        /** Eksik ya da bozuk alanlar varsayılan değerleriyle doldurulur (ileri/geri uyumluluk). */
        fun fromJson(json: String?): Profile {
            val d = Profile()
            if (json.isNullOrBlank()) return d
            val o = runCatching { JSONObject(json) }.getOrNull() ?: return d
            return Profile(
                fontScaleOn = o.optBoolean("fontScaleOn", d.fontScaleOn),
                fontScale = o.optDouble("fontScale", d.fontScale.toDouble()).toFloat().coerceIn(0.85f, 2.0f),
                brightnessOn = o.optBoolean("brightnessOn", d.brightnessOn),
                brightnessPercent = o.optInt("brightnessPercent", d.brightnessPercent).coerceIn(10, 100),
                screenTimeoutOn = o.optBoolean("screenTimeoutOn", d.screenTimeoutOn),
                screenTimeoutMs = o.optInt("screenTimeoutMs", d.screenTimeoutMs).coerceIn(15_000, 30 * 60_000),
                portraitLockOn = o.optBoolean("portraitLockOn", d.portraitLockOn),
                hapticOn = o.optBoolean("hapticOn", d.hapticOn),
                ringVolumeOn = o.optBoolean("ringVolumeOn", d.ringVolumeOn),
                ringVolumePercent = o.optInt("ringVolumePercent", d.ringVolumePercent).coerceIn(10, 100),
                callVolumeOn = o.optBoolean("callVolumeOn", d.callVolumeOn),
                callVolumePercent = o.optInt("callVolumePercent", d.callVolumePercent).coerceIn(10, 100),
                mediaVolumeOn = o.optBoolean("mediaVolumeOn", d.mediaVolumeOn),
                mediaVolumePercent = o.optInt("mediaVolumePercent", d.mediaVolumePercent).coerceIn(10, 100),
                simpleHomeOn = o.optBoolean("simpleHomeOn", d.simpleHomeOn),
                sosButtonOn = o.optBoolean("sosButtonOn", d.sosButtonOn),
                homeTiles = o.optJSONArray("homeTiles")?.strings()
                    ?.mapNotNull { name -> HomeTile.entries.firstOrNull { it.name == name } }
                    ?.distinct() ?: d.homeTiles,
                apps = o.optJSONArray("apps")?.strings()?.distinct() ?: d.apps,
                contacts = o.optJSONArray("contacts")?.let { arr ->
                    (0 until arr.length()).mapNotNull { QuickContact.fromJson(arr.optJSONObject(it)) }
                } ?: d.contacts,
                contactLayout = ContactLayout.entries.firstOrNull { it.name == o.optString("contactLayout") }
                    ?: d.contactLayout,
                emergencyContact = QuickContact.fromJson(o.optJSONObject("emergencyContact")),
                settingsPin = o.optString("settingsPin", d.settingsPin),
            )
        }

        private fun JSONArray.strings(): List<String> =
            (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }
    }
}

/** Seçilen ayarları cihazda saklar. */
class ProfileStore private constructor(context: Context) {

    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)

    @Volatile
    var current: Profile = Profile.fromJson(prefs.getString(KEY, null))
        private set

    /** Profili değiştirir; (eski, yeni) çiftini döndürür. */
    @Synchronized
    fun replace(new: Profile): Pair<Profile, Profile> {
        val old = current
        if (new != old) {
            current = new
            prefs.edit().putString(KEY, new.toJson()).apply()
        }
        return old to new
    }

    companion object {
        private const val KEY = "profile_json"

        @Volatile
        private var instance: ProfileStore? = null

        fun get(context: Context): ProfileStore =
            instance ?: synchronized(this) {
                instance ?: ProfileStore(context.applicationContext).also { instance = it }
            }
    }
}
