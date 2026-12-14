package com.kolaytelefon.ui.settings

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RingVolume
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kolaytelefon.data.Profile
import com.kolaytelefon.system.Features
import com.kolaytelefon.system.startFirst
import com.kolaytelefon.ui.MainViewModel
import com.kolaytelefon.ui.PermissionState
import com.kolaytelefon.ui.UiDialog
import com.kolaytelefon.ui.theme.SuccessContainer
import com.kolaytelefon.ui.theme.SuccessGreen
import kotlin.math.abs
import kotlin.math.roundToInt

typealias ProfileUpdate = ((Profile) -> Profile) -> Unit

private val FONT_SCALES = listOf(1.0f, 1.15f, 1.3f, 1.5f, 1.8f, 2.0f)
private val FONT_LABELS = listOf("Normal", "Biraz büyük", "Büyük", "Çok büyük", "Kocaman", "En büyük")

private val TIMEOUTS = listOf(
    60_000 to "1 dk",
    2 * 60_000 to "2 dk",
    5 * 60_000 to "5 dk",
    10 * 60_000 to "10 dk",
    30 * 60_000 to "30 dk",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    val profile by vm.profile.collectAsStateWithLifecycle()
    val active by vm.active.collectAsStateWithLifecycle()
    val pending by vm.pendingRestore.collectAsStateWithLifecycle()
    val perms by vm.perms.collectAsStateWithLifecycle()

    // İzin ekranlarından dönünce durumu yenile.
    LifecycleResumeEffect(Unit) {
        vm.refreshPermissions()
        onPauseOrDispose { }
    }

    val homeRoleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        vm.refreshPermissions()
    }
    val callPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.refreshPermissions()
    }
    LaunchedEffect(vm) {
        vm.homeRequests.collect { requestDefaultHome(ctx, homeRoleLauncher) }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Kolay Telefon", fontWeight = FontWeight.Bold) }) },
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = inner.calculateTopPadding() + 8.dp,
                bottom = inner.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                ActivationCard(
                    active = active,
                    onActivate = vm::onActivateClicked,
                    onDeactivate = vm::onDeactivateClicked,
                )
            }
            if (!active && pending.isNotEmpty()) {
                item { PendingRestoreCard(pending, onRetry = vm::retryRestore) }
            }
            if (active && profile.simpleHomeOn && !perms.isDefaultHome) {
                item {
                    DefaultHomeCard(
                        onRequest = { requestDefaultHome(ctx, homeRoleLauncher) },
                        onOpenSettings = { openHomeSettings(ctx) },
                    )
                }
            }
            item {
                PermissionsCard(
                    perms = perms,
                    profile = profile,
                    onWriteSettings = { openWriteSettings(ctx) },
                    onCallPhone = { callPermissionLauncher.launch(android.Manifest.permission.CALL_PHONE) },
                    onDnd = { ctx.startFirst(listOf(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))) },
                )
            }
            item { DisplaySection(profile, vm::update) }
            item { SoundSection(profile, vm::update) }
            item { HomeSection(profile, vm::update) }
            item { InfoCard() }
        }
    }

    when (val d = vm.dialog) {
        null -> Unit
        UiDialog.NeedWriteSettings -> AlertDialog(
            onDismissRequest = vm::dismissDialog,
            icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
            title = { Text("İzin gerekli") },
            text = {
                Text(
                    "Yazı boyutu, parlaklık gibi ayarları değiştirebilmek için " +
                        "\"Sistem ayarlarını değiştirme\" iznini açmanız gerekiyor.\n\n" +
                        "Açılan ekranda Kolay Telefon için izni açın, sonra geri dönüp tekrar AKTİFLEŞTİR'e basın.",
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.dismissDialog(); openWriteSettings(ctx) }) { Text("İzin ekranını aç") }
            },
            dismissButton = { TextButton(onClick = vm::dismissDialog) { Text("Vazgeç") } },
        )
        UiDialog.ConfirmDeactivate -> AlertDialog(
            onDismissRequest = vm::dismissDialog,
            icon = { Icon(Icons.Filled.PowerSettingsNew, contentDescription = null) },
            title = { Text("Kolay mod kapatılsın mı?") },
            text = { Text("Telefon, Kolay mod açılmadan önceki ayarlarına geri dönecek.") },
            confirmButton = { TextButton(onClick = vm::confirmDeactivate) { Text("Evet, kapat") } },
            dismissButton = { TextButton(onClick = vm::dismissDialog) { Text("Vazgeç") } },
        )
        is UiDialog.Failures -> AlertDialog(
            onDismissRequest = vm::dismissDialog,
            icon = { Icon(Icons.Filled.Warning, contentDescription = null) },
            title = { Text(d.title) },
            text = { Text(d.items.joinToString("\n") { "• $it" }) },
            confirmButton = { TextButton(onClick = vm::dismissDialog) { Text("Tamam") } },
        )
        is UiDialog.ChooseOldHome -> AlertDialog(
            onDismissRequest = vm::dismissDialog,
            icon = { Icon(Icons.Filled.Home, contentDescription = null) },
            title = { Text("Eski ana ekranı seçin") },
            text = {
                Text(
                    "Telefon önceden \"${d.appLabel}\" ana ekranını kullanıyordu. " +
                        "Açılacak ekrandan onu tekrar varsayılan ana ekran yapabilirsiniz.",
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.dismissDialog(); openHomeSettings(ctx) }) { Text("Ana ekran ayarlarını aç") }
            },
            dismissButton = { TextButton(onClick = vm::dismissDialog) { Text("Daha sonra") } },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Üst kartlar
