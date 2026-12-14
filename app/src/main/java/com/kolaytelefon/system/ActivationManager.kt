package com.kolaytelefon.system

import android.content.Context
import androidx.core.content.edit
import com.kolaytelefon.data.Profile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Bir uygulama / geri yükleme işleminin sonucu. */
data class Report(
    /** "Ayar adı: neden" biçiminde, başarısız olan işlemler. */
    val failures: List<String> = emptyList(),
    /** Basit ana ekran az önce etkinleştirildi (varsayılan yapılması istenmeli). */
    val homeEnabled: Boolean = false,
    /** Basit ana ekran kapatıldı; değer, önceki ana ekranın paket adı (boş olabilir). */
    val restoredHome: String? = null,
)

/**
 * Kolay modu açar/kapatır.
 *
 * Bir ayar ilk kez uygulanmadan ÖNCE telefondaki değeri "anlık görüntü" (snapshot) olarak
 * diske yazılır (commit = senkron). Kolay mod kapatılınca bu değerler geri yüklenir.
 * Anlık görüntü yalnızca yoksa alınır; böylece uygulama çökse ya da telefon yeniden başlasa
 * bile gerçek "orijinal" değer kaybolmaz.
 */
class ActivationManager private constructor(private val context: Context) {

    private val prefs = context.getSharedPreferences("activation", Context.MODE_PRIVATE)

    private val _active = MutableStateFlow(prefs.getBoolean(KEY_ACTIVE, false))
    val active: StateFlow<Boolean> = _active.asStateFlow()
    val isActive: Boolean get() = _active.value

    /** Henüz eski haline döndürülemeyen ayarların adları. */
    private val _pendingRestore = MutableStateFlow(pendingTitles())
    val pendingRestore: StateFlow<List<String>> = _pendingRestore.asStateFlow()

    @Synchronized
    fun activate(profile: Profile): Report {
        setActive(true)
        return applyFeatures(Features.all, profile).also { refreshPending() }
    }

    /** Kolay mod açıkken yapılan değişiklikleri anında telefona yansıtır. */
    @Synchronized
    fun onProfileChanged(old: Profile, new: Profile): Report {
        if (!isActive) return Report()
        val changed = Features.all.filter { it.target(old) != it.target(new) }
        if (changed.isEmpty()) return Report()
        return applyFeatures(changed, new).also { refreshPending() }
    }

    /** Tüm ayarları Kolay mod öncesindeki haline döndürür. */
    @Synchronized
    fun deactivate(): Report {
        val failures = mutableListOf<String>()
        var restoredHome: String? = null
        for (feature in Features.all.asReversed()) {
            val saved = snapshot(feature) ?: continue
            try {
                feature.restore(context, saved)
                clearSnapshot(feature)
                if (feature === SimpleHomeFeature) restoredHome = saved
            } catch (e: Exception) {
                // Anlık görüntü silinmez: izin verildikten sonra "Tekrar dene" ile geri yüklenebilir.
                failures += "${feature.title}: ${e.toTurkishMessage()}"
            }
        }
        setActive(false)
        refreshPending()
        return Report(failures = failures, restoredHome = restoredHome)
    }

    private fun applyFeatures(features: List<Feature>, profile: Profile): Report {
        val failures = mutableListOf<String>()
        var homeEnabled = false
        var restoredHome: String? = null

        for (feature in features) {
            val saved = snapshot(feature)
            if (feature.isOn(profile)) {
                val original = saved ?: try {
                    feature.capture(context).also { saveSnapshot(feature, it) }
                } catch (e: Exception) {
                    failures += "${feature.title}: ${e.toTurkishMessage()}"
                    continue
                }
                try {
                    feature.apply(context, profile)
                    if (feature === SimpleHomeFeature) homeEnabled = true
                } catch (e: Exception) {
                    failures += "${feature.title}: ${e.toTurkishMessage()}"
                    if (saved == null) {
                        // İlk kez uygulanıyordu: yarım kalan değişikliği geri al ve kaydı sil.
                        runCatching { feature.restore(context, original) }
                        clearSnapshot(feature)
                    }
                }
            } else if (saved != null) {
                // Ayar Kolay mod açıkken kapatıldı: yalnızca bu ayarı eski haline döndür.
                try {
                    feature.restore(context, saved)
                    clearSnapshot(feature)
                    if (feature === SimpleHomeFeature) restoredHome = saved
                } catch (e: Exception) {
                    failures += "${feature.title}: ${e.toTurkishMessage()}"
                }
            }
        }
        return Report(failures, homeEnabled, restoredHome)
    }

    private fun setActive(value: Boolean) {
        prefs.edit(commit = true) { putBoolean(KEY_ACTIVE, value) }
        _active.value = value
    }

    private fun snapshot(feature: Feature): String? = prefs.getString(snapshotKey(feature), null)

    private fun saveSnapshot(feature: Feature, value: String) {
        prefs.edit(commit = true) { putString(snapshotKey(feature), value) }
    }

    private fun clearSnapshot(feature: Feature) {
        prefs.edit(commit = true) { remove(snapshotKey(feature)) }
    }

    private fun snapshotKey(feature: Feature) = "snapshot_${feature.key}"

    private fun pendingTitles(): List<String> =
        Features.all.filter { prefs.contains(snapshotKey(it)) }.map { it.title }

    private fun refreshPending() {
        _pendingRestore.value = pendingTitles()
    }

    companion object {
        private const val KEY_ACTIVE = "active"

        @Volatile
        private var instance: ActivationManager? = null

        fun get(context: Context): ActivationManager =
            instance ?: synchronized(this) {
                instance ?: ActivationManager(context.applicationContext).also { instance = it }
            }
    }
}

internal fun Throwable.toTurkishMessage(): String = when {
    this is SecurityException && message?.contains("Do Not Disturb", ignoreCase = true) == true ->
        "Rahatsız Etmeyin modu açık (bunun için ek izin gerekli)"
    this is SecurityException -> "izin verilmedi"
    else -> message ?: javaClass.simpleName
}
