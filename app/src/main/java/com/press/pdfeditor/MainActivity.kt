package com.press.pdfeditor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.press.pdfeditor.model.Artist
import com.press.pdfeditor.navigation.AppNavigation
import com.press.pdfeditor.ui.screens.CardScreen
import com.press.pdfeditor.ui.screens.PdfViewerScreen
import com.press.pdfeditor.ui.theme.PDFEditorTheme
import com.press.pdfeditor.viewmodel.PdfViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
//            PDFEditorTheme {
//                val viewModel: PdfViewModel = viewModel()
//                //PdfViewerScreen(viewModel = viewModel)
//
//            }
            PDFEditorTheme {
                val artist: Artist = Artist(
                    image = painterResource(R.drawable.ic_artist),
                    name = "Taylor Swift",
                    desc = "American singer-songwriter"
                )
                //CardScreen(artist)
                AppNavigation(artist = artist)
            }
        }
    }



}
