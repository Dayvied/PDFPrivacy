package com.press.pdfeditor.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.press.pdfeditor.R

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
fun DashboardLazy() {
//    Scaffold() { innerPadding ->
//        Column(
//            modifier = Modifier
//                .padding(innerPadding)
//                .fillMaxWidth()
//                .background(color = Color.LightGray),
//            horizontalAlignment = Alignment.CenterHorizontally,
//            verticalArrangement = Arrangement.Center,
//        ) {
//
//            DashboardLazyItems()
//        }
//    }
    DashboardLazyItems()
}

@Composable
fun DashboardLazyItems() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Flights",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Flights",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Flight and hotel",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "SNAP!\nFlight+Hotel",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Hotels",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Hotels",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_artist),
                contentDescription = "Ride-hailing",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
            )
            Text(
                "Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray
            )
        }
    }
}