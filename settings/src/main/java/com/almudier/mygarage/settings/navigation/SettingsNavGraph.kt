package com.almudier.mygarage.settings.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.almudier.mygarage.settings.api.SettingsRoute
import com.almudier.mygarage.settings.presentation.settings.SettingsScreen

fun EntryProviderScope<NavKey>.settingsNavGraph() {
    entry<SettingsRoute> { SettingsScreen() }
}
