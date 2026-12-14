package com.kolaytelefon.ui.home

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kolaytelefon.ui.theme.KolayTheme

/** Ayarlar ekranından açılan, basit ana ekranın önizlemesi. */
class HomePreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            KolayTheme(maxFontScale = 1.15f) {
                HomeScreen(preview = true, onOpenSettings = ::finish, onExitPreview = ::finish)
            }
        }
    }
}
