package com.press.pdfeditor.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset

enum class ToolType {
    VIEW,
    PEN,
    HIGHLIGHTER,
    TEXT,
    BOX_TEXT,
    IMAGE,
    ERASER
}

sealed class Annotation {
    abstract val id: String
    abstract val pageIndex: Int

    /** points and strokeWidth are fractions of page width/height (0..1). */
    data class PathAnnotation(
        override val id: String = java.util.UUID.randomUUID().toString(),
        override val pageIndex: Int,
        val points: List<Offset>,
        val color: Color,
        val strokeWidth: Float,
        val isHighlighter: Boolean = false
    ) : Annotation()

    /** x, y, width, height are fractions of the page (0..1). fontSize is PDF points at 595pt width. */
    data class TextAnnotation(
        override val id: String = java.util.UUID.randomUUID().toString(),
        override val pageIndex: Int,
        val text: String,
        val x: Float,
        val y: Float,
        val width: Float = 0.34f,
        val height: Float = 0.08f,
        val color: Color,
        val fontSize: Float = 16f,
        val letterSpacing: Float = 0f,
        val lineHeightMultiplier: Float = 1.2f
    ) : Annotation()

    /** x, y, width, height are fractions of the page (0..1). */
    data class ImageAnnotation(
        override val id: String = java.util.UUID.randomUUID().toString(),
        override val pageIndex: Int,
        val uriString: String,
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float
    ) : Annotation()

    /** x, y, width, height are fractions of the page (0..1). */
    data class BoxTextAnnotation(
        override val id: String = java.util.UUID.randomUUID().toString(),
        override val pageIndex: Int,
        val text: String = "",
        val boxCount: Int = 6,
        val x: Float,
        val y: Float,
        val width: Float = 0.5f,
        val height: Float = 0.08f,
        val color: Color = Color.Black,
        val fontSize: Float = 16f,
        val showBorders: Boolean = true
    ) : Annotation()
}
