package com.kolaytelefon.system

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.view.Surface
import com.kolaytelefon.data.Profile
import kotlin.math.roundToInt

/**
 * Telefonun tek bir ayarı.
 *
 * Kolay mod açılırken önce [capture] ile mevcut değer okunup saklanır, sonra [apply] çalışır.
 * Kolay mod kapanınca saklanan değer [restore] ile geri yazılır. Böylece telefon,
 * uygulamadan önceki haline döner.
 */
abstract class Feature(
    val key: String,
    val title: String,
    /** "Sistem ayarlarını değiştirme" (WRITE_SETTINGS) izni gerekiyor mu? */
    val needsWriteSettings: Boolean,
) {
    abstract fun isOn(p: Profile): Boolean

    /** Profilde bu ayarı etkileyen her şeyin özeti. Değişirse ayar yeniden uygulanır. */
    abstract fun target(p: Profile): String

    /** Telefondaki mevcut değeri metin olarak okur. */
    abstract fun capture(ctx: Context): String

    abstract fun apply(ctx: Context, p: Profile)

    abstract fun restore(ctx: Context, saved: String)
}

// ---------------------------------------------------------------------------------------------
// Settings.System yardımcıları
// ---------------------------------------------------------------------------------------------

private fun Context.getSystemInt(name: String, default: Int): Int =
    Settings.System.getInt(contentResolver, name, default)

private fun Context.putSystemInt(name: String, value: Int) {
    check(Settings.System.putInt(contentResolver, name, value)) { "Ayar yazılamadı ($name)" }
}

private fun Context.putSystemFloat(name: String, value: Float) {
    check(Settings.System.putFloat(contentResolver, name, value)) { "Ayar yazılamadı ($name)" }
}

private fun String.ints(): List<Int> = split(';').map { it.trim().toInt() }

// ---------------------------------------------------------------------------------------------
// Ekran
// ---------------------------------------------------------------------------------------------

object FontScaleFeature : Feature("font_scale", "Yazı boyutu", needsWriteSettings = true) {
    override fun isOn(p: Profile) = p.fontScaleOn
    override fun target(p: Profile) = if (p.fontScaleOn) "on:${p.fontScale}" else "off"

    override fun capture(ctx: Context) =
        Settings.System.getFloat(ctx.contentResolver, Settings.System.FONT_SCALE, 1f).toString()

    override fun apply(ctx: Context, p: Profile) =
        ctx.putSystemFloat(Settings.System.FONT_SCALE, p.fontScale)

    override fun restore(ctx: Context, saved: String) =
        ctx.putSystemFloat(Settings.System.FONT_SCALE, saved.toFloatOrNull() ?: 1f)
}

object BrightnessFeature : Feature("brightness", "Ekran parlaklığı", needsWriteSettings = true) {
    override fun isOn(p: Profile) = p.brightnessOn
    override fun target(p: Profile) = if (p.brightnessOn) "on:${p.brightnessPercent}" else "off"

    /** "mod;değer" — otomatik parlaklık açık mıydı ve seviye neydi. */
    override fun capture(ctx: Context): String {
        val mode = ctx.getSystemInt(
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
        )
        val value = ctx.getSystemInt(Settings.System.SCREEN_BRIGHTNESS, maxBrightness() / 2)
        return "$mode;$value"
    }

    override fun apply(ctx: Context, p: Profile) {
        ctx.putSystemInt(
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
        )
        val max = maxBrightness()
        val value = (max * p.brightnessPercent / 100f).roundToInt().coerceIn(1, max)
        ctx.putSystemInt(Settings.System.SCREEN_BRIGHTNESS, value)
    }

    override fun restore(ctx: Context, saved: String) {
        val (mode, value) = saved.ints()
        ctx.putSystemInt(Settings.System.SCREEN_BRIGHTNESS, value)
        ctx.putSystemInt(Settings.System.SCREEN_BRIGHTNESS_MODE, mode)
    }

    /** Çoğu cihazda 255; bazı üreticilerde daha yüksek bir ölçek kullanılır. */
    @SuppressLint("DiscouragedApi")
    private fun maxBrightness(): Int {
        val res = Resources.getSystem()
        val id = res.getIdentifier("config_screenBrightnessSettingMaximum", "integer", "android")
        val max = if (id != 0) runCatching { res.getInteger(id) }.getOrDefault(255) else 255
        return if (max > 0) max else 255
    }
}

object ScreenTimeoutFeature : Feature("screen_timeout", "Ekran kapanma süresi", needsWriteSettings = true) {
    override fun isOn(p: Profile) = p.screenTimeoutOn
    override fun target(p: Profile) = if (p.screenTimeoutOn) "on:${p.screenTimeoutMs}" else "off"

    override fun capture(ctx: Context) =
        ctx.getSystemInt(Settings.System.SCREEN_OFF_TIMEOUT, 30_000).toString()

    override fun apply(ctx: Context, p: Profile) =
        ctx.putSystemInt(Settings.System.SCREEN_OFF_TIMEOUT, p.screenTimeoutMs)

    override fun restore(ctx: Context, saved: String) =
        ctx.putSystemInt(Settings.System.SCREEN_OFF_TIMEOUT, saved.toInt())
}

object PortraitLockFeature : Feature("portrait_lock", "Ekranı dik tut", needsWriteSettings = true) {
    override fun isOn(p: Profile) = p.portraitLockOn
    override fun target(p: Profile) = if (p.portraitLockOn) "on" else "off"

