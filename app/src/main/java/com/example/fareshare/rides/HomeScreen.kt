package com.example.fareshare.rides

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fareshare.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreenWithBottomBar(
    accessToken: String,
    onRideTapped: () -> Unit,
    onCreateRide: () -> Unit
) {

    Scaffold(
        containerColor = Color.Transparent,
//        topBar = {
//            TopAppBar(
//                colors = TopAppBarDefaults.topAppBarColors(
//                    containerColor = Color(0xFF046C8F)
//                ),
//                title = {
//                    Row(verticalAlignment = Alignment.CenterVertically) {
//
//                        Icon(
//                            painter = painterResource(id = R.drawable.user),
//                            contentDescription = "Profile Icon",
//                            tint = Color.White,
//                            modifier = Modifier.size(45.dp)
//                        )
//
//                        Spacer(modifier = Modifier.width(12.dp))
//
//                        Text(
//                            text = "Mirpur, Dhaka",
//                            fontSize = 20.sp,
//                            fontWeight = FontWeight.SemiBold,
//                            color = Color.White
//                        )
//                    }
//                }
//            )
//        }
    ) { padding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {

            Image(
                painter = painterResource(id = R.drawable.gemini),
                contentDescription = "Background",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.10f))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Button(
                    onClick = { onCreateRide() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(115.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF05AB9B)
                    ),
                    elevation = ButtonDefaults.buttonElevation(8.dp)
                ) {

                    Icon(
                        painter = painterResource(id = R.drawable.car_2901),
                        contentDescription = null,
                        modifier = Modifier.size(55.dp),
                        tint = Color.White
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Text(
                        text = "Create Ride",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(30.dp))

                Button(
                    onClick = { onRideTapped() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(115.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF058A9B)
                    ),
                    elevation = ButtonDefaults.buttonElevation(8.dp)
                ) {

                    Icon(
                        painter = painterResource(id = R.drawable.pins_53),
                        contentDescription = null,
                        modifier = Modifier.size(55.dp),
                        tint = Color.White
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Text(
                        text = "Find Ride",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HomePreview() {
    HomeScreenWithBottomBar(
        accessToken = "",
        onRideTapped = {},
        onCreateRide = {}
    )
}