package com.press.pdfeditor.model

import androidx.compose.ui.graphics.painter.Painter

data class Artist(
    val image: Painter,
    val name: String,
    val desc: String,
)