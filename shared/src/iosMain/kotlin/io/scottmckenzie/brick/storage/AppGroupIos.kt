package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager

private const val GROUP_ID = "group.io.scottmckenzie.brick"
private const val BASE_BUNDLE_ID = "io.scottmckenzie.brick"

// The App Group the app and the keyboard extension share. Both are null when
// the group's folder does not open.
@OptIn(ExperimentalForeignApi::class)
internal object AppGroupIos {
    val UNAVAILABLE = DisplayText.Resource(Strings.storage_app_group_unavailable)

    val id: String? by lazy { resolveId() }

    val containerPath: String? by lazy {
        id?.let { NSFileManager.defaultManager.containerURLForSecurityApplicationGroupIdentifier(it)?.path }
    }

    private fun resolveId(): String? {
        val teamId = NSBundle.mainBundle.bundleIdentifier
            ?.removePrefix("$BASE_BUNDLE_ID.")
            ?.substringBefore('.')
        val withTeam = listOfNotNull(teamId?.let { "$GROUP_ID.$it" })
        return (withTeam + GROUP_ID).firstOrNull {
            NSFileManager.defaultManager.containerURLForSecurityApplicationGroupIdentifier(it) != null
        }
    }
}
