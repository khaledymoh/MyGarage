package com.almudier.mygarage.welcome.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.almudier.mygarage.welcome.api.WelcomeRoute
import com.almudier.mygarage.welcome.presentation.welcome.WelcomeScreen

fun EntryProviderScope<NavKey>.welcomeNavGraph() {
    entry<WelcomeRoute> { WelcomeScreen() }
}
