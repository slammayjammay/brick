package io.scottmckenzie.brick.localization

// [this] as text without looking up the string resources: a resource shows
// as its key, followed by its args in parentheses.
fun DisplayText.flat(): String = when (this) {
    is DisplayText.Plain -> text
    is DisplayText.Resource -> flat(key, args)
    is DisplayText.Plural -> flat(key, args)
}

private fun flat(key: String, args: List<Any>): String =
    if (args.isEmpty()) key
    else key + args.joinToString(", ", "(", ")") { if (it is DisplayText) it.flat() else it.toString() }
