package io.scottmckenzie.brick.tutorial.impl.widget

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.scottmckenzie.brick.savedconfig.ConfigLoadResultType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// The config the demo keyboards run on. Loaded with [loadConfig] the first
// time a demo asks for it, then kept.
internal class DemoConfig(private val loadConfig: suspend () -> ConfigLoadResultType) {
    private val mutex = Mutex()

    // Null until a load has finished.
    var result by mutableStateOf<ConfigLoadResultType?>(null)
        private set

    // Waits for a load already running instead of starting another.
    suspend fun load() {
        mutex.withLock {
            if (result == null) result = loadConfig()
        }
    }
}
