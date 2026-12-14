package com.kolaytelefon.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kolaytelefon.data.HomeTile
import com.kolaytelefon.data.Profile
import com.kolaytelefon.data.ProfileRepository
import com.kolaytelefon.data.QuickContact
import com.kolaytelefon.system.Actions
import com.kolaytelefon.system.HomeHelper
import com.kolaytelefon.ui.common.AppIcon
import com.kolaytelefon.ui.common.PinEntryDialog
import com.kolaytelefon.ui.settings.initialOf
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private object HomeColors {
    val background = Color(0xFFF6F5F0)
    val text = Color(0xFF111111)
    val subtle = Color(0xFF444444)
    val card = Color.White
    val border = Color(0xFFD0CDC2)
    val sos = Color(0xFFC62828)
    val green = Color(0xFF1B7F3B)
    val preview = Color(0xFFFFE082)
}

private val TR = Locale.forLanguageTag("tr-TR")

private data class TileSpec(
    val key: String,
    val label: String,
    val color: Color,
    val contentColor: Color,
    val icon: ImageVector? = null,
    val appPackage: String? = null,
    val onClick: () -> Unit,
)

/**
 * Yaşlı kullanıcının gördüğü ana ekran: büyük saat, ACİL düğmesi, hızlı arama kişileri ve
 * büyük uygulama düğmeleri.
 */
@Composable
fun HomeScreen(preview: Boolean, onOpenSettings: () -> Unit, onExitPreview: () -> Unit) {
    val ctx = LocalContext.current
    val profile by remember { ProfileRepository.get(ctx).profile }.collectAsStateWithLifecycle()
    var askSos by remember { mutableStateOf(false) }
    var askPin by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(HomeColors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (preview) PreviewBanner(onExitPreview)
            ClockHeader()
            SosButton(onClick = { askSos = true })
            profile.contacts.forEach { c ->
                ContactCallButton(c, onClick = { Actions.call(ctx, c.number) })
            }
            TileGrid(rememberTiles(ctx, profile))
            SettingsEntry(
                onOpen = {
                    when {
                        preview -> onExitPreview()
                        profile.settingsPin.isEmpty() -> onOpenSettings()
                        else -> askPin = true
                    }
                },
            )
        }
    }

    if (askSos) {
        SosDialog(
            contact = profile.emergencyContact,
            onConfirm = {
                askSos = false
                Actions.call(ctx, profile.emergencyContact?.number ?: "112")
            },
            onDismiss = { askSos = false },
        )
    }
    if (askPin) {
        PinEntryDialog(
            expected = profile.settingsPin,
            onSuccess = { askPin = false; onOpenSettings() },
            onDismiss = { askPin = false },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Saat ve pil
// ---------------------------------------------------------------------------------------------

@Composable
private fun ClockHeader() {
    val now = rememberNow()
    val battery = rememberBattery()
    val timeFormat = remember { DateTimeFormatter.ofPattern("HH:mm", TR) }
    val dateFormat = remember { DateTimeFormatter.ofPattern("d MMMM EEEE", TR) }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            now.format(timeFormat),
            fontSize = 76.sp,
            lineHeight = 80.sp,
            fontWeight = FontWeight.Bold,
            color = HomeColors.text,
        )
        Text(now.format(dateFormat), fontSize = 26.sp, color = HomeColors.subtle)
        if (battery != null) {
            val low = battery.percent <= 20 && !battery.charging
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Icon(
                    when {
                        battery.charging -> Icons.Filled.BatteryChargingFull
                        low -> Icons.Filled.BatteryAlert
                        else -> Icons.Filled.BatteryFull
                    },
                    contentDescription = null,
                    tint = if (low) HomeColors.sos else HomeColors.green,
                    modifier = Modifier.size(30.dp),
                )
                Text(
                    buildString {
                        append("Pil %${battery.percent}")
                        if (battery.charging) append(" – şarj oluyor") else if (low) append(" – şarj edin!")
                    },
                    fontSize = 22.sp,
                    fontWeight = if (low) FontWeight.Bold else FontWeight.Normal,
                    color = if (low) HomeColors.sos else HomeColors.subtle,
                )
            }
        }
    }
}

@Composable
private fun rememberNow(): LocalDateTime {
    val ctx = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    DisposableEffect(ctx) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                now = LocalDateTime.now()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(ctx, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { ctx.unregisterReceiver(receiver) }
    }
    // Ekran kapalıyken dakika sinyali gelmez; ekrana dönünce hemen güncelle.
    LifecycleResumeEffect(Unit) {
        now = LocalDateTime.now()
        onPauseOrDispose { }
    }
    return now
}

private data class Battery(val percent: Int, val charging: Boolean)

@Composable
private fun rememberBattery(): Battery? {
    val ctx = LocalContext.current
    var battery by remember { mutableStateOf<Battery?>(null) }
    DisposableEffect(ctx) {
        fun read(intent: Intent?): Battery? {
            intent ?: return null
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level < 0 || scale <= 0) return null
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
            return Battery(level * 100 / scale, plugged)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                battery = read(intent)
            }
        }
        val sticky = ContextCompat.registerReceiver(
            ctx, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        battery = read(sticky)
        onDispose { ctx.unregisterReceiver(receiver) }
    }
    return battery
}

