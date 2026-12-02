package io.scottmckenzie.brick.applanguage

// The platform's own setting for which language this app shows.
interface AppLanguageSetting {
    // The setting as text, which changes whenever the user changes the setting.
    fun read(): String
}
