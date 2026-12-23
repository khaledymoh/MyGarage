package com.almudier.mygarage.authentication.domain.auth

import android.content.Context
import javax.inject.Inject

class SignInWithGoogleUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(activityContext: Context): Result<AuthUser> {
        return repository.signInWithGoogle(activityContext)
    }
}
