package io.scottmckenzie.brick.directive

// A directive that couldn't expand, left as written in [page]'s text.
sealed interface DirectiveProblemType {
    val page: String
    val directive: String

    data class UnknownDirective(override val page: String, override val directive: String) : DirectiveProblemType

    data class MissingPath(override val page: String, override val directive: String) : DirectiveProblemType

    data class UnknownPage(override val page: String, override val directive: String, val path: String) : DirectiveProblemType

    // [path] is already expanding, so expanding it again would never end.
    data class Loop(override val page: String, override val directive: String, val path: String) : DirectiveProblemType
}
