package io.scottmckenzie.brick.tutorial

import io.scottmckenzie.brick.localization.Content
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

// A page of the tutorial. [id] is how the markdown links to it. A page that
// does not scroll fills the height it is given.
enum class TutorialSection(
    val id: String,
    internal val label: String,
    internal val markdown: DisplayText.Resource,
    internal val scrolls: Boolean = true,
) {
    Intro("intro", Strings.tutorial_section_intro, Content.tutorial.intro),
    Walkthroughs("walkthroughs", Strings.tutorial_section_walkthroughs, Content.tutorial.walkthroughs, scrolls = false),
    Explainer("explainer", Strings.tutorial_section_explainer, Content.tutorial.explainer),
    Config("config", Strings.tutorial_section_config, Content.tutorial.config),
    Commands("commands", Strings.tutorial_section_commands, Content.tutorial.commands),
    TryOut("try-out", Strings.tutorial_section_try_out, Content.tutorial.tryOut, scrolls = false),
    ;

    companion object {
        fun fromId(id: String): TutorialSection? = entries.find { it.id == id }
    }
}
