package io.scottmckenzie.brick.tutorial.impl.widget

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// The first is shown by default.
private val DEMO_SENTENCES = listOf(
    "I'm good! How are you?",
    "The quick brown fox jumped over the lazy dog.",
    "1+2=3, 5-7-2040@9:00pm",
)

// The <TypingWalkthrough/> markdown widget: a picker of a sentence to type,
// above a walkthrough of typing it on the config [demoConfig] loads. Fills
// the height it is given.
// [horizontalPadding] pads the left and right of everything but the keyboard.
@Composable
internal fun TypingWalkthroughWidgetUI(
    demoConfig: DemoConfig,
    horizontalPadding: Dp,
) {
    var sentence by remember { mutableStateOf(DEMO_SENTENCES.first()) }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SentencePickerHeaderUI(
            sentence = sentence,
            onSelect = { sentence = it },
            modifier = Modifier.padding(horizontal = horizontalPadding),
        )
        DemoConfigUI(demoConfig, placeholder = { Spacer(Modifier.weight(1f)) }) { config ->
            TypingWalkthroughUI(
                target = sentence,
                config = config,
                horizontalPadding = horizontalPadding,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

// One line tall. A sentence too long to fit scrolls sideways; tapping it
// opens a menu of [DEMO_SENTENCES].
@Composable
private fun SentencePickerHeaderUI(
    sentence: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    Box(modifier = modifier) {
        Text(
            sentence,
            style = MaterialTheme.typography.titleLarge,
            color = primary,
            textDecoration = TextDecoration.Underline,
            softWrap = false,
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .clickable { expanded = true },
        )
        // Otherwise the menu sizes to its items, which cap themselves at 280dp.
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth(),
        ) {
            for (option in DEMO_SENTENCES) {
                DropdownMenuItem(
                    text = { Text(option, color = if (option == sentence) primary else Color.Unspecified) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}