// ---------------------------------------------------------------------------------------------

@Composable
private fun ActivationCard(active: Boolean, onActivate: () -> Unit, onDeactivate: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (active) SuccessContainer else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (active) Icons.Filled.CheckCircle else Icons.Filled.PowerSettingsNew,
                    contentDescription = null,
                    tint = if (active) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(44.dp),
                )
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        if (active) "Kolay mod AÇIK" else "Kolay mod KAPALI",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        if (active) {
                            "Seçtiğiniz ayarlar telefona uygulandı. Aşağıda yaptığınız değişiklikler anında uygulanır."
                        } else {
                            "Telefon şu an kendi ayarlarıyla çalışıyor. Aşağıdan ayarları seçip aktifleştirin."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            if (active) {
                OutlinedButton(
                    onClick = onDeactivate,
                    modifier = Modifier.fillMaxWidth().height(60.dp),
                ) {
                    Text("KAPAT – Eski ayarlara dön", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                Button(
                    onClick = onActivate,
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                ) {
                    Text("AKTİFLEŞTİR", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Aktifleştirdiğinizde telefonun mevcut ayarları kaydedilir; kapattığınızda aynen geri yüklenir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PendingRestoreCard(titles: List<String>, onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Bazı ayarlar henüz eski haline dönmedi", style = MaterialTheme.typography.titleMedium)
            Text(titles.joinToString(", "))
            Text("Gerekli izni verip tekrar deneyin.", style = MaterialTheme.typography.bodySmall)
            FilledTonalButton(onClick = onRetry) { Text("Tekrar dene") }
        }
    }
}

@Composable
private fun DefaultHomeCard(onRequest: () -> Unit, onOpenSettings: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Basit ana ekran henüz varsayılan değil", style = MaterialTheme.typography.titleMedium)
            Text("Ana ekran tuşuna basınca Kolay Telefon açılsın diye onu varsayılan ana ekran yapın.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRequest) { Text("Varsayılan yap") }
                TextButton(onClick = onOpenSettings) { Text("Ayarlardan seç") }
            }
        }
    }
}

@Composable
private fun PermissionsCard(
    perms: PermissionState,
    profile: Profile,
    onWriteSettings: () -> Unit,
    onCallPhone: () -> Unit,
    onDnd: () -> Unit,
) {
    val needsWrite = Features.all.any { it.isOn(profile) && it.needsWriteSettings }
    val needsCall = profile.simpleHomeOn
    SectionCard("İzinler") {
        if (needsWrite) {
            PermissionRow(
                icon = Icons.Filled.Settings,
                title = "Sistem ayarlarını değiştirme",
                subtitle = "Yazı boyutu, parlaklık, ekran süresi ve döndürme için gerekli.",
                granted = perms.writeSettings,
                onGrant = onWriteSettings,
            )
        }
        if (needsCall) {
            PermissionRow(
                icon = Icons.Filled.Call,
                title = "Doğrudan arama",
                subtitle = "Ana ekrandaki kişilere tek dokunuşla arama için. Verilmezse numara tuşlanmış olarak açılır.",
                granted = perms.callPhone,
                onGrant = onCallPhone,
            )
        }
        PermissionRow(
            icon = Icons.Filled.DoNotDisturbOn,
            title = "Rahatsız Etmeyin erişimi (isteğe bağlı)",
            subtitle = "Telefon sessizdeyken de zil sesini açıp geri alabilmek için.",
            granted = perms.dndAccess,
            onGrant = onDnd,
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onGrant: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        if (granted) {
            Icon(Icons.Filled.CheckCircle, contentDescription = "Verildi", tint = SuccessGreen, modifier = Modifier.size(32.dp))
        } else {
            FilledTonalButton(onClick = onGrant) { Text("İzin ver") }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Ekran ve ses
// ---------------------------------------------------------------------------------------------

@Composable
private fun DisplaySection(p: Profile, update: ProfileUpdate) {
    SectionCard("Ekran") {
        SettingToggle(
            icon = Icons.Filled.TextFields,
            title = "Yazı boyutu",
            subtitle = "Tüm uygulamalarda yazıları büyütür.",
            checked = p.fontScaleOn,
            onCheckedChange = { on -> update { it.copy(fontScaleOn = on) } },
        ) {
            val nearest = FONT_SCALES.minBy { abs(it - p.fontScale) }
            ChoiceChips(
                options = FONT_SCALES.mapIndexed { i, s -> s to "${FONT_LABELS[i]} %${(s * 100).roundToInt()}" },
                selected = nearest,
                onSelect = { s -> update { it.copy(fontScale = s) } },
            )
            // Önizleme, uygulamanın kendi yazı sınırından bağımsız gerçek boyutta gösterilir.
            val previewSize = with(LocalDensity.current) { (16.dp * p.fontScale).toSp() }
            Text("Örnek yazı: Merhaba!", fontSize = previewSize)
        }
        SectionDivider()
        SettingToggle(
            icon = Icons.Filled.Brightness6,
            title = "Ekran parlaklığı",
            subtitle = "Ekranı sabit bir parlaklıkta tutar (otomatik parlaklık kapanır).",
            checked = p.brightnessOn,
            onCheckedChange = { on -> update { it.copy(brightnessOn = on) } },
        ) {
            PercentSlider(p.brightnessPercent, { v -> update { it.copy(brightnessPercent = v) } })
        }
        SectionDivider()
        SettingToggle(
            icon = Icons.Filled.Timer,
            title = "Ekran kapanma süresi",
            subtitle = "Ekran okurken hemen kararmasın.",
            checked = p.screenTimeoutOn,
            onCheckedChange = { on -> update { it.copy(screenTimeoutOn = on) } },
        ) {
            ChoiceChips(TIMEOUTS, p.screenTimeoutMs) { ms -> update { it.copy(screenTimeoutMs = ms) } }
        }
        SectionDivider()
        SettingToggle(
            icon = Icons.Filled.ScreenLockPortrait,
            title = "Ekranı dik tut",
            subtitle = "Telefon yan çevrildiğinde ekran dönmez.",
            checked = p.portraitLockOn,
            onCheckedChange = { on -> update { it.copy(portraitLockOn = on) } },
        )
        SectionDivider()
        SettingToggle(
            icon = Icons.Filled.Vibration,
            title = "Dokunuşta titreşim",
            subtitle = "Bir şeye dokunulduğunu hissettirir.",
            checked = p.hapticOn,
            onCheckedChange = { on -> update { it.copy(hapticOn = on) } },
        )
    }
}

@Composable
private fun SoundSection(p: Profile, update: ProfileUpdate) {
    SectionCard("Ses") {
        SettingToggle(
            icon = Icons.Filled.RingVolume,
            title = "Zil sesi",
            subtitle = "Gelen aramalar duyulsun. Sessiz / titreşim modu kapanır.",
            checked = p.ringVolumeOn,
            onCheckedChange = { on -> update { it.copy(ringVolumeOn = on) } },
        ) {
            PercentSlider(p.ringVolumePercent, { v -> update { it.copy(ringVolumePercent = v) } })
        }
        SectionDivider()
        SettingToggle(
            icon = Icons.Filled.PhoneInTalk,
            title = "Görüşme sesi",
            subtitle = "Konuşurken karşı taraf daha yüksek duyulur.",
            checked = p.callVolumeOn,
            onCheckedChange = { on -> update { it.copy(callVolumeOn = on) } },
        ) {
            PercentSlider(p.callVolumePercent, { v -> update { it.copy(callVolumePercent = v) } })
        }
        SectionDivider()
        SettingToggle(
            icon = Icons.Filled.MusicNote,
            title = "Medya sesi",
            subtitle = "Video, müzik ve sesli mesajlar.",
            checked = p.mediaVolumeOn,
            onCheckedChange = { on -> update { it.copy(mediaVolumeOn = on) } },
        ) {
            PercentSlider(p.mediaVolumePercent, { v -> update { it.copy(mediaVolumePercent = v) } })
        }
    }
}

@Composable
private fun InfoCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp)) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(
                "Kolay mod açılırken telefonun o anki ayarları kaydedilir. KAPAT'a basınca hepsi eski " +
                    "haline döner.\n\nÖnemli: Uygulamayı silmeden önce Kolay modu kapatın; aksi halde " +
                    "değiştirilen ayarlar telefonda öyle kalır.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Sistem ekranlarını açma
// ---------------------------------------------------------------------------------------------

private fun openWriteSettings(ctx: Context) {
    ctx.startFirst(
        listOf(
            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${ctx.packageName}")),
            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS),
        ),
    )
}

private fun openHomeSettings(ctx: Context) {
    ctx.startFirst(listOf(Intent(Settings.ACTION_HOME_SETTINGS), Intent(Settings.ACTION_SETTINGS)))
}

/** Android 10+ için "varsayılan ana ekran yap" penceresi; eski sürümlerde ayarlar ekranı. */
private fun requestDefaultHome(ctx: Context, launcher: ManagedActivityResultLauncher<Intent, ActivityResult>) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val rm = ctx.getSystemService(RoleManager::class.java)
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
            try {
                launcher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                return
            } catch (_: ActivityNotFoundException) {
            }
        }
    }
    openHomeSettings(ctx)
}
