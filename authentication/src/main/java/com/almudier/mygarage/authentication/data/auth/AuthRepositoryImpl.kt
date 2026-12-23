package com.almudier.mygarage.authentication.data.auth

import android.content.Context
import com.almudier.mygarage.authentication.domain.auth.AuthRepository
import com.almudier.mygarage.authentication.domain.auth.AuthUser
import com.almudier.mygarage.core.data.datastore.UserPreferencesDataSource
import com.almudier.mygarage.core.data.network.FirebaseNetworkCaller
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val remoteDataSource: AuthRemoteDataSource,
    private val userPreferencesDataSource: UserPreferencesDataSource,
    private val networkCaller: FirebaseNetworkCaller,
): AuthRepository {

    override val signedInUser: Flow<AuthUser?> =
        userPreferencesDataSource.userPreferences.map { it.toDomainOrNull() }

    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> {
        networkCaller.ensureOnline().onFailure { return Result.failure(it) }
        return remoteDataSource.getGoogleIdToken(activityContext)
            .mapCatching { idToken -> remoteDataSource.signInWithGoogleIdToken(idToken).getOrThrow() }
            .onSuccess { dto ->
                userPreferencesDataSource.setSignedInUser(
                    uid = dto.uid,
                    email = dto.email,
                    displayName = dto.displayName,
                    photoUrl = dto.photoUrl,
                )
            }
            .map { it.toDomain() }
    }

    override suspend fun signOut() {
        remoteDataSource.signOut()
        userPreferencesDataSource.clear()
    }
}
