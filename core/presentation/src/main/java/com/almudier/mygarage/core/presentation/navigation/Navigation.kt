package com.almudier.mygarage.core.presentation.navigation

import androidx.navigation3.runtime.NavKey
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.reflect.KClass

sealed interface NavigationCommand {
    data class Navigate(val key: NavKey, val popUpToInclusive: NavKey? = null) : NavigationCommand
    data class Back(val from: KClass<out NavKey>) : NavigationCommand
    data class ReplaceAll(val key: NavKey) : NavigationCommand
}

interface Navigator {
    val commands: Flow<NavigationCommand>
    fun navigate(key: NavKey, popUpToInclusive: NavKey? = null)

    /**
     * Closes the calling screen, whose route class is [from]. Nothing happens if it is no longer on top, so a
     * second quick tap, or a save that ends after the user left, doesn't close the screen below as well.
     */
    fun back(from: KClass<out NavKey>)
    fun replaceAll(key: NavKey)
}

@Singleton
class AppNavigator @Inject constructor() : Navigator {
    private val channel = Channel<NavigationCommand>(Channel.BUFFERED)
    override val commands = channel.receiveAsFlow()
    override fun navigate(key: NavKey, popUpToInclusive: NavKey?) {
        channel.trySend(NavigationCommand.Navigate(key, popUpToInclusive))
    }
    override fun back(from: KClass<out NavKey>) { channel.trySend(NavigationCommand.Back(from)) }
    override fun replaceAll(key: NavKey) { channel.trySend(NavigationCommand.ReplaceAll(key)) }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class NavigatorModule {
    @Binds @Singleton abstract fun bindNavigator(impl: AppNavigator): Navigator
}
