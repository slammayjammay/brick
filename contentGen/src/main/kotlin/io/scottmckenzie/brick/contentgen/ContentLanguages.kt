package io.scottmckenzie.brick.contentgen

internal object ContentLanguages {
    const val DEFAULT = "en"

    // A language tag made of a language and an optional region, e.g. "es" or "pt-BR".
    private val TAG = Regex("([a-z]{2,3})(?:-([A-Z]{2}))?")


    // The Compose resources values folder that holds [tag]'s strings, e.g.
    // "values-pt-rBR" for "pt-BR".
    fun valuesFolder(tag: String): String {
        val match = requireNotNull(TAG.matchEntire(tag)) {
            "content folder must be a language tag like es or pt-BR: $tag"
        }
        if (tag == DEFAULT) return "values"
        val (language, region) = match.destructured
        return if (region.isEmpty()) "values-$language" else "values-$language-r$region"
    }
}