// ---------------------------------------------------------------------------------------------
// Düğmeler
// ---------------------------------------------------------------------------------------------

@Composable
private fun SosButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = HomeColors.sos,
        contentColor = Color.White,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp),
    ) {
        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(44.dp))
            Spacer(Modifier.width(14.dp))
            Text("ACİL YARDIM", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ContactCallButton(contact: QuickContact, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = HomeColors.card,
        contentColor = HomeColors.text,
        border = BorderStroke(2.dp, HomeColors.border),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 100.dp),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(avatarColor(contact.name)),
                contentAlignment = Alignment.Center,
            ) {
                Text(initialOf(contact.name), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    contact.name,
                    fontSize = 28.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text("Aramak için dokunun", fontSize = 18.sp, color = HomeColors.subtle)
            }
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(HomeColors.green),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Call, contentDescription = "Ara", tint = Color.White, modifier = Modifier.size(36.dp))
            }
        }
    }
}

@Composable
private fun rememberTiles(ctx: Context, profile: Profile): List<TileSpec> =
    remember(profile.homeTiles, profile.apps) {
        val builtIns = HomeTile.entries.filter { it in profile.homeTiles }.map { tile ->
            val (color, icon) = when (tile) {
                HomeTile.PHONE -> Color(0xFF1B7F3B) to Icons.Filled.Call
                HomeTile.MESSAGES -> Color(0xFF1565C0) to Icons.Filled.Sms
                HomeTile.CAMERA -> Color(0xFF6A1B9A) to Icons.Filled.PhotoCamera
                HomeTile.GALLERY -> Color(0xFFBF360C) to Icons.Filled.PhotoLibrary
                HomeTile.CONTACTS -> Color(0xFF00695C) to Icons.Filled.Contacts
            }
            TileSpec(tile.name, tile.label, color, Color.White, icon = icon) { Actions.openTile(ctx, tile) }
        }
        val apps = profile.apps.mapNotNull { pkg ->
            val label = HomeHelper.appLabel(ctx, pkg) ?: return@mapNotNull null // kaldırılmış uygulama
            TileSpec(pkg, label, HomeColors.card, HomeColors.text, appPackage = pkg) { Actions.openApp(ctx, pkg) }
        }
        builtIns + apps
    }

@Composable
private fun TileGrid(tiles: List<TileSpec>) {
    tiles.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            row.forEach { Tile(it, Modifier.weight(1f)) }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Tile(spec: TileSpec, modifier: Modifier) {
    Surface(
        onClick = spec.onClick,
        shape = RoundedCornerShape(24.dp),
        color = spec.color,
        contentColor = spec.contentColor,
        border = if (spec.appPackage != null) BorderStroke(2.dp, HomeColors.border) else null,
        shadowElevation = 2.dp,
        modifier = modifier.height(150.dp),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            when {
                spec.icon != null -> Icon(spec.icon, contentDescription = null, modifier = Modifier.size(64.dp))
                spec.appPackage != null -> AppIcon(spec.appPackage, 64.dp)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                spec.label,
                fontSize = 24.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsEntry(onOpen: () -> Unit) {
    val ctx = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(
                    onClick = {
                        Toast.makeText(ctx, "Ayarları açmak için basılı tutun", Toast.LENGTH_SHORT).show()
                    },
                    onLongClick = onOpen,
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Settings, contentDescription = null, tint = HomeColors.subtle, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(6.dp))
            Text("Ayarlar", fontSize = 16.sp, color = HomeColors.subtle)
        }
    }
}

@Composable
private fun PreviewBanner(onExit: () -> Unit) {
    Surface(color = HomeColors.preview, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "ÖNİZLEME – Kolay mod açılınca ana ekran böyle görünür.",
                fontSize = 16.sp,
                color = HomeColors.text,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onExit) { Text("Kapat") }
        }
    }
}

@Composable
private fun SosDialog(contact: QuickContact?, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val who = contact?.name ?: "112 Acil Çağrı Merkezi"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Acil yardım aransın mı?", fontSize = 26.sp, fontWeight = FontWeight.Bold) },
        text = { Text("$who aranacak.", fontSize = 22.sp) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = HomeColors.sos),
                modifier = Modifier.height(64.dp),
            ) { Text("EVET, ARA", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.height(64.dp)) {
                Text("HAYIR", fontSize = 22.sp)
            }
        },
    )
}

private val AVATAR_COLORS = listOf(
    Color(0xFF1565C0), Color(0xFF6A1B9A), Color(0xFF00695C), Color(0xFFAD1457),
    Color(0xFFEF6C00), Color(0xFF4E342E), Color(0xFF283593),
)

private fun avatarColor(name: String) = AVATAR_COLORS[(name.hashCode() and 0x7fffffff) % AVATAR_COLORS.size]
