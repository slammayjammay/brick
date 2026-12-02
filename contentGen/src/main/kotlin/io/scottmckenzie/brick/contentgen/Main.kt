package io.scottmckenzie.brick.contentgen

import io.scottmckenzie.brick.directive.DirectiveExpander
import io.scottmckenzie.brick.userlocale.LocaleStringType
import io.scottmckenzie.brick.userlocale.PageKey
import java.io.File

fun main(args: Array<String>) {
    require(args.size >= 5) { "usage: <contentDir> <kotlinOutputDir> <resourcesOutputDir> <markdownOutputDir> <platform>..." }
    val root = File(args[0])
    val kotlinOut = File(args[1])
    val resourcesOut = File(args[2])
    val markdownOut = File(args[3])
    val platforms = args.drop(4)
    val folders = root.listFiles { file -> file.isDirectory }.orEmpty()

    kotlinOut.deleteRecursively()
    resourcesOut.deleteRecursively()
    markdownOut.deleteRecursively()
    for (platform in platforms) {
        val joined = folders.associate { it.name to LanguageFolder.join(it, platform) }
        val languages = joined.mapValues { (language, text) -> LanguageFolder.read(text, "$language joined for $platform") }
        val default = languages.getValue(ContentLanguages.DEFAULT)

        // Overrides only replace pages, so every platform has the same keys.
        if (platform == platforms.first()) {
            writeFile(kotlinOut.resolve("io/scottmckenzie/brick/localization/GeneratedContent.kt"), ContentWriter.write(default.pages.keys))
            writeFile(kotlinOut.resolve("io/scottmckenzie/brick/localization/GeneratedStrings.kt"), StringKeysWriter.write(default.strings.keys))
        }

        val platformResources = resourcesOut.resolve(platform)
        // The default language's text for users to translate.
        writeFile(platformResources.resolve("files/${ContentLanguages.DEFAULT}.locale.md"), joined.getValue(ContentLanguages.DEFAULT))
        for ((language, file) in languages) {
            val expansion = DirectiveExpander.expand(file, default)
            require(expansion.problems.isEmpty()) { "directives in $language for $platform failed to expand: ${expansion.problems}" }
            val pages = expansion.pages.mapKeys { PageKey.of(it.key) }
            val values = platformResources.resolve(ContentLanguages.valuesFolder(language))
            values.mkdirs()
            values.resolve("content.xml").writeText(StringsWriter.write(pages.mapValues { LocaleStringType.Text(it.value) }))
            if (file.strings.isNotEmpty()) values.resolve("strings.xml").writeText(StringsWriter.write(file.strings))
            // The finished text of each page, for tests that check it.
            for ((key, text) in pages) {
                writeFile(markdownOut.resolve("$platform/$language/$key.md"), text)
            }
        }
    }
}

private fun writeFile(file: File, text: String) {
    file.parentFile.mkdirs()
    file.writeText(text)
}
