package com.press.pdfeditor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Color definitions matching the AirAsia MOVE palette
private val MoveGreen = Color(0xFF00D166)
private val MoveDarkGreen = Color(0xFF003816)
private val CardBorderColor = Color(0xFFE5E7EB)
private val TextPrimary = Color(0xFF1E2022)
private val TextSecondary = Color(0xFF6B7280)
private val ConfirmedGreen = Color(0xFF00875A)
private val AppBackground = Color(0xFFF9FAFB)


@Composable
fun MockHome(
    modifier: Modifier = Modifier
) {
    var selectedBottomNavIndex by remember { mutableIntStateOf(0) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.White,
        bottomBar = {
            MockBottomNavigationBar(
                selectedIndex = selectedBottomNavIndex,
                onItemSelected = { selectedBottomNavIndex = it }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. Top Header Profile Row
            TopHeaderBar(
                userName = "Josh",
                onWalletClick = {}
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 2. Upcoming Flights Horizontal Carousel
            UpcomingFlightCards()

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Service Icons Grid (Two Rows)
            ServicesSection()

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Promo Banner (OH-SEM MALAYSIA)
            PromoBannerSection()

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Tabs ("For you", "Promotions")
            TabsSection(
                selectedTabIndex = selectedTabIndex,
                onTabSelected = { selectedTabIndex = it }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 6. Featured Promo Cards Row
            FeaturedPromoCardsRow()

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// 1. Top Header
// ---------------------------------------------------------------------------
@Composable
private fun TopHeaderBar(
    userName: String,
    onWalletClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // User initial avatar
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFFE8EEF8)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = userName.firstOrNull()?.uppercase() ?: "D",
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF334E68)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Greeting
        Text(
            text = "Hi $userName",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.weight(1f))

        // Wallet icon
        IconButton(
            onClick = onWalletClick,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AccountBalanceWallet,
                contentDescription = "Wallet",
                tint = TextPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 2. Flight Cards Carousel
// ---------------------------------------------------------------------------
data class FlightInfo(
    val departureDate: String,
    val origin: String,
    val originTime: String,
    val destination: String,
    val destinationTime: String,
    val bookingNo: String,
    val flightNo: String,
    val status: String
)

@Composable
private fun UpcomingFlightCards() {
    val flights = listOf(
        FlightInfo(
            departureDate = "Departs Sat, 11 Dec 2026",
            origin = "Kuala Lumpur",
            originTime = "12:10",
            destination = "Kuching",
            destinationTime = "14:15",
            bookingNo = "XXXXXX",
            flightNo = "XXXXXX",
            status = "Confirmed"
        ),
        FlightInfo(
            departureDate = "Departs Sun, 10 Dec 2026",
            origin = "Bintulu",
            originTime = "18:10",
            destination = "Kuala Lumpur",
            destinationTime = "20:15",
            bookingNo = "XXXXXX",
            flightNo = "XXXXXX",
            status = "Confirmed"
        )
    )

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(flights) { flight ->
            FlightCardItem(flight = flight)
        }
    }
}

@Composable
private fun FlightCardItem(flight: FlightInfo) {
    Card(
        modifier = Modifier
            .width(320.dp)
            .shadow(1.dp, shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, CardBorderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header Row: Departs date and overflow menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = flight.departureDate,
                    fontSize = 13.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Normal
                )
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Options",
                    tint = Color(0xFF6B7280),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Flight Route Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Origin
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = flight.origin,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = flight.originTime,
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }

                // Airplane Icon
                Icon(
                    imageVector = Icons.Default.Flight,
                    contentDescription = "Flight Direction",
                    tint = Color(0xFF4B5563),
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(90f)
                        .padding(horizontal = 2.dp)
                )

                // Destination
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = flight.destination,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = flight.destinationTime,
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Booking Details Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "Booking no.", fontSize = 12.sp, color = TextSecondary)
                    Text(text = flight.bookingNo, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }

                Column {
                    Text(text = "Flight no.", fontSize = 12.sp, color = TextSecondary)
                    Text(text = flight.flightNo, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }

                Column {
                    Text(text = "Status", fontSize = 12.sp, color = TextSecondary)
                    Text(text = flight.status, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ConfirmedGreen)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Add-ons Button
            Button(
                onClick = {},
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoveGreen,
                    contentColor = MoveDarkGreen
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    text = "Add-ons",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 3. Service Icons Grid
// ---------------------------------------------------------------------------
data class ServiceItem(
    val title: String,
    val subtitle: String? = null,
    val iconVector: ImageVector,
    val iconBgColor: Color,
    val iconTint: Color
)

@Composable
private fun ServicesSection() {
    val topServices = listOf(
        ServiceItem("Flights", null, Icons.Default.Flight, Color(0xFFE8F8F0), Color(0xFF00AA55)),
        ServiceItem("SNAP!", "Flight+Hotel", Icons.Default.Bed, Color(0xFFE6F5EF), Color(0xFF00AA55)),
        ServiceItem("Hotels", null, Icons.Default.Hotel, Color(0xFFEAF8F2), Color(0xFF00AA55)),
        ServiceItem("Ride", "E-hailing", Icons.Default.DirectionsCar, Color(0xFFE8F8F0), Color(0xFF00AA55))
    )

    val bottomServices = listOf(
        ServiceItem("Check in &\nAdd-ons", null, Icons.Default.ConfirmationNumber, Color(0xFFE8F5E9), Color(0xFF2E7D32)),
        ServiceItem("Points\nexchange", null, Icons.Default.CurrencyExchange, Color(0xFFFFF8E1), Color(0xFFF57F17)),
        ServiceItem("Pre-book\nduty-free", null, Icons.Default.ShoppingBag, Color(0xFFE0F2F1), Color(0xFF00796B)),
        ServiceItem("MOVETIX\nEvents", null, Icons.Default.SportsSoccer, Color(0xFFE8F5E9), Color(0xFF2E7D32)),
        ServiceItem("Deals", null, Icons.Default.LocalOffer, Color(0xFFE8F8F0), Color(0xFF00AA55))
    )

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Top 4 Main Services Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            topServices.forEach { item ->
                ServiceItemView(item = item, modifier = Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Second Row with Horizontal Scroll
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            bottomServices.forEach { item ->
                ServiceItemView(item = item, modifier = Modifier.width(72.dp))
            }
        }
    }
}

@Composable
private fun ServiceItemView(
    item: ServiceItem,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable { }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Stylized 3D-effect icon badge
        Box(
            modifier = Modifier
                .size(52.dp)
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(item.iconBgColor)
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.iconVector,
                contentDescription = item.title,
                tint = item.iconTint,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Title
        Text(
            text = item.title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp
        )

        // Optional subtitle (e.g. Flight+Hotel, E-hailing)
        if (item.subtitle != null) {
            Text(
                text = item.subtitle,
                fontSize = 10.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 12.sp
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Promo Banner ("OH-SEM MALAYSIA!")
// ---------------------------------------------------------------------------
@Composable
private fun PromoBannerSection() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(1.dp, shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F8F7)),
        border = BorderStroke(1.dp, Color(0xFFE5E7EB))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left content: Festive Malaysia branding
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Partner badges
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFE02424))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "airasia MOVE",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "Visit Malaysia",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00796B)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "OH-SEM\nMALAYSIA!",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF004D40),
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Discover local gems",
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right content: Deals green badge
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF004D40), Color(0xFF00382E))
                        )
                    )
                    .padding(8.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "TRAVEL LOCAL, PAY LESS",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFFD54F),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        // Flights discount
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "FLIGHTS", fontSize = 8.sp, color = Color.White)
                            Text(
                                text = "UP TO 20%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = MoveGreen
                            )
                            Text(text = "OFF", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        // Divider line
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(Color.White.copy(alpha = 0.3f))
                        )

                        // Flight+Hotel discount
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "FLIGHT+HOTEL", fontSize = 7.sp, color = Color.White)
                            Text(
                                text = "MYR 120",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = MoveGreen
                            )
                            Text(text = "OFF", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Promo Code Pill
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "USE CODE CUTIMY",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF004D40)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "T&C APPLY",
                        fontSize = 6.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 5. Tabs Section ("For you" & "Promotions")
// ---------------------------------------------------------------------------
@Composable
private fun TabsSection(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf("For you", "Promotions")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        tabs.forEachIndexed { index, title ->
            val isSelected = selectedTabIndex == index
            Column(
                modifier = Modifier
                    .clickable { onTabSelected(index) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) TextPrimary else TextSecondary
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Underline indicator for selected tab
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(TextPrimary)
                    )
                } else {
                    Spacer(modifier = Modifier.height(3.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 6. Featured Promo Cards Row
// ---------------------------------------------------------------------------
@Composable
private fun FeaturedPromoCardsRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Card 1: Airport Hotels KLIA
        Card(
            modifier = Modifier
                .weight(1f)
                .height(200.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF00B060))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    Text(
                        text = "AIRPORT\nHOTELS",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF003816),
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Yellow KLIA pill
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFFFD54F))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "KLIA",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1E2022)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Bottom icons: hotel & plane
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Icon(
                            imageVector = Icons.Default.Hotel,
                            contentDescription = "Hotel",
                            tint = Color(0xFF003816).copy(alpha = 0.8f),
                            modifier = Modifier.size(36.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.Luggage,
                            contentDescription = "Luggage",
                            tint = Color(0xFF003816).copy(alpha = 0.8f),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }

        // Card 2: Fly from Kota Kinabalu to Incheon
        Card(
            modifier = Modifier
                .weight(1f)
                .height(200.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF004D40))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                // Header: Fly from Kota Kinabalu
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FLY FROM KOTA KINABALU",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Flight,
                        contentDescription = null,
                        tint = MoveGreen,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Incheon headline
                Text(
                    text = "INCHEON",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Price
                Text(
                    text = "FROM",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00D166)
                )
                Text(
                    text = "MYR 700",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF00D166)
                )

                Spacer(modifier = Modifier.weight(1f))

                // Airline badge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "JEJUair",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFF5722)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 7. Bottom Navigation Bar
// ---------------------------------------------------------------------------
@Composable
private fun MockBottomNavigationBar(
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit
) {
    Column {
        HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 1.dp)

        NavigationBar(
            containerColor = Color.White,
            tonalElevation = 0.dp,
            modifier = Modifier.height(64.dp)
        ) {
            // Item 1: Check-in
            NavigationBarItem(
                selected = selectedIndex == 0,
                onClick = { onItemSelected(0) },
                icon = {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Flight,
                            contentDescription = "Check-in",
                            modifier = Modifier
                                .size(24.dp)
                                .rotate(-45f)
                        )
                    }
                },
                label = {
                    Text(
                        text = "Check-in",
                        fontSize = 11.sp,
                        fontWeight = if (selectedIndex == 0) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFF004D40),
                    selectedTextColor = Color(0xFF004D40),
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                    indicatorColor = Color.Transparent
                )
            )

            // Item 2: Messages
            NavigationBarItem(
                selected = selectedIndex == 1,
                onClick = { onItemSelected(1) },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Messages",
                        modifier = Modifier.size(24.dp)
                    )
                },
                label = {
                    Text(
                        text = "Messages",
                        fontSize = 11.sp,
                        fontWeight = if (selectedIndex == 1) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFF004D40),
                    selectedTextColor = Color(0xFF004D40),
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                    indicatorColor = Color.Transparent
                )
            )

            // Item 3: Purchases
            NavigationBarItem(
                selected = selectedIndex == 2,
                onClick = { onItemSelected(2) },
                icon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                        contentDescription = "Purchases",
                        modifier = Modifier.size(24.dp)
                    )
                },
                label = {
                    Text(
                        text = "Purchases",
                        fontSize = 11.sp,
                        fontWeight = if (selectedIndex == 2) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFF004D40),
                    selectedTextColor = Color(0xFF004D40),
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                    indicatorColor = Color.Transparent
                )
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Preview
// ---------------------------------------------------------------------------
@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MockHomePreview() {
    MockHome()
}
