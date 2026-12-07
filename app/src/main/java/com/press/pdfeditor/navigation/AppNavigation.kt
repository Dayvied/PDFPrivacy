package com.press.pdfeditor.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.press.pdfeditor.model.Artist
import com.press.pdfeditor.ui.screens.CardScreen
import com.press.pdfeditor.ui.screens.MockHome
import com.press.pdfeditor.ui.screens.PdfViewerScreen
import com.press.pdfeditor.viewmodel.PdfViewModel

@Composable
fun AppNavigation(artist: Artist) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            CardScreen(
                artist = artist,
                onNavigateToDetails = {
                    navController.navigate("details")
                }
            )
        }

        composable("details") {
            val viewModel: PdfViewModel = viewModel()
            //PdfViewerScreen(viewModel = viewModel)
            MockHome()
        }
    }
}

