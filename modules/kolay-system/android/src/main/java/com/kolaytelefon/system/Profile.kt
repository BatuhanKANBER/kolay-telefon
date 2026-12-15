package com.kolaytelefon.system

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Ana ekranda tek dokunuşla aranacak kişi.
 *
 * [photo]: uygulamanın kendi klasörüne kopyalanmış fotoğrafın "file://" adresi ([ContactPhotos]).
 * [display]: bu kişi için ayrı seçilmiş görünüm; null ise [Profile.contactDisplay] geçerlidir.
 */
data class QuickContact(
    val name: String,
    val number: String,
    val photo: String? = null,
    val display: ContactDisplay? = null,
) {

    fun toJson(): JSONObject = JSONObject().put("name", name).put("number", number).apply {
        if (photo != null) put("photo", photo)
        if (display != null) put("display", display.name)
    }

    fun toMap(): Map<String, String?> = mapOf("name" to name, "number" to number, "photo" to photo)

    companion object {
        fun fromJson(o: JSONObject?): QuickContact? {
            if (o == null) return null
            val number = o.optString("number")
            if (number.isBlank()) return null
            // optString, JSON null için "null" yazısını döndürür.
            val photo = if (o.isNull("photo")) null else o.optString("photo").takeIf { it.startsWith("file://") }
            val display = ContactDisplay.entries.firstOrNull { it.name == o.optString("display") }
            return QuickContact(o.optString("name").ifBlank { number }, number, photo, display)
        }
    }
}

/**
 * Hava durumu için seçilen yer (Open-Meteo yer aramasından).
 *
 * [detail]: aynı adlı yerleri ayırmak için ilçe / il (ör. "İstanbul").
 */
data class WeatherPlace(val name: String, val detail: String, val lat: Double, val lon: Double) {

    fun toJson(): JSONObject = JSONObject().put("name", name).put("detail", detail).put("lat", lat).put("lon", lon)

