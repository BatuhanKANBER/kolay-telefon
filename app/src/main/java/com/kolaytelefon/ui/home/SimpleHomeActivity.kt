package com.kolaytelefon.ui.home

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kolaytelefon.data.ProfileRepository
import com.kolaytelefon.system.ActivationManager
import com.kolaytelefon.system.HomeHelper
import com.kolaytelefon.ui.MainActivity
import com.kolaytelefon.ui.theme.KolayTheme

/**
 * Telefonun ana ekranı (HOME). Yalnızca Kolay mod açıkken ve "Basit ana ekran" seçiliyken
 * etkindir; aksi halde kendini kapatıp sistemi önceki ana ekrana yönlendirir.
 */
class SimpleHomeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Ana ekrandayken geri tuşu hiçbir şey yapmaz.
        onBackPressedDispatcher.addCallback(this) { }
        setContent {
            KolayTheme(maxFontScale = 1.15f) {
                HomeScreen(
                    preview = false,
                    onOpenSettings = ::openSettings,
                    onExitPreview = { },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val shouldBeHome = ActivationManager.get(this).isActive &&
            ProfileRepository.get(this).current.simpleHomeOn
        if (!shouldBeHome) {
            // Tutarsız durum (ör. veri silindi): kendini kapat, eski ana ekrana dön.
            HomeHelper.setSimpleHomeEnabled(this, false)
            finish()
            startActivity(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    private fun openSettings() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
