package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

// A value read from TOML text, with the path it was found at so a bad value
// is always reported where it is.
internal sealed class TomlValue(val path: String) {
    class Text(path: String, val value: String) : TomlValue(path)
    class Whole(path: String, val value: Long) : TomlValue(path)
    class Decimal(path: String, val value: Double) : TomlValue(path)
    class Bool(path: String, val value: Boolean) : TomlValue(path)
    class Items(path: String, val items: List<TomlValue>) : TomlValue(path)

    class Table(path: String, private val entries: Map<String, TomlValue>) : TomlValue(path) {
        // In file order.
        val keys: Set<String> get() = entries.keys

        operator fun get(key: String): TomlValue? = entries[key]

        fun requireOnly(allowed: Set<String>) {
            for ((key, value) in entries) if (key !in allowed) value.fail(Strings.toml_unknown_key)
        }
    }

    // [problem]'s first arg is this value's path, followed by [args].
    fun fail(problem: String, vararg args: Any, cause: Throwable? = null): Nothing =
        throw ConfigParseException(DisplayText.Resource(problem, listOf(path) + args), cause)

    fun asText(): String = (this as? Text)?.value ?: fail(Strings.toml_must_be_string, shown)

    // A whole-numbered decimal is the same value written differently, so it
    // is accepted.
    fun asWhole(): Long = when {
        this is Whole -> value
        this is Decimal && value % 1.0 == 0.0 &&
            value >= Long.MIN_VALUE.toDouble() && value <= Long.MAX_VALUE.toDouble() -> value.toLong()
        else -> fail(Strings.toml_must_be_whole, shown)
    }

    fun asInt(): Int {
        val whole = asWhole()
        if (whole < Int.MIN_VALUE || whole > Int.MAX_VALUE) fail(Strings.toml_too_large, shown)
        return whole.toInt()
    }

    fun asDecimal(): Double {
        val number = when (this) {
            is Decimal -> value
            is Whole -> value.toDouble()
            else -> fail(Strings.toml_must_be_number, shown)
        }
        if (!number.isFinite()) fail(Strings.toml_must_be_finite, shown)
        return number
    }

    fun asBool(): Boolean = (this as? Bool)?.value ?: fail(Strings.toml_must_be_bool, shown)

    fun asItems(): List<TomlValue> = (this as? Items)?.items ?: fail(Strings.toml_must_be_array, shown)

    fun asTable(): Table = this as? Table ?: fail(Strings.toml_must_be_table)

    // Text, or a DisplayText for a value with no text form.
    private val shown: Any
        get() = when (this) {
            is Text -> "\"$value\""
            is Whole -> value.toString()
            is Decimal -> value.toString()
            is Bool -> value.toString()
            is Items -> DisplayText.Resource(Strings.toml_shown_array)
            is Table -> DisplayText.Resource(Strings.toml_shown_table)
        }
}