    companion object {
        fun fromJson(o: JSONObject?): WeatherPlace? {
            if (o == null) return null
            val lat = o.optDouble("lat", Double.NaN)
            val lon = o.optDouble("lon", Double.NaN)
            val name = o.optString("name")
            if (name.isBlank() || lat.isNaN() || lon.isNaN() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
            return WeatherPlace(name, o.optString("detail"), lat, lon)
        }
    }
}

/**
 * Alarm çalan hatırlatıcı (ör. ilaç saati).
 *
 * [days]: ISO gün numaraları (1 = Pazartesi … 7 = Pazar); boşsa her gün çalar.
 */
data class Reminder(
    val id: String,
    val label: String,
    val hour: Int,
    val minute: Int,
    val days: List<Int>,
    val on: Boolean,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("label", label)
        .put("hour", hour)
        .put("minute", minute)
        .put("days", JSONArray(days))
        .put("on", on)

    companion object {
        fun fromJson(o: JSONObject?): Reminder? {
            if (o == null) return null
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: return null
            val days = o.optJSONArray("days")?.let { arr -> (0 until arr.length()).map { arr.optInt(it) } }
                ?.filter { it in 1..7 }?.distinct()?.sorted() ?: emptyList()
            return Reminder(
                id = id,
                label = o.optString("label").trim().take(60),
                hour = o.optInt("hour", 9).coerceIn(0, 23),
                minute = o.optInt("minute", 0).coerceIn(0, 59),
                days = days,
                on = o.optBoolean("on", true),
            )
        }
    }
}

/** Hızlı arama kişilerinin ana ekrandaki görünümü. İsimler JS tarafıyla aynı olmalı. */
enum class ContactLayout { LIST, GRID2, GRID3, GRID4 }

/** Kişi düğmesinde ne görünsün: ad ve fotoğraf, yalnızca ad, yalnızca fotoğraf. İsimler JS ile aynı. */
enum class ContactDisplay { BOTH, NAME, PHOTO }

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
    /** Kolay mod açıkken bildirim / hızlı ayarlar menüsü açılmasın ([StatusBarLockService]). */
    val statusBarLockOn: Boolean = false,
    // Ses
    val ringVolumeOn: Boolean = true,
    val ringVolumePercent: Int = 100,
    val callVolumeOn: Boolean = true,
    val callVolumePercent: Int = 100,
    val mediaVolumeOn: Boolean = false,
    val mediaVolumePercent: Int = 70,
    // Basit ana ekran
    val simpleHomeOn: Boolean = true,
    val homeBackground: String = DEFAULT_HOME_BACKGROUND,
    val sosButtonOn: Boolean = true,
    /** Ana ekranın en üstünde hava durumu ([weatherPlace] seçildiyse). */
    val weatherOn: Boolean = true,
    val weatherPlace: WeatherPlace? = null,
    /** Arka plan hava durumuna göre değişsin (güneşli, yağmurlu, gece…). */
    val weatherBackgroundOn: Boolean = false,
    val homeTiles: List<HomeTile> = listOf(HomeTile.PHONE, HomeTile.MESSAGES, HomeTile.CAMERA, HomeTile.GALLERY),
    val apps: List<String> = emptyList(),
    val contacts: List<QuickContact> = emptyList(),
    val contactLayout: ContactLayout = ContactLayout.LIST,
    /** Tüm kişiler için görünüm (kişide ayrıca seçilmediyse). */
    val contactDisplay: ContactDisplay = ContactDisplay.BOTH,
    val emergencyContact: QuickContact? = null,
    val settingsPin: String = "",
    // Hatırlatıcılar
    val reminders: List<Reminder> = emptyList(),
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
        put("statusBarLockOn", statusBarLockOn)
        put("ringVolumeOn", ringVolumeOn)
        put("ringVolumePercent", ringVolumePercent)
        put("callVolumeOn", callVolumeOn)
        put("callVolumePercent", callVolumePercent)
        put("mediaVolumeOn", mediaVolumeOn)
        put("mediaVolumePercent", mediaVolumePercent)
        put("simpleHomeOn", simpleHomeOn)
        put("homeBackground", homeBackground)
        put("sosButtonOn", sosButtonOn)
        put("weatherOn", weatherOn)
        put("weatherPlace", weatherPlace?.toJson() ?: JSONObject.NULL)
        put("weatherBackgroundOn", weatherBackgroundOn)
        put("homeTiles", JSONArray(homeTiles.map { it.name }))
        put("apps", JSONArray(apps))
        put("contacts", JSONArray(contacts.map { it.toJson() }))
        put("contactLayout", contactLayout.name)
        put("contactDisplay", contactDisplay.name)
        put("emergencyContact", emergencyContact?.toJson() ?: JSONObject.NULL)
        put("settingsPin", settingsPin)
        put("reminders", JSONArray(reminders.map { it.toJson() }))
    }.toString()

    companion object {
        const val DEFAULT_HOME_BACKGROUND = "#F6F5F0"
        private val HEX_COLOR = Regex("^#[0-9A-Fa-f]{6}$")

        /** Eksik ya da bozuk alanlar varsayılan değerleriyle doldurulur (ileri/geri uyumluluk). */
        fun fromJson(json: String?): Profile {
            val d = Profile()
            if (json.isNullOrBlank()) return d
            val o = runCatching { JSONObject(json) }.getOrNull() ?: return d
            val layout = ContactLayout.entries.firstOrNull { it.name == o.optString("contactLayout") } ?: d.contactLayout
            return Profile(
                fontScaleOn = o.optBoolean("fontScaleOn", d.fontScaleOn),
                fontScale = o.optDouble("fontScale", d.fontScale.toDouble()).toFloat().coerceIn(0.85f, 2.0f),
                brightnessOn = o.optBoolean("brightnessOn", d.brightnessOn),
                brightnessPercent = o.optInt("brightnessPercent", d.brightnessPercent).coerceIn(10, 100),
                screenTimeoutOn = o.optBoolean("screenTimeoutOn", d.screenTimeoutOn),
                screenTimeoutMs = o.optInt("screenTimeoutMs", d.screenTimeoutMs).coerceIn(15_000, 30 * 60_000),
                portraitLockOn = o.optBoolean("portraitLockOn", d.portraitLockOn),
                hapticOn = o.optBoolean("hapticOn", d.hapticOn),
                statusBarLockOn = o.optBoolean("statusBarLockOn", d.statusBarLockOn),
                ringVolumeOn = o.optBoolean("ringVolumeOn", d.ringVolumeOn),
                ringVolumePercent = o.optInt("ringVolumePercent", d.ringVolumePercent).coerceIn(10, 100),
                callVolumeOn = o.optBoolean("callVolumeOn", d.callVolumeOn),
                callVolumePercent = o.optInt("callVolumePercent", d.callVolumePercent).coerceIn(10, 100),
                mediaVolumeOn = o.optBoolean("mediaVolumeOn", d.mediaVolumeOn),
                mediaVolumePercent = o.optInt("mediaVolumePercent", d.mediaVolumePercent).coerceIn(10, 100),
                simpleHomeOn = o.optBoolean("simpleHomeOn", d.simpleHomeOn),
                homeBackground = o.optString("homeBackground").takeIf { HEX_COLOR.matches(it) } ?: d.homeBackground,
                sosButtonOn = o.optBoolean("sosButtonOn", d.sosButtonOn),
                weatherOn = o.optBoolean("weatherOn", d.weatherOn),
                weatherPlace = WeatherPlace.fromJson(o.optJSONObject("weatherPlace")),
                weatherBackgroundOn = o.optBoolean("weatherBackgroundOn", d.weatherBackgroundOn),
                homeTiles = o.optJSONArray("homeTiles")?.strings()
                    ?.mapNotNull { name -> HomeTile.entries.firstOrNull { it.name == name } }
                    ?.distinct() ?: d.homeTiles,
                apps = o.optJSONArray("apps")?.strings()?.distinct() ?: d.apps,
                contacts = o.optJSONArray("contacts")?.let { arr ->
                    (0 until arr.length()).mapNotNull { QuickContact.fromJson(arr.optJSONObject(it)) }
                } ?: d.contacts,
                contactLayout = layout,
                // Eski profillerde alan yok: önceki görünüm korunsun (liste = ad ve fotoğraf, ızgara = fotoğraf).
                contactDisplay = ContactDisplay.entries.firstOrNull { it.name == o.optString("contactDisplay") }
                    ?: if (layout == ContactLayout.LIST) ContactDisplay.BOTH else ContactDisplay.PHOTO,
                emergencyContact = QuickContact.fromJson(o.optJSONObject("emergencyContact")),
                settingsPin = o.optString("settingsPin", d.settingsPin),
                reminders = o.optJSONArray("reminders")?.let { arr ->
                    (0 until arr.length()).mapNotNull { Reminder.fromJson(arr.optJSONObject(it)) }.distinctBy { it.id }
                } ?: d.reminders,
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