    /** "otomatik döndürme;sabit yön" */
    override fun capture(ctx: Context): String {
        val auto = ctx.getSystemInt(Settings.System.ACCELEROMETER_ROTATION, 1)
        val rotation = ctx.getSystemInt(Settings.System.USER_ROTATION, Surface.ROTATION_0)
        return "$auto;$rotation"
    }

    override fun apply(ctx: Context, p: Profile) {
        ctx.putSystemInt(Settings.System.USER_ROTATION, Surface.ROTATION_0)
        ctx.putSystemInt(Settings.System.ACCELEROMETER_ROTATION, 0)
    }

    override fun restore(ctx: Context, saved: String) {
        val (auto, rotation) = saved.ints()
        ctx.putSystemInt(Settings.System.USER_ROTATION, rotation)
        ctx.putSystemInt(Settings.System.ACCELEROMETER_ROTATION, auto)
    }
}

// Android 13'te kullanımdan kaldırıldı ama sistem geriye dönük uyumluluk için hâlâ okuyor:
// 0 ise dokunma titreşimi kapalı sayılır.
@Suppress("DEPRECATION")
object HapticFeature : Feature("haptic", "Dokunuşta titreşim", needsWriteSettings = true) {
    override fun isOn(p: Profile) = p.hapticOn
    override fun target(p: Profile) = if (p.hapticOn) "on" else "off"

    override fun capture(ctx: Context) =
        ctx.getSystemInt(Settings.System.HAPTIC_FEEDBACK_ENABLED, 1).toString()

    override fun apply(ctx: Context, p: Profile) =
        ctx.putSystemInt(Settings.System.HAPTIC_FEEDBACK_ENABLED, 1)

    override fun restore(ctx: Context, saved: String) =
        ctx.putSystemInt(Settings.System.HAPTIC_FEEDBACK_ENABLED, saved.toInt())
}

// ---------------------------------------------------------------------------------------------
// Ses
// ---------------------------------------------------------------------------------------------

class VolumeFeature(
    key: String,
    title: String,
    private val stream: Int,
    private val on: (Profile) -> Boolean,
    private val percent: (Profile) -> Int,
) : Feature(key, title, needsWriteSettings = false) {

    override fun isOn(p: Profile) = on(p)
    override fun target(p: Profile) = if (on(p)) "on:${percent(p)}" else "off"

    /** "ses seviyesi;zil modu" */
    override fun capture(ctx: Context): String {
        val am = ctx.audio()
        return "${am.getStreamVolume(stream)};${am.ringerMode}"
    }

    override fun apply(ctx: Context, p: Profile) {
        val am = ctx.audio()
        if (stream == AudioManager.STREAM_RING && am.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            // Sessiz/titreşim modundan çık; aksi halde zil sesi seviyesinin anlamı yok.
            am.ringerMode = AudioManager.RINGER_MODE_NORMAL
        }
        val min = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) am.getStreamMinVolume(stream) else 0
        val max = am.getStreamMaxVolume(stream)
        val volume = (min + (max - min) * percent(p) / 100f).roundToInt().coerceIn(maxOf(min, 1), max)
        am.setStreamVolume(stream, volume, 0)
    }

    override fun restore(ctx: Context, saved: String) {
        val am = ctx.audio()
        val parts = saved.ints()
        am.setStreamVolume(stream, parts[0], 0)
        val mode = parts.getOrNull(1)
        if (stream == AudioManager.STREAM_RING && mode != null && am.ringerMode != mode) {
            am.ringerMode = mode
        }
    }

    private fun Context.audio() = getSystemService(AudioManager::class.java)
}

// ---------------------------------------------------------------------------------------------
// Basit ana ekran
// ---------------------------------------------------------------------------------------------

object SimpleHomeFeature : Feature("simple_home", "Basit ana ekran", needsWriteSettings = false) {
    override fun isOn(p: Profile) = p.simpleHomeOn
    override fun target(p: Profile) = if (p.simpleHomeOn) "on" else "off"

    /** Önceki ana ekran uygulamasının paket adı (bilinmiyorsa boş). */
    override fun capture(ctx: Context): String =
        HomeHelper.currentDefaultHomePackage(ctx)?.takeIf { it != ctx.packageName }.orEmpty()

    override fun apply(ctx: Context, p: Profile) = HomeHelper.setSimpleHomeEnabled(ctx, true)

    /** Bileşen kapatılınca sistem otomatik olarak diğer ana ekrana döner. */
    override fun restore(ctx: Context, saved: String) = HomeHelper.setSimpleHomeEnabled(ctx, false)
}

object Features {
    val ringVolume = VolumeFeature(
        "ring_volume", "Zil sesi", AudioManager.STREAM_RING,
        on = { it.ringVolumeOn }, percent = { it.ringVolumePercent },
    )
    val callVolume = VolumeFeature(
        "call_volume", "Görüşme sesi", AudioManager.STREAM_VOICE_CALL,
        on = { it.callVolumeOn }, percent = { it.callVolumePercent },
    )
    val mediaVolume = VolumeFeature(
        "media_volume", "Medya sesi", AudioManager.STREAM_MUSIC,
        on = { it.mediaVolumeOn }, percent = { it.mediaVolumePercent },
    )

    val all: List<Feature> = listOf(
        FontScaleFeature,
        BrightnessFeature,
        ScreenTimeoutFeature,
        PortraitLockFeature,
        HapticFeature,
        ringVolume,
        callVolume,
        mediaVolume,
        SimpleHomeFeature,
    )
}
