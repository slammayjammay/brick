package io.scottmckenzie.brick.applanguage

import android.app.LocaleManager
import android.content.Context
import android.os.Build

// Android's per-app language setting, which exists from Android 13. Reads as
// empty on earlier versions.
class AppLanguageSettingAndroid(private val context: Context) : AppLanguageSetting {
    override fun read(): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return ""
        return context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()
    }
}
