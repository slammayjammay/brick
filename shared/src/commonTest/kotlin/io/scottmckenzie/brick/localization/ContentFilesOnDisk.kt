package io.scottmckenzie.brick.localization

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString

// The finished markdown of each content file, read straight from the build folder.
object ContentFilesOnDisk {
    private val root = Path("build/generated/content/markdown")

    // Each platform and language with finished files, e.g. "ios/en".
    val folders: List<String> by lazy {
        SystemFileSystem.list(root).flatMap { platform ->
            SystemFileSystem.list(platform).map { "${platform.name}/${it.name}" }
        }.sorted()
    }

    // Null when [folder] has no file of its own for [content].
    fun read(folder: String, content: DisplayText.Resource): String? {
        val path = Path(root, folder, "${content.key}.md")
        return if (SystemFileSystem.exists(path)) SystemFileSystem.source(path).buffered().readString() else null
    }
}
