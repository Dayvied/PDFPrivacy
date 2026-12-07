package com.press.pdfeditor.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.internal.composableLambda
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.press.pdfeditor.R
import com.press.pdfeditor.model.Artist
import com.press.pdfeditor.model.EventItemObj
import com.press.pdfeditor.viewmodel.PdfViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardScreen(artist: Artist,
               onNavigateToDetails: () -> Unit = {}) {
    var selectedIndex by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Artist")
                },
                navigationIcon = {
                    IconButton(onClick = {
                    }) {
                        Icon(
                            imageVector = Icons.Default.Circle,
                            contentDescription = "Profile"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                    }) {
                        Icon(
                            imageVector = Icons.Default.Wallet,
                            contentDescription = "Wallet"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .background(color = Color.White),
            horizontalAlignment = Alignment.CenterHorizontally,
            //verticalArrangement = Arrangement.Center,
        ) {
            val sampleEventItems = listOf(
                EventItemObj(
                    title = "Find Airport Hotel",
                    type = "Entertainment",
                    price = "$50",
                    img = "",
                    desc = "Stay close, rest away"
                ),
                EventItemObj(
                    title = "Your K-Adventure starts here.",
                    type = "Technology",
                    price = "$120",
                    img = "",
                    desc = "Includes 23KD Checked Baggage x2"
                ),
                EventItemObj(
                    title = "Explore Algerie",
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
                ),
                EventItemObj(
                    title = "Explore Algerie",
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
                ),
                EventItemObj(
                    title = "Explore Algerie",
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
            val sampleEventItems2 = listOf(
                EventItemObj(
                    title = "Find Airport Hotel",
                    type = "Entertainment",
                    price = "$50",
                    img = "",
                    desc = "Stay close, rest away"
                ),
                EventItemObj(
                    title = "Your K-Adventure starts here.",
                    type = "Technology",
                    price = "$120",
                    img = "",
                    desc = "Includes 23KD Checked Baggage x2"
                ),
                EventItemObj(
                    title = "Explore Algerie",
                    type = "Culture",
                    price = "$25",
                    img = "",
                    desc = "Stay close, rest away"
                ),
            )

            RoundedCard()
            DashboardItems()
            DashboardLazyItems()
            //EventSelectors()

            EventSelectors(
                selectedIndex = selectedIndex,
                onTabSelected = { newIndex -> selectedIndex = newIndex }
            )
            EventGridList(
                items = if(selectedIndex == 0) sampleEventItems else sampleEventItems2,
                onItemClick = { item ->
                    onNavigateToDetails()
                }
            )

            //EventGridList(sampleEventItems2)
//            ArtistCard()
//            ArtistCardColumn()
//            ArtistCardRow(artist)
//            ArtistAvatar(artist)
//            WithConstraintsComposable()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
fun CardScreen2( ) {

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Artist2")
                },
                navigationIcon = {
                    IconButton(onClick = {
                    }) {
                        Icon(
                            imageVector = Icons.Default.Circle,
                            contentDescription = "Profile"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                    }) {
                        Icon(
                            imageVector = Icons.Default.Wallet,
                            contentDescription = "Wallet"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(color = Color.LightGray),
            horizontalAlignment = Alignment.CenterHorizontally,
            //verticalArrangement = Arrangement.Center,
        ) {
            RoundedCard()
            DashboardItems()
            DashboardLazyItems()
            //ArtistCard()
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RoundedCard() {
    Card(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
        ,
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 10.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Departs Sun 10 Dec 2026",
                    fontSize = 10.sp,
                    color = Color.Gray)
                Image(painter = painterResource(
                    id = R.drawable.ic_artist),
                    contentDescription = "",
                    modifier = Modifier.size(25.dp)
                        .clip(CircleShape)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(0.dp,5.dp,0.dp,0.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Kuching",
                    color = Color.Black)
                Image(painter = painterResource(
                    id = R.drawable.ic_artist),
                    contentDescription = "",
                    modifier = Modifier.size(20.dp)
                        .clip(CircleShape)
                )
                Text("Penang",
                    color = Color.Black)
            }
            Row(
                modifier = Modifier
                    .padding(0.dp,0.dp,0.dp,5.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("10:00",
                    fontSize = 10.sp,
                    color = Color.Gray)
                Text("10:30",
                    fontSize = 10.sp,
                    color = Color.Gray)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth(),
            ) {
                Column() {
                    Text("Booking no.",
                        fontSize = 10.sp,
                        color = Color.Gray)
                    Text("TRRAFD",
                        color = Color.Black)
                }
                Column(
                    modifier = Modifier.padding(5.dp,0.dp,0.dp,0.dp)
                ) {
                    Text("Flight no.",
                        fontSize = 10.sp,
                        color = Color.Gray)
                    Text("AK5879",
                        color = Color.Black)
                }
                Column(
                    modifier = Modifier.padding(5.dp,0.dp,0.dp,0.dp)
                ) {
                    Text("Status",
                        fontSize = 10.sp,
                        color = Color.Gray)
                    Text("Confirmed",
                        color = Color.Green)
                }
            }

            Surface(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .clickable {
                    // Handle button click
                },
                shape = RoundedCornerShape(12.dp),
                color = Color.Green
            ) {
                Text(
                    text = "Add-ons",
                    color = Color.White,
                    modifier = Modifier.padding(
                        horizontal = 12.dp,
                        vertical = 2.dp
                    )
                )
            }
        }
    }
}


@Composable
fun EventSelectors(selectedIndex: Int, onTabSelected:(Int) -> Unit) {
    //var selectedIndex by remember { mutableIntStateOf(0) }

    Row(
        modifier = Modifier.fillMaxWidth()
        .padding(start = 10.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .padding(start = 10.dp)
                .width(IntrinsicSize.Max) // <-- 1. Put IntrinsicSize.Max on Column
                .clickable{ onTabSelected(0) }
        ) {
            Text(
                text = "For you",
                maxLines = 1,
                softWrap = false,
                color = Color.Black
            )
            HorizontalDivider(
                thickness = 3.dp,
                color = if(selectedIndex == 0)Color.Black else Color.Transparent
            )
        }
        Column(
            modifier = Modifier
                .padding(start = 10.dp)
                .width(IntrinsicSize.Max) // <-- 1. Put IntrinsicSize.Max on Column
                .clickable{ onTabSelected(1) }
        ) {
            Text(
                text = "Promotions",
                maxLines = 1,
                softWrap = false,
                color = Color.Black
            )
            HorizontalDivider(
                thickness = 3.dp,
                color = if(selectedIndex == 1)Color.Black else Color.Transparent
            )
        }
    }
}



//@Preview(showBackground = true)
@Composable
fun ArtistCard() {
    Text("Alfred Sisley")
}

@Composable
fun ArtistCardColumn() {
    Column {
        Text("sdasf")
        Text("as asr asf")
    }
}

@Composable
fun ArtistCardRow(artist: Artist) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(painter = artist.image, contentDescription = "Artist image")
        Column {
            Text(artist.name)
            Text(artist.desc)
        }
    }
}

@Composable
fun ArtistAvatar(artist: Artist) {
    Row {
        Image(painter = artist.image, contentDescription = "Artist image")
        Icon(Icons.Filled.Favorite, contentDescription = "Fav")
    }
}

@Composable
fun WithConstraintsComposable() {
    BoxWithConstraints {
        Text("My minHeight is $minHeight while my maxWidth is $maxWidth")
    }
}