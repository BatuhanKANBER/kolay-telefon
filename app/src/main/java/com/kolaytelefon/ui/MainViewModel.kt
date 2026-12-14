package com.kolaytelefon.ui

import android.app.Application
import android.app.NotificationManager
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kolaytelefon.data.Profile
import com.kolaytelefon.data.ProfileRepository
import com.kolaytelefon.system.Actions
import com.kolaytelefon.system.ActivationManager
import com.kolaytelefon.system.Features
import com.kolaytelefon.system.HomeHelper
import com.kolaytelefon.system.Report
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class PermissionState(
    val writeSettings: Boolean = false,
    val callPhone: Boolean = false,
    val dndAccess: Boolean = false,
    val isDefaultHome: Boolean = false,
)

sealed interface UiDialog {
    data object NeedWriteSettings : UiDialog
    data object ConfirmDeactivate : UiDialog
    data class Failures(val title: String, val items: List<String>) : UiDialog
    data class ChooseOldHome(val appLabel: String) : UiDialog
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = ProfileRepository.get(app)
    private val activation = ActivationManager.get(app)

    val profile: StateFlow<Profile> = repo.profile
    val active: StateFlow<Boolean> = activation.active
    val pendingRestore: StateFlow<List<String>> = activation.pendingRestore

    private val _perms = MutableStateFlow(PermissionState())
    val perms: StateFlow<PermissionState> = _perms.asStateFlow()

    var dialog by mutableStateOf<UiDialog?>(null)
        private set

    /** Basit ana ekranın varsayılan yapılması istendiğinde tetiklenir. */
    private val _homeRequests = Channel<Unit>(Channel.CONFLATED)
    val homeRequests = _homeRequests.receiveAsFlow()

    init {
        refreshPermissions()
    }

    fun refreshPermissions() {
        val app = getApplication<Application>()
        _perms.value = PermissionState(
            writeSettings = Settings.System.canWrite(app),
            callPhone = Actions.hasCallPermission(app),
            dndAccess = app.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted,
            isDefaultHome = HomeHelper.isOurHomeDefault(app),
        )
    }

    /** Profil değişikliği. Kolay mod açıksa telefona anında uygulanır. */
    fun update(transform: (Profile) -> Profile) {
        val (old, new) = repo.update(transform)
        if (old != new) handle(activation.onProfileChanged(old, new), "Ayar uygulanamadı")
    }

    fun onActivateClicked() {
        val p = profile.value
        val needsWrite = Features.all.any { it.isOn(p) && it.needsWriteSettings }
        if (needsWrite && !Settings.System.canWrite(getApplication())) {
            dialog = UiDialog.NeedWriteSettings
            return
        }
        handle(activation.activate(p), "Bazı ayarlar uygulanamadı")
    }

    fun onDeactivateClicked() {
        dialog = UiDialog.ConfirmDeactivate
    }

    fun confirmDeactivate() {
        dialog = null
        handle(activation.deactivate(), "Bazı ayarlar eski haline döndürülemedi")
    }

    fun retryRestore() = confirmDeactivate()

    fun dismissDialog() {
        dialog = null
    }

    private fun handle(report: Report, failureTitle: String) {
        refreshPermissions()
        if (report.failures.isNotEmpty()) {
            dialog = UiDialog.Failures(failureTitle, report.failures)
        }
        if (report.homeEnabled && !_perms.value.isDefaultHome) {
            _homeRequests.trySend(Unit)
        }
        report.restoredHome?.let(::checkPreviousHomeIsBack)
    }

    /**
     * Basit ana ekran kapatılınca sistem genelde önceki ana ekrana kendiliğinden döner.
     * Dönmediyse (ör. önceden üçüncü parti bir ana ekran kullanılıyordu) kullanıcıya söyle.
     */
    private fun checkPreviousHomeIsBack(previous: String) {
        if (previous.isEmpty()) return
        viewModelScope.launch {
            delay(700)
            val app = getApplication<Application>()
            val current = HomeHelper.currentDefaultHomePackage(app)
            refreshPermissions()
            // current == null: sistem hiçbir ana ekranı varsayılan yapmadı (Ana tuşunda soracak).
            // Normal bir uygulama varsayılan ana ekranı kendisi seçemez; kullanıcıya yol gösteririz.
            val previousLabel = HomeHelper.appLabel(app, previous) ?: return@launch // kaldırılmış
            if (current != previous && dialog == null) {
                dialog = UiDialog.ChooseOldHome(previousLabel)
            }
        }
    }
}
