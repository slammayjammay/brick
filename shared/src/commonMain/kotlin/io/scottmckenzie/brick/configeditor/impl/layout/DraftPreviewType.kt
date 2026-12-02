package io.scottmckenzie.brick.configeditor.impl.layout

import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.localization.DisplayText

// The last [layout] a draft resolved to, and why the current draft does not
// resolve, when it does not.
internal data class DraftPreviewType(val layout: LayoutType?, val problem: DisplayText?)
