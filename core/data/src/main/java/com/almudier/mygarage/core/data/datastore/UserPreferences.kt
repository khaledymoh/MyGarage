package com.almudier.mygarage.core.data.datastore

import kotlinx.serialization.Serializable

@Serializable
data class UserPreferences(
    val uid: String? = null,
    val email: String? = null,
    val displayName: String? = null,
    val photoUrl: String? = null,
    val isSignedIn: Boolean = false,
    /** The car picked in the garage; Dash, Log and Insights show this car. */
    val selectedVehicleId: String? = null,
    val currency: String = "JOD",
    /**
     * An `AppearanceMode.storedValue`, null for "same as phone". Kept as text and not as an enum: an
     * unknown enum value fails decoding, and the corruption handler would then wipe the sign-in too.
     */
    val appearance: String? = null,
    /** User overrides of default service-interval lengths, by interval id. */
    val intervalMonths: Map<String, Int> = emptyMap(),
)
