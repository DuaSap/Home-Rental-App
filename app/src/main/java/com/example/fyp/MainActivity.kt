package com.example.fyp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.fyp.app.Settings
import com.example.fyp.app.SampleData
import com.example.fyp.app.Routes
import com.example.fyp.app.SunlitApp
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunlitTheme
import androidx.compose.ui.graphics.toArgb
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(SunColors.bgCanvas.toArgb(), SunColors.bgCanvas.toArgb()),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        enableOfflineCache()
        val settings = Settings.get(this)
        // Debug builds only: adb shell am start -n com.example.fyp/.MainActivity --es sample owner|tenant --es route <route>
        // opens the app on made-up data (app/SampleData.kt) without Firebase.
        val sample = intent.getStringExtra("sample")?.takeIf { BuildConfig.DEBUG }?.let { SampleData(asOwner = it == "owner") }
        val route = intent.getStringExtra("route")?.takeIf { sample != null }
        setContent {
            val scale by settings.textScale.collectAsState()
            SunlitTheme(textScale = scale) {
                if (sample != null) SunlitApp(settings, sample, route ?: if (sample.asOwner) Routes.O_MAIN else Routes.T_MAIN)
                else SunlitApp(settings)
            }
        }
    }

    private fun enableOfflineCache() {
        runCatching {
            FirebaseFirestore.getInstance().firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
        }
    }
}
