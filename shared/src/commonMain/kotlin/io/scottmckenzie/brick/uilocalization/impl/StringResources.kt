package io.scottmckenzie.brick.uilocalization.impl

import io.scottmckenzie.brick.appresources.Res
import io.scottmckenzie.brick.appresources.allPluralStringResources
import io.scottmckenzie.brick.appresources.allStringResources
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource

internal object StringResources {
    // Null, with an error logged, when no string resource has [key].
    fun find(key: String): StringResource? =
        Res.allStringResources[key] ?: null.also { println("Error: no string resource for key \"$key\"") }

    // Null, with an error logged, when no plural string resource has [key].
    fun findPlural(key: String): PluralStringResource? =
        Res.allPluralStringResources[key] ?: null.also { println("Error: no plural string resource for key \"$key\"") }
}
