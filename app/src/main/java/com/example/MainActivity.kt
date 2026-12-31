package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.navigation.StudyLogScaffold
import com.example.ui.theme.StudyLogTheme
import com.example.ui.viewmodel.StudyLogViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        val app = application as StudyLogApp
        val factory = StudyLogViewModelFactory(
            repository = app.repository,
            backupManager = app.backupManager,
            settingsStore = app.settingsStore,
        )

        setContent {
            StudyLogTheme {
                StudyLogScaffold(factory = factory)
            }
        }
    }
}
