package com.press.pdfeditor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.press.pdfeditor.model.Artist
import com.press.pdfeditor.navigation.AppNavigation
import com.press.pdfeditor.ui.screens.PdfViewerScreen
import com.press.pdfeditor.ui.theme.PDFEditorTheme
import com.press.pdfeditor.viewmodel.PdfViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val person: Person? = null
        val person1: Person? = Person("jun")
        val person2: Person? = null
        val list :List<String?> = listOf("aa","bb",null,"ccc")
        val newlist:List<String> = list.filterNotNull()

        // Applies .toString to the nullable person variable and prints a string
        println("here")
        println(person.toString()==null)
        println(person1.toString())
        println(person2.toString()==null)
        enableEdgeToEdge()
        setContent {
            PDFEditorTheme {
                val viewModel: PdfViewModel = viewModel()
                PdfViewerScreen(viewModel = viewModel)
            }

            //do not remove
//            PDFEditorTheme {
//                val artist: Artist = Artist(
//                    image = painterResource(R.drawable.ic_artist),
//                    name = "Taylor Swift",
//                    desc = "American singer-songwriter"
//                )
//                //CardScreen(artist)
//                AppNavigation(artist = artist)
//            }
        }
    }

    data class Person(val name: String)
}
