package com.almudier.mygarage.authentication.domain.auth

import android.content.Context
import kotlinx.coroutines.flow.Flow

interface AuthRepository {

    val signedInUser: Flow<AuthUser?>

    suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser>

    suspend fun signOut()
}
