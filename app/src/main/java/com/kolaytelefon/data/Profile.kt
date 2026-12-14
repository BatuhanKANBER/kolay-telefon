package com.kolaytelefon.data

import org.json.JSONArray
import org.json.JSONObject

/** Ana ekranda tek dokunuşla aranacak kişi. */
data class QuickContact(val name: String, val number: String) {

    fun toJson(): JSONObject = JSONObject().put("name", name).put("number", number)

    companion object {
        fun fromJson(o: JSONObject?): QuickContact? {
            if (o == null) return null
            val number = o.optString("number")
            if (number.isBlank()) return null
            return QuickContact(o.optString("name").ifBlank { number }, number)
        }
    }
}

/** Basit ana ekranda gösterilebilecek hazır düğmeler (sıra = ekrandaki sıra). */
enum class HomeTile(val label: String) {
    PHONE("Telefon"),
    MESSAGES("Mesajlar"),
    CAMERA("Kamera"),
    GALLERY("Fotoğraflar"),
    CONTACTS("Rehber"),
}

/**
 * Kolay mod açıkken telefona uygulanacak ayarlar.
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
    val homeTiles: Set<HomeTile> = setOf(HomeTile.PHONE, HomeTile.MESSAGES, HomeTile.CAMERA, HomeTile.GALLERY),
    val apps: List<String> = emptyList(),
    val contacts: List<QuickContact> = emptyList(),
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
        put("homeTiles", JSONArray(homeTiles.map { it.name }))
        put("apps", JSONArray(apps))
        put("contacts", JSONArray(contacts.map { it.toJson() }))
        emergencyContact?.let { put("emergencyContact", it.toJson()) }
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
                fontScale = o.optDouble("fontScale", d.fontScale.toDouble()).toFloat(),
                brightnessOn = o.optBoolean("brightnessOn", d.brightnessOn),
                brightnessPercent = o.optInt("brightnessPercent", d.brightnessPercent),
                screenTimeoutOn = o.optBoolean("screenTimeoutOn", d.screenTimeoutOn),
                screenTimeoutMs = o.optInt("screenTimeoutMs", d.screenTimeoutMs),
                portraitLockOn = o.optBoolean("portraitLockOn", d.portraitLockOn),
                hapticOn = o.optBoolean("hapticOn", d.hapticOn),
                ringVolumeOn = o.optBoolean("ringVolumeOn", d.ringVolumeOn),
                ringVolumePercent = o.optInt("ringVolumePercent", d.ringVolumePercent),
                callVolumeOn = o.optBoolean("callVolumeOn", d.callVolumeOn),
                callVolumePercent = o.optInt("callVolumePercent", d.callVolumePercent),
                mediaVolumeOn = o.optBoolean("mediaVolumeOn", d.mediaVolumeOn),
                mediaVolumePercent = o.optInt("mediaVolumePercent", d.mediaVolumePercent),
                simpleHomeOn = o.optBoolean("simpleHomeOn", d.simpleHomeOn),
                homeTiles = o.optJSONArray("homeTiles")?.strings()
                    ?.mapNotNull { name -> HomeTile.entries.firstOrNull { it.name == name } }
                    ?.toSet() ?: d.homeTiles,
                apps = o.optJSONArray("apps")?.strings() ?: d.apps,
                contacts = o.optJSONArray("contacts")?.let { arr ->
                    (0 until arr.length()).mapNotNull { QuickContact.fromJson(arr.optJSONObject(it)) }
                } ?: d.contacts,
                emergencyContact = QuickContact.fromJson(o.optJSONObject("emergencyContact")),
                settingsPin = o.optString("settingsPin", d.settingsPin),
            )
        }

        private fun JSONArray.strings(): List<String> =
            (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }
    }
}
