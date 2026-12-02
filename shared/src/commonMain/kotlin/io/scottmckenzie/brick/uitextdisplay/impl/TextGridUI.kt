package io.scottmckenzie.brick.uitextdisplay.impl

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.scottmckenzie.brick.textfield.GridPointType
import io.scottmckenzie.brick.textfield.TextGrid
import io.scottmckenzie.brick.uitextdisplay.TextDisplayColorsType
import io.scottmckenzie.brick.uitheme.monospaceFontFamily
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

internal val DefaultTextGridFontSize = 22.5.sp

// Cell size as a multiple of the font size. Fixed, so the grid is the same
// whichever font draws the glyphs.
private const val CELL_WIDTH_PER_FONT_SIZE = 0.6f
private const val CELL_HEIGHT_PER_FONT_SIZE = 1.2f

// Distinct glyphs kept measured between frames.
private const val GLYPH_CACHE_SIZE = 64

// How long a blinking caret stays on, and then off.
private const val CARET_BLINK_HALF_PERIOD_MS = 530L

private val CaretWidth = 2.dp
private val GoalpostCapSize = 6.dp

// In whole pixels, so a box sized to N cells holds exactly N.
internal fun Density.gridCellSize(fontSize: TextUnit): IntSize {
    val fontSizePx = fontSize.toPx()
    return IntSize(
        (fontSizePx * CELL_WIDTH_PER_FONT_SIZE).roundToInt().coerceAtLeast(1),
        (fontSizePx * CELL_HEIGHT_PER_FONT_SIZE).roundToInt().coerceAtLeast(1),
    )
}

// Draws [grid] with its selection, scrolled so the box's top-left sits at the
// grid point [scroll]. Glyphs are measured at [fontSize] and drawn [zoom]
// times bigger, so zooming never measures them again. A glyph too big for its
// cell is shrunk to fit. With [range], [fixed] is drawn as a plain bar and
// [moving] as a goalpost; otherwise there is one caret at [moving].
@Composable
internal fun TextGridUI(
    grid: TextGrid,
    fixed: GridPointType,
    moving: GridPointType,
    range: Boolean,
    scroll: () -> GridPointType,
    colors: TextDisplayColorsType,
    fontSize: TextUnit,
    zoom: Float,
    blink: Boolean,
    modifier: Modifier = Modifier,
) {
    val cell = with(LocalDensity.current) { gridCellSize(fontSize) }
    val textMeasurer = rememberTextMeasurer(cacheSize = GLYPH_CACHE_SIZE)
    val glyphStyle = remember(colors.text, fontSize) {
        TextStyle(color = colors.text, fontFamily = monospaceFontFamily(), fontSize = fontSize)
    }

    var caretOn by remember { mutableStateOf(true) }
    if (blink && !range) {
        // Solid again whenever the caret moves, so it never vanishes
        // mid-typing.
        LaunchedEffect(moving) {
            caretOn = true
            while (true) {
                delay(CARET_BLINK_HALF_PERIOD_MS)
                caretOn = !caretOn
            }
        }
    }

    Spacer(
        modifier.drawBehind {
            val cellWidth = cell.width * zoom
            val cellHeight = cell.height * zoom
            val from = scroll()
            val originX = from.col * cellWidth
            val originY = from.row * cellHeight
            fun topLeft(row: Float, col: Float) = Offset(col * cellWidth - originX, row * cellHeight - originY)

            val rowsInView = maxOf(0, floor(originY / cellHeight).toInt())..
                minOf(grid.height - 1, ceil((originY + size.height) / cellHeight).toInt() - 1)
            val firstCol = maxOf(0, floor(originX / cellWidth).toInt())
            val lastCol = ceil((originX + size.width) / cellWidth).toInt() - 1

            if (range) {
                for (span in grid.selectionSpans(fixed, moving, rowsInView)) {
                    drawRect(
                        color = colors.highlight,
                        topLeft = topLeft(span.row.toFloat(), span.startCol),
                        size = Size((span.endCol - span.startCol) * cellWidth, cellHeight),
                    )
                }
            }
            for (row in rowsInView) {
                for (col in firstCol..minOf(lastCol, grid.rowWidth(row) - 1)) {
                    val layout = textMeasurer.measure(grid.cellText(row, col), glyphStyle)
                    val width = layout.size.width
                    val height = layout.size.height
                    if (width == 0 || height == 0) continue
                    val fit = minOf(1f, cell.width.toFloat() / width, cell.height.toFloat() / height)
                    val center = topLeft(row.toFloat(), col.toFloat()) + Offset(cellWidth / 2, cellHeight / 2)
                    scale(fit * zoom, pivot = center) {
                        drawText(layout, topLeft = center - Offset(width / 2f, height / 2f))
                    }
                }
            }

            if (range) {
                drawCaret(topLeft(fixed.row, fixed.col), cellHeight, colors.cursor, capColor = null)
                drawCaret(topLeft(moving.row, moving.col), cellHeight, colors.goalpost, colors.goalpostEnds)
            } else if (!blink || caretOn) {
                drawCaret(topLeft(moving.row, moving.col), cellHeight, colors.cursor, capColor = null)
            }
        },
    )
}

// A bar [height] tall centred on [top]'s x, with a round cap centred on each
// end when [capColor] is given. Skipped when the bar is out of view.
private fun DrawScope.drawCaret(top: Offset, height: Float, color: Color, capColor: Color?) {
    val width = CaretWidth.toPx()
    val left = top.x - width / 2
    if (left + width <= 0f || left >= size.width) return
    if (top.y + height <= 0f || top.y >= size.height) return
    drawRect(color, Offset(left, top.y), Size(width, height))
    if (capColor == null) return
    val capRadius = GoalpostCapSize.toPx() / 2
    drawCircle(capColor, capRadius, Offset(top.x, top.y))
    drawCircle(capColor, capRadius, Offset(top.x, top.y + height))
}
