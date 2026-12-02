package io.scottmckenzie.brick.uilocalization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.scottmckenzie.brick.appresources.Res
import io.scottmckenzie.brick.appresources.allPluralStringResources
import io.scottmckenzie.brick.appresources.allStringResources
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.rememberResourceEnvironment


// Shows [content] once string resources can be shown without waiting on a load.
@Composable
fun StringsLoadedUI(content: @Composable () -> Unit) {
    val environment = rememberResourceEnvironment()
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(environment) {
        coroutineScope {
            Res.allStringResources.values.map { async { getString(environment, it) } }.awaitAll()
            Res.allPluralStringResources.values.map { async { getPluralString(environment, it, 0) } }.awaitAll()
        }
        loaded = true
    }
    if (loaded) content()
}
