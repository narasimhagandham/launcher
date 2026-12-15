package com.nlauncher.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.nlauncher.app.ui.screens.SettingsScreen
import com.nlauncher.app.ui.theme.NLauncherTheme

class SettingsActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by vm.settings.collectAsState()
            val apps by vm.apps.collectAsState()

            NLauncherTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
            ) {
                SettingsScreen(
                    settings = settings,
                    apps = apps,
                    getAssets = vm::getIconAssets,
                    onUpdateSettings = vm::updateSettings,
                    onExportBackupJson = vm::exportBackupJson,
                    onImportBackupJson = vm::importBackupJson,
                    onResetLayout = vm::resetLayout,
                    onUnhidePackage = vm::unhidePackage,
                    onBack = { finish() },
                )
            }
        }
    }
}
