package com.almudier.mygarage.authentication.data.auth

import android.content.Context

interface AuthRemoteDataSource {

    suspend fun getGoogleIdToken(activityContext: Context): Result<String>

    suspend fun signInWithGoogleIdToken(idToken: String): Result<UserDto>

    suspend fun signOut()
}
