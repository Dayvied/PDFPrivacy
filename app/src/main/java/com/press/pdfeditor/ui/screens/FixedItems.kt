package com.press.pdfeditor.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.press.pdfeditor.model.Annotation


@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
fun FixedScreen() {
    Scaffold() { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxWidth()
                .background(color = Color.LightGray),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {

            DashboardItems()
        }
    }
}

@Preview
@Composable
fun DashboardItems() {
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(10.dp)
        ) {
            Image(painter = painterResource(
                id = R.drawable.ic_artist),
                contentDescription = "",
                modifier = Modifier.size(45.dp)
                    .clip(CircleShape)
            )
            Text("Flights",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(10.dp)
        ) {
            Image(painter = painterResource(
                id = R.drawable.ic_artist),
                contentDescription = "",
                modifier = Modifier.size(45.dp)
                    .clip(CircleShape)
            )
            Text("SNAP! \n Flight+Hotel",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(10.dp)
        ) {
            Image(painter = painterResource(
                id = R.drawable.ic_artist),
                contentDescription = "",
                modifier = Modifier.size(45.dp)
                    .clip(CircleShape)
            )
            Text("Hotels",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(10.dp)
        ) {
            Image(painter = painterResource(
                id = R.drawable.ic_artist),
                contentDescription = "",
                modifier = Modifier.size(45.dp)
                    .clip(CircleShape)
            )
            Text("Ride\nE-Hailing",
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 10.sp,
                color = Color.Gray)
        }

    }
}