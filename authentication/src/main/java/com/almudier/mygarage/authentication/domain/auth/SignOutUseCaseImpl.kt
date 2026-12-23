package com.almudier.mygarage.authentication.domain.auth

import com.almudier.mygarage.authentication.api.SignOutUseCase
import javax.inject.Inject

class SignOutUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : SignOutUseCase {
    override suspend fun invoke() {
        repository.signOut()
    }
}
