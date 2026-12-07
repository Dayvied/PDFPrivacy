package com.press.pdfeditor.ui.screens

import android.service.autofill.OnClickAction
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.press.pdfeditor.R
import com.press.pdfeditor.model.EventItemObj
import com.press.pdfeditor.ui.theme.PDFEditorTheme
import com.press.pdfeditor.viewmodel.PdfViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventCardItem(eventItemObj: EventItemObj, onClick: () -> Unit = {}) {


        Column(
            modifier = Modifier
                .clickable { onClick() }
                .padding(10.dp)
                .fillMaxWidth()
                .background(color = Color.White),
            horizontalAlignment = Alignment.Start,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_artist),
                contentDescription = "Rounded Image",
                contentScale = ContentScale.Crop, // Crop to fit nicely inside the bounds
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(16.dp)) // <-- Clips image corners
            )
            Text(
                text = eventItemObj.title,
                textAlign = TextAlign.Start,
                fontSize = 16.sp,
                lineHeight = 16.sp,
                color = Color.Black
            )
            Text(
                modifier = Modifier
                    .background(color = Color.Red),
                text = eventItemObj.type,
                textAlign = TextAlign.Start,
                fontSize = 14.sp,
                lineHeight = 14.sp,
                color = Color.White,
            )
            Text(
                text = eventItemObj.desc,
                textAlign = TextAlign.Start,
                fontSize = 14.sp,
                lineHeight = 14.sp,
                color = Color.Gray
            )
        }

}


@Composable
fun EventGridList(items: List<EventItemObj>, onItemClick: (EventItemObj) -> Unit = {}) {
//    LazyVerticalStaggeredGrid(
//        columns = StaggeredGridCells.Fixed(2), // 2 items per row
//        contentPadding = PaddingValues(16.dp),
//        horizontalArrangement = Arrangement.spacedBy(10.dp),
//        verticalItemSpacing = 10.dp
//    ) {
//        items(items) { item ->
//            // Replace with your Card/Item Composable
//            EventCardItem(eventItemObj = item)
//        }
//    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items.filterIndexed { index, obj ->  index % 2 == 0 }.forEach { item ->
                EventCardItem(eventItemObj = item, onClick = { onItemClick(item) })
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items.filterIndexed { index, obj ->  index % 2 == 1 }.forEach { item ->
                EventCardItem(eventItemObj = item, onClick = { onItemClick(item) })
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun EventGridListPreview() {
    val sampleEventItems = listOf(
        EventItemObj(
            title = "Find Airport Hotel",
            type = "Entertainment",
            price = "$50",
            img = "",
            desc = "Includes 23KD Checked Baggage x2"
        ),
        EventItemObj(
            title = "Your K-Adventure starts here.",
            type = "Technology",
            price = "$120",
            img = "",
            desc = "Includes 23KD Checked Baggage x2"
        ),
        EventItemObj(
            title = "Explore Algerie, North Adrica",
            type = "Culture",
            price = "$25",
            img = "",
            desc = "Stay close, rest away"
        ),
        EventItemObj(
            title = "Uncover Colombo with SriLanka Airline",
            type = "Food & Drink",
            price = "Free",
            img = "",
            desc = "Includes 23KD Checked Baggage x2"
        )
    )

    PDFEditorTheme {
        EventGridList(items = sampleEventItems)
    }
}

