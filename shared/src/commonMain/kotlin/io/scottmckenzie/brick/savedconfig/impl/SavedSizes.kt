package io.scottmckenzie.brick.savedconfig.impl

import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.GeometryRules
import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.GridWeightsRules
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.storage.KeyValueStorage
import io.scottmckenzie.brick.storage.StoreGetResultType
import io.scottmckenzie.brick.storage.StoreWriteResultType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val VERSION_KEY = "savedconfig.sizes_version"

// Null is the layouts with no orientation override applied.
private val ORIENTATIONS: List<OrientationType?> = listOf(null) + OrientationType.entries

@Serializable
private class StoredSize(
    val left: Float,
    val width: Float,
    val height: Float,
    val lift: Float,
    val rowWeights: List<Float>,
    val colWeights: List<Float>,
)

// The sizes saved with the resizer, one key per config, orientation and
// layout. [owner] names the config a size belongs to.
internal class SavedSizes(private val keyValueStorage: KeyValueStorage) {
    // [config] with each layout's saved size in place of its own.
    suspend fun applyTo(owner: String, config: ConfigType): SavedSizesAppliedType {
        var unreadable = false
        suspend fun sized(orientation: OrientationType?, layout: LayoutType): LayoutType {
            val stored = when (val read = keyValueStorage.get(key(owner, orientation, layout.name))) {
                is StoreGetResultType.Found -> decode(read.value).also { if (it == null) unreadable = true }
                StoreGetResultType.Missing -> null
                is StoreGetResultType.Failed -> {
                    unreadable = true
                    null
                }
            }
            return stored?.let { withSize(layout, it) } ?: layout
        }
        val sized = ConfigType(
            layouts = config.layouts.map { sized(null, it) },
            hostFieldRules = config.hostFieldRules,
            layoutsByOrientation = config.layoutsByOrientation.mapValues { (orientation, layouts) ->
                layouts.map { sized(orientation, it) }
            },
        )
        return SavedSizesAppliedType(sized, DisplayText.Resource(Strings.saved_config_sizes_unreadable).takeIf { unreadable })
    }

    suspend fun save(
        owner: String,
        orientation: OrientationType?,
        layoutName: String,
        geometry: GeometryType,
        gridWeights: GridWeightsType,
    ): StoreWriteResultType {
        val stored = StoredSize(
            left = geometry.left,
            width = geometry.width,
            height = geometry.height,
            lift = geometry.lift,
            rowWeights = gridWeights.rowWeights,
            colWeights = gridWeights.colWeights,
        )
        val saved = keyValueStorage.set(key(owner, orientation, layoutName), Json.encodeToString(stored))
        if (saved is StoreWriteResultType.Failed) return saved
        return bumpVersion()
    }

    suspend fun delete(owner: String, orientation: OrientationType?, layoutName: String): StoreWriteResultType {
        val deleted = remove(owner, orientation, layoutName)
        if (deleted is StoreWriteResultType.Failed) return deleted
        return bumpVersion()
    }

    // Changes with every save() and delete(). Null when it can't be read.
    suspend fun version(): String? = when (val read = keyValueStorage.get(VERSION_KEY)) {
        is StoreGetResultType.Found -> read.value
        StoreGetResultType.Missing -> "0"
        is StoreGetResultType.Failed -> null
    }

    private suspend fun bumpVersion(): StoreWriteResultType {
        val current = version()?.toLongOrNull() ?: 0L
        return keyValueStorage.set(VERSION_KEY, (current + 1).toString())
    }

    // Leaves the version alone: deleteAll() and deleteChanged() only run as
    // part of a config change, which changes the config's own version.
    private suspend fun remove(owner: String, orientation: OrientationType?, layoutName: String): StoreWriteResultType =
        keyValueStorage.remove(key(owner, orientation, layoutName))

    // Deletes the sizes saved for every layout in [config].
    suspend fun deleteAll(owner: String, config: ConfigType): StoreWriteResultType {
        for (orientation in ORIENTATIONS) {
            for (layout in config.layouts) {
                val deleted = remove(owner, orientation, layout.name)
                if (deleted is StoreWriteResultType.Failed) return deleted
            }
        }
        return StoreWriteResultType.Success
    }

    // Deletes the sizes saved for the layouts in [old] that [new] sizes
    // differently or does not have.
    suspend fun deleteChanged(owner: String, old: ConfigType, new: ConfigType): StoreWriteResultType {
        for (orientation in ORIENTATIONS) {
            val newLayouts = new.layoutsByNameFor(orientation)
            for (layout in old.layoutsByNameFor(orientation).values) {
                val newLayout = newLayouts[layout.name]
                val unchanged = newLayout != null &&
                    newLayout.geometry == layout.geometry &&
                    newLayout.gridWeights == layout.gridWeights
                if (unchanged) continue
                val deleted = remove(owner, orientation, layout.name)
                if (deleted is StoreWriteResultType.Failed) return deleted
            }
        }
        return StoreWriteResultType.Success
    }

    private fun key(owner: String, orientation: OrientationType?, layoutName: String): String {
        val tag = orientation?.name?.lowercase() ?: "none"
        return "savedconfig.size.$owner.$tag.$layoutName"
    }

    // Null when [text] is not a saved size.
    private fun decode(text: String): StoredSize? = try {
        Json.decodeFromString<StoredSize>(text)
    } catch (_: IllegalArgumentException) {
        null
    }


    private fun withSize(layout: LayoutType, size: StoredSize): LayoutType {
        val gridWeights = GridWeightsType(size.rowWeights, size.colWeights)
        return layout.copy(
            geometry = GeometryRules.clamp(GeometryType(size.left, size.width, size.height, size.lift)),
            gridWeights = gridWeights
                .takeIf { GridWeightsRules.fits(it, layout.cells.size, layout.cells.first().size) }
                ?.let(GridWeightsRules::clamp)
                ?: layout.gridWeights,
        )
    }
}
