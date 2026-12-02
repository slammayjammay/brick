package io.scottmckenzie.brick.userlocale

// The string resource a page is shown under.
object PageKey {
    // E.g. "content_tutorial_intro" for "tutorial/intro.md".
    fun of(path: String): String = "content_" + path.removeSuffix(".md").replace('/', '_').replace('-', '_')
}
