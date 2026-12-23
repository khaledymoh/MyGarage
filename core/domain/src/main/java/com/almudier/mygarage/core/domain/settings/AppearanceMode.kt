package com.almudier.mygarage.core.domain.settings

/** The theme the user chose. */
enum class AppearanceMode(
    /** What is written to storage. Never change it: it must keep reading what older versions saved. */
    val storedValue: String,
) {
    System("system"),
    Light("light"),
    Dark("dark");

    companion object {
        /** Anything missing or unknown, such as a value from a newer version, means [System]. */
        fun fromStored(value: String?): AppearanceMode = entries.firstOrNull { it.storedValue == value } ?: System
    }
}
