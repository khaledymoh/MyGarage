package com.almudier.mygarage.authentication.data.auth

import com.almudier.mygarage.authentication.domain.auth.AuthUser
import com.almudier.mygarage.core.data.datastore.UserPreferences
import com.google.firebase.auth.FirebaseUser

fun FirebaseUser.toDto(): UserDto = UserDto(
    uid = uid,
    email = email,
    displayName = displayName,
    photoUrl = photoUrl?.toString(),
)

fun UserDto.toDomain(): AuthUser = AuthUser(
    uid = uid,
    email = email,
    displayName = displayName,
    photoUrl = photoUrl,
)

fun UserPreferences.toDomainOrNull(): AuthUser? {
    val userId = uid
    return if (isSignedIn && userId != null) {
        AuthUser(uid = userId, email = email, displayName = displayName, photoUrl = photoUrl)
    } else {
        null
    }
}
