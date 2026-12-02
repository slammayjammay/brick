package io.scottmckenzie.brick.configtoml.impl

import com.akuleshov7.ktoml.TomlInputConfig
import com.akuleshov7.ktoml.parsers.TomlParser
import com.akuleshov7.ktoml.tree.nodes.TomlKeyValueArray
import com.akuleshov7.ktoml.tree.nodes.TomlKeyValuePrimitive
import com.akuleshov7.ktoml.tree.nodes.TomlNode
import com.akuleshov7.ktoml.tree.nodes.TomlStubEmptyNode
import com.akuleshov7.ktoml.tree.nodes.TomlTable
import com.akuleshov7.ktoml.tree.nodes.pairs.values.TomlArray
import com.akuleshov7.ktoml.tree.nodes.pairs.values.TomlNull
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

// Reads TOML text into TomlValues. Nothing else in the codebase touches ktoml.
internal object TomlTree {
    private val INPUT_CONFIG = TomlInputConfig()

    fun parse(text: String): TomlValue.Table {
        val file = try {
            TomlParser(INPUT_CONFIG).parseString(text)
        } catch (e: Exception) {
            throw ConfigParseException(
                DisplayText.Resource(Strings.toml_syntax_error, listOf(DisplayText.Plain(e.message.orEmpty()))),
                e,
            )
        }
        return table("", file)
    }

    // A key given twice keeps its first value.
    private fun table(path: String, node: TomlNode): TomlValue.Table {
        val entries = LinkedHashMap<String, TomlValue>()
        for (child in node.children) {
            when (child) {
                is TomlTable -> {
                    val key = child.name
                    if (key !in entries) entries[key] = table(TomlPaths.child(path, key), child)
                }
                is TomlKeyValuePrimitive -> {
                    val key = child.key.last()
                    val itemPath = TomlPaths.child(path, key)
                    if (child.value is TomlNull) throw ConfigParseException(noValue(itemPath))
                    if (key !in entries) entries[key] = value(itemPath, child.value.content)
                }
                is TomlKeyValueArray -> {
                    val key = child.key.last()
                    if (key !in entries) entries[key] = array(TomlPaths.child(path, key), child.value as TomlArray)
                }
                is TomlStubEmptyNode -> {}
                else -> throw ConfigParseException(
                    DisplayText.Resource(
                        Strings.toml_node_unsupported,
                        listOf(
                            path.ifEmpty { DisplayText.Resource(Strings.toml_top_level) },
                            child::class.simpleName.orEmpty(),
                        ),
                    ),
                )
            }
        }
        return TomlValue.Table(path, entries)
    }

    private fun array(path: String, array: TomlArray): TomlValue.Items {
        val elements = try {
            array.parse(INPUT_CONFIG)
        } catch (e: Exception) {
            throw ConfigParseException(
                DisplayText.Resource(
                    Strings.toml_syntax_error_at,
                    listOf(path, DisplayText.Plain(e.message.orEmpty())),
                ),
                e,
            )
        }
        return TomlValue.Items(path, elements.mapIndexed { i, element ->
            val itemPath = "$path[$i]"
            when (element) {
                is TomlNull -> throw ConfigParseException(noValue(itemPath))
                is TomlArray -> array(itemPath, element)
                is com.akuleshov7.ktoml.tree.nodes.pairs.values.TomlValue -> value(itemPath, element.content)
                else -> throw ConfigParseException(
                    DisplayText.Resource(Strings.toml_item_unsupported, listOf(itemPath)),
                )
            }
        })
    }

    private fun value(path: String, content: Any?): TomlValue = when (content) {
        is String -> TomlValue.Text(path, content)
        is Long -> TomlValue.Whole(path, content)
        is Double -> TomlValue.Decimal(path, content)
        is Boolean -> TomlValue.Bool(path, content)
        else -> throw ConfigParseException(
            DisplayText.Resource(Strings.toml_value_unsupported, listOf(path, content.toString())),
        )
    }

    private fun noValue(path: String) = DisplayText.Resource(Strings.toml_no_value, listOf(path))
}
