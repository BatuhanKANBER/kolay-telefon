package com.kolaytelefon.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kolaytelefon.data.HomeTile
import com.kolaytelefon.data.Profile
import com.kolaytelefon.data.QuickContact
import com.kolaytelefon.system.HomeHelper
import com.kolaytelefon.ui.common.AppIcon
import com.kolaytelefon.ui.common.ContactEntryDialog
import com.kolaytelefon.ui.common.SetPinDialog
import com.kolaytelefon.ui.home.HomePreviewActivity

private enum class ContactTarget { QUICK, EMERGENCY }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeSection(p: Profile, update: ProfileUpdate) {
    val ctx = LocalContext.current
    var showAppPicker by rememberSaveable { mutableStateOf(false) }
    var manualTarget by rememberSaveable { mutableStateOf<ContactTarget?>(null) }
    var showPinDialog by rememberSaveable { mutableStateOf(false) }

    val pickQuick = rememberLauncherForActivityResult(PickPhoneContact()) { uri ->
        val c = uri?.let { readPickedContact(ctx, it) } ?: return@rememberLauncherForActivityResult
        update { it.copy(contacts = it.contacts + c) }
    }
    val pickEmergency = rememberLauncherForActivityResult(PickPhoneContact()) { uri ->
        val c = uri?.let { readPickedContact(ctx, it) } ?: return@rememberLauncherForActivityResult
        update { it.copy(emergencyContact = c) }
    }
    fun launchPicker(launch: () -> Unit) = try {
        launch()
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(ctx, "Rehber uygulaması bulunamadı, kişiyi elle ekleyin.", Toast.LENGTH_LONG).show()
    }

    SectionCard("Basit ana ekran") {
        SettingToggle(
            icon = Icons.Filled.Home,
            title = "Basit ana ekranı kullan",
            subtitle = "Büyük düğmeli, sade bir ana ekran. Kapatınca telefonun eski ana ekranı geri gelir.",
            checked = p.simpleHomeOn,
            onCheckedChange = { on -> update { it.copy(simpleHomeOn = on) } },
        ) {
            ButtonWithIcon(Icons.Filled.Visibility, "Ana ekranı önizle") {
                ctx.startActivity(Intent(ctx, HomePreviewActivity::class.java))
            }

            SubTitle("Düğmeler")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeTile.entries.forEach { tile ->
                    val on = tile in p.homeTiles
                    FilterChip(
                        selected = on,
                        onClick = { update { it.copy(homeTiles = if (on) it.homeTiles - tile else it.homeTiles + tile) } },
                        label = { Text(tile.label) },
                        leadingIcon = if (on) {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        } else {
                            null
                        },
                    )
                }
            }

            SubTitle("Uygulamalar")
            if (p.apps.isEmpty()) {
                Hint("Henüz uygulama eklenmedi (ör. WhatsApp).")
            }
            p.apps.forEach { pkg ->
                val label = remember(pkg) { HomeHelper.appLabel(ctx, pkg) }
                ItemRow(
                    leading = { AppIcon(pkg, 36.dp) },
                    title = label ?: pkg,
                    subtitle = if (label == null) "Yüklü değil" else null,
                    onRemove = { update { it.copy(apps = it.apps - pkg) } },
                )
            }
            ButtonWithIcon(Icons.Filled.Apps, "Uygulama ekle / çıkar") { showAppPicker = true }

            SubTitle("Hızlı arama kişileri")
            if (p.contacts.isEmpty()) {
                Hint("Ana ekranda büyük düğme olarak görünür; tek dokunuşla arar.")
            }
            p.contacts.forEachIndexed { index, c ->
                ItemRow(
                    leading = { Initial(c.name) },
                    title = c.name,
                    subtitle = c.number,
                    onRemove = { update { it.copy(contacts = it.contacts.filterIndexed { i, _ -> i != index }) } },
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ButtonWithIcon(Icons.Filled.Contacts, "Rehberden seç") { launchPicker { pickQuick.launch(Unit) } }
                ButtonWithIcon(Icons.Filled.Add, "Elle ekle") { manualTarget = ContactTarget.QUICK }
            }

            SubTitle("Acil durum kişisi")
            val emergency = p.emergencyContact
            if (emergency == null) {
                Hint("Seçilmedi: ACİL YARDIM düğmesi 112'yi arar.")
            } else {
                ItemRow(
                    leading = { Initial(emergency.name, Color(0xFFC62828)) },
                    title = emergency.name,
                    subtitle = emergency.number,
                    onRemove = { update { it.copy(emergencyContact = null) } },
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ButtonWithIcon(Icons.Filled.Contacts, "Rehberden seç") { launchPicker { pickEmergency.launch(Unit) } }
                ButtonWithIcon(Icons.Filled.Edit, "Elle gir") { manualTarget = ContactTarget.EMERGENCY }
            }

            SubTitle("Ayarlar şifresi")
            Hint(
                if (p.settingsPin.isEmpty()) {
                    "Şifre yok: ana ekrandaki \"Ayarlar\" yazısına basılı tutan herkes bu ekranı açabilir."
                } else {
                    "Şifre belirlendi. Ana ekrandan ayarlara girerken sorulur."
                },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ButtonWithIcon(Icons.Filled.Lock, if (p.settingsPin.isEmpty()) "Şifre belirle" else "Şifreyi değiştir") {
                    showPinDialog = true
                }
                if (p.settingsPin.isNotEmpty()) {
                    TextButton(onClick = { update { it.copy(settingsPin = "") } }) { Text("Şifreyi kaldır") }
                }
            }
        }
    }

    if (showAppPicker) {
        AppPickerDialog(
            selected = p.apps,
            onToggle = { pkg -> update { it.copy(apps = if (pkg in it.apps) it.apps - pkg else it.apps + pkg) } },
            onDismiss = { showAppPicker = false },
        )
    }
    manualTarget?.let { target ->
        ContactEntryDialog(
            title = if (target == ContactTarget.QUICK) "Kişi ekle" else "Acil durum kişisi",
            onSave = { c: QuickContact ->
                manualTarget = null
                when (target) {
                    ContactTarget.QUICK -> update { it.copy(contacts = it.contacts + c) }
                    ContactTarget.EMERGENCY -> update { it.copy(emergencyContact = c) }
                }
            },
            onDismiss = { manualTarget = null },
        )
    }
    if (showPinDialog) {
        SetPinDialog(
            onSave = { pin -> showPinDialog = false; update { it.copy(settingsPin = pin) } },
            onDismiss = { showPinDialog = false },
        )
    }
}

@Composable
private fun ItemRow(
    leading: @Composable () -> Unit,
    title: String,
    subtitle: String?,
    onRemove: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        leading()
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = onRemove) { Icon(Icons.Filled.Delete, contentDescription = "Kaldır") }
    }
}

@Composable
private fun Initial(name: String, color: Color = MaterialTheme.colorScheme.primary) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Text(initialOf(name), color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ButtonWithIcon(icon: ImageVector, text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

fun initialOf(name: String): String =
    name.trim().firstOrNull()?.uppercase(java.util.Locale.forLanguageTag("tr-TR")) ?: "?"
