package com.glyphmetronome.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.glyphmetronome.core.Tempo

// This was way too much effort than I expected it to be

private const val LIT = '#'
private const val UNLIT = '.'

private const val DIGIT_ROWS = 7
private const val DIGIT_COLUMNS = 5

// Room for the fastest tempo, so the number never changes its width.
private val DIGIT_COUNT = Tempo.RANGE.last.toString().length
private val COLUMNS = DIGIT_COUNT * (DIGIT_COLUMNS + 1) - 1

// Slightly less than half a cell.
private const val DOT_RADIUS = 0.42f

private val BLANK = List(DIGIT_ROWS) { UNLIT.toString().repeat(DIGIT_COLUMNS) }

private val DIGITS = listOf(
    listOf(".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
    listOf("..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."),
    listOf(".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"),
    listOf(".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."),
    listOf("...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."),
    listOf("#####", "#....", "####.", "....#", "....#", "#...#", ".###."),
    listOf(".###.", "#....", "#....", "####.", "#...#", "#...#", ".###."),
    listOf("#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."),
    listOf(".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
    listOf(".###.", "#...#", "#...#", ".####", "....#", "....#", ".###."),
)

/** The rows of a small dot display that shows [number], aligned to the right. A # is a lit dot. */
internal fun dotRows(number: Int): List<String> =
    number.toString()
        .padStart(DIGIT_COUNT)
        .map { it.digitToIntOrNull()?.let(DIGITS::get) ?: BLANK }
        .let { digits ->
            List(DIGIT_ROWS) { row -> digits.joinToString(separator = UNLIT.toString()) { it[row] } }
        }

/** Purely visual. The caller describes the number to screen readers. */
@Composable
internal fun DotMatrixNumber(number: Int, modifier: Modifier = Modifier) {
    val rows = remember(number) { dotRows(number) }

    Canvas(modifier.aspectRatio(COLUMNS.toFloat() / DIGIT_ROWS)) {
        val cell = size.width / COLUMNS
        rows.forEachIndexed { row, dots ->
            dots.forEachIndexed { column, dot ->
                drawCircle(
                    color = if (dot == LIT) PanelColors.lit else PanelColors.unlit,
                    radius = cell * DOT_RADIUS,
                    center = Offset(cell * (column + 0.5f), cell * (row + 0.5f)),
                )
            }
        }
    }
}
