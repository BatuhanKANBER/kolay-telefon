package com.kolaytelefon.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Kullanıcının seçtiği [Profile]'ı saklar ve değişiklikleri yayınlar. */
class ProfileRepository private constructor(context: Context) {

    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)
    private val _profile = MutableStateFlow(Profile.fromJson(prefs.getString(KEY_PROFILE, null)))

    val profile: StateFlow<Profile> = _profile.asStateFlow()
    val current: Profile get() = _profile.value

    /** Profili değiştirir; (eski, yeni) çiftini döndürür. */
    @Synchronized
    fun update(transform: (Profile) -> Profile): Pair<Profile, Profile> {
        val old = _profile.value
        val new = transform(old)
        if (new != old) {
            _profile.value = new
            prefs.edit { putString(KEY_PROFILE, new.toJson()) }
        }
        return old to new
    }

    companion object {
        private const val KEY_PROFILE = "profile_json"

        @Volatile
        private var instance: ProfileRepository? = null

        fun get(context: Context): ProfileRepository =
            instance ?: synchronized(this) {
                instance ?: ProfileRepository(context.applicationContext).also { instance = it }
            }
    }
}
