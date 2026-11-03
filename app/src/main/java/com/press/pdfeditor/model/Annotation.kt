package com.press.pdfeditor.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset

enum class ToolType {
    VIEW,
    PEN,
    HIGHLIGHTER,
    TEXT,
    IMAGE,
    ERASER
}

sealed class Annotation {
    abstract val id: String
    abstract val pageIndex: Int

    data class PathAnnotation(
        override val id: String = java.util.UUID.randomUUID().toString(),
        override val pageIndex: Int,
        val points: List<Offset>,
        val color: Color,
        val strokeWidth: Float,
        val isHighlighter: Boolean = false
    ) : Annotation()

    data class TextAnnotation(
        override val id: String = java.util.UUID.randomUUID().toString(),
        override val pageIndex: Int,
        val text: String,
        val x: Float,
        val y: Float,
        val width: Float = 200f,
        val height: Float = 60f,
        val color: Color,
        val fontSize: Float = 16f
    ) : Annotation()

    data class ImageAnnotation(
        override val id: String = java.util.UUID.randomUUID().toString(),
        override val pageIndex: Int,
        val uriString: String,
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float
    ) : Annotation()
}
