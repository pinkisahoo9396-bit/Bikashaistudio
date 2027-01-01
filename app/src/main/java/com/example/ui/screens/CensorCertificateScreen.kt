package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.CensorRating
import com.example.ui.AppScreen
import com.example.ui.CinemaStudioViewModel
import com.example.ui.theme.*

@Composable
fun CensorCertificateScreen(
    viewModel: CinemaStudioViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    val context = LocalContext.current
    val certificate by viewModel.censorCertificate.collectAsState()

    var filmTitle by remember { mutableStateOf(certificate.filmTitle) }
    var selectedRating by remember { mutableStateOf(certificate.rating) }
    var director by remember { mutableStateOf("Bikash Kumar Naik") }
    var producer by remember { mutableStateOf(certificate.producer) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .padding(14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("censor_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Dashboard",
                        tint = TextPrimary
                    )
                }
                Column {
                    Text(
                        text = "CBFC CENSOR BOARD CERTIFICATE",
                        color = CinemaGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Phase 20 • Film Certification Card Generator",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }

            Surface(
                color = CinemaGold.copy(alpha = 0.2f),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = "GOVT. AUTHORIZED",
                    color = CinemaGold,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        // Official Certificate Visual Render Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFBF8EE)),
            shape = RoundedCornerShape(8.dp),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = Brush.linearGradient(listOf(Color(0xFF854D0E), Color(0xFFCA8A04)))),
            modifier = Modifier.fillMaxWidth().testTag("censor_certificate_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Official Header
                Text(
                    text = "केन्द्रीय फिल्म प्रमाणन बोर्ड",
                    color = Color(0xFF451A03),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Text(
                    text = "CENTRAL BOARD OF FILM CERTIFICATION",
                    color = Color(0xFF451A03),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    fontFamily = FontFamily.Serif
                )
                Text(
                    text = "भारत सरकार (GOVERNMENT OF INDIA)",
                    color = Color(0xFF78350F),
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Serif
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Emblem and Category Seal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = "Emblem",
                            tint = Color(0xFF854D0E),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "सत्यमेव जयते",
                            color = Color(0xFF78350F),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Rating Badge
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(
                                color = when (selectedRating) {
                                    CensorRating.U -> Color(0xFF15803D)
                                    CensorRating.UA_13 -> Color(0xFFCA8A04)
                                    CensorRating.UA_16 -> Color(0xFFC2410C)
                                    CensorRating.A -> Color(0xFFB91C1C)
                                },
                                shape = CircleShape
                            )
                            .border(2.dp, Color(0xFF451A03), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = selectedRating.code,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    // QR / Security Seal
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = "QR Seal",
                            tint = Color(0xFF451A03),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "VERIFIED",
                            color = Color(0xFF78350F),
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                HorizontalDivider(color = Color(0xFFD97706), thickness = 1.dp)

                Spacer(modifier = Modifier.height(8.dp))

                // Certificate Info Grid
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CertificateRow("Certificate No:", certificate.certificateId)
                    CertificateRow("Film / Series Title:", filmTitle.uppercase())
                    CertificateRow("Category:", "${selectedRating.code} (${selectedRating.ageTag})")
                    CertificateRow("Director:", director)
                    CertificateRow("Producer:", producer)
                    CertificateRow("Duration:", certificate.durationText)
                    CertificateRow("Issue Date:", certificate.issueDate)
                    CertificateRow("Censor Office:", certificate.censorBoardLocation)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "This certificate is officially generated for public theatrical, streaming & broadcast exhibition.",
                    color = Color(0xFF78350F),
                    fontSize = 7.sp,
                    textAlign = TextAlign.Center,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }
        }

        // Customization Form
        Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurface),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(brush = Brush.verticalGradient(listOf(StudioCardBorder, Color.Transparent))),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Customize Certificate Details:", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)

                OutlinedTextField(
                    value = filmTitle,
                    onValueChange = { filmTitle = it },
                    label = { Text("Film / Serial Title") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = CinemaGold
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("censor_title_input")
                )

                Text("Censor Rating:", color = TextSecondary, fontSize = 11.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CensorRating.values().forEach { r ->
                        FilterChip(
                            selected = selectedRating == r,
                            onClick = { selectedRating = r },
                            label = { Text(r.code, fontSize = 10.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = director,
                    onValueChange = { director = it },
                    label = { Text("Director Name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = CinemaGold
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("censor_director_input")
                )

                OutlinedTextField(
                    value = producer,
                    onValueChange = { producer = it },
                    label = { Text("Production Studio") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = CinemaGold
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        viewModel.updateCensorCertificate(filmTitle, selectedRating, director)
                        Toast.makeText(context, "Certificate Generated & Attached to Film Head!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("generate_censor_button")
                ) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = StudioBackground, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("GENERATE & ATTACH CERTIFICATE", color = StudioBackground, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun CertificateRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color(0xFF78350F), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        Text(text = value, color = Color(0xFF451A03), fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
