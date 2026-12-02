package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.localization.Strings

// One key of a TOML table, read into and written from a [T].
internal class TomlField<T, V : Any>(
    val key: String,
    private val get: (T) -> V?,
    private val set: (T, V) -> T,
    private val read: (TomlValue) -> V,
    private val write: (V) -> String,
) {
    fun readInto(target: T, table: TomlValue.Table): T = table[key]?.let { set(target, read(it)) } ?: target

    // Null when [source] leaves this key unset.
    fun entry(source: T): String? = get(source)?.let { "$key = ${write(it)}" }

    companion object {
        fun <T> long(key: String, get: (T) -> Long?, set: (T, Long) -> T) =
            TomlField(key, get, set, { it.asWhole() }, { it.toString() })

        fun <T> int(key: String, get: (T) -> Int?, set: (T, Int) -> T) =
            TomlField(key, get, set, { it.asInt() }, { it.toString() })

        fun <T> float(key: String, get: (T) -> Float?, set: (T, Float) -> T) =
            TomlField(key, get, set, { it.asDecimal().toFloat() }, { it.toString() })

        fun <T> floatList(key: String, get: (T) -> List<Float>?, set: (T, List<Float>) -> T) =
            TomlField(
                key, get, set,
                { value -> value.asItems().map { it.asDecimal().toFloat() } },
                { list -> TomlWriter.array(list.map { it.toString() }) },
            )

        // One of [options], by the name [nameOf] gives it.
        fun <T, V : Any> choice(
            key: String,
            options: List<V>,
            nameOf: (V) -> String,
            get: (T) -> V?,
            set: (T, V) -> T,
        ) = TomlField(
            key, get, set,
            { value ->
                val name = value.asText()
                options.firstOrNull { nameOf(it) == name } ?: value.fail(Strings.toml_unknown_value, name)
            },
            { TomlWriter.string(nameOf(it)) },
        )

        // A value written inline as `key = { ... }`.
        fun <T, V : Any> inlineTable(key: String, fields: TomlFields<V>, get: (T) -> V?, set: (T, V) -> T) =
            TomlField(key, get, set, { fields.read(it.asTable()) }, { fields.inline(it) })
    }
}

// A value written as its own `[path.key]` table.
internal class TomlSubtable<T, V : Any>(
    val key: String,
    private val fields: TomlFields<V>,
    private val get: (T) -> V?,
    private val set: (T, V) -> T,
) {
    fun readInto(target: T, table: TomlValue.Table): T =
        table[key]?.let { set(target, fields.read(it.asTable())) } ?: target

    fun write(parentPath: String, source: T): String? =
        get(source)?.let { fields.table(TomlPaths.child(parentPath, key), it) }
}

// The keys of one TOML table. Reading and writing both go through [fields],
// so adding a key to the list covers both directions.
internal class TomlFields<T>(private val empty: T, private val fields: List<TomlField<T, *>>) {
    val keys: Set<String> = fields.mapTo(LinkedHashSet()) { it.key }

    // [otherKeys] are keys of [table] that someone else reads.
    fun read(table: TomlValue.Table, otherKeys: Set<String> = emptySet()): T {
        table.requireOnly(keys + otherKeys)
        return fields.fold(empty) { target, field -> field.readInto(target, table) }
    }

    // In [fields] order.
    fun entries(source: T): List<String> = fields.mapNotNull { it.entry(source) }

    fun inline(source: T): String = TomlWriter.inlineTable(entries(source))

    fun table(path: String, source: T): String = TomlWriter.table(path, entries(source))
}
