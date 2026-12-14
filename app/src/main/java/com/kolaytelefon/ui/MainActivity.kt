package com.kolaytelefon.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kolaytelefon.ui.settings.SettingsScreen
import com.kolaytelefon.ui.theme.KolayTheme

/** Ayarlar ekranı: Kolay modu açıp kapatma ve kişiselleştirme. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            KolayTheme(maxFontScale = 1.2f) {
                val vm: MainViewModel = viewModel()
                SettingsScreen(vm)
            }
        }
    }
}
