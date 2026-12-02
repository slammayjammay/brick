package io.scottmckenzie.brick.savedtranslation

import android.content.Context
import io.scottmckenzie.brick.applanguage.AppLanguageSettingAndroid
import io.scottmckenzie.brick.storage.FileStorageAndroid
import io.scottmckenzie.brick.storage.KeyValueStorageAndroid
import io.scottmckenzie.brick.uilocalization.EnglishLocaleFile

object SavedTranslationsAndroid {
    private var instance: SavedTranslations? = null

    @Synchronized
    fun get(context: Context): SavedTranslations =
        instance ?: create(context.applicationContext).also { instance = it }

    private fun create(app: Context) = SavedTranslations(
        fileStorage = FileStorageAndroid(app),
        keyValueStorage = KeyValueStorageAndroid(app),
        readEnglish = EnglishLocaleFile::read,
        platformSetting = AppLanguageSettingAndroid(app),
    )
}
