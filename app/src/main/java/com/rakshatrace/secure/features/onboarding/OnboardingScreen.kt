package com.rakshatrace.secure.features.onboarding

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshatrace.secure.ui.theme.*
import kotlinx.coroutines.launch

import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.ui.graphics.vector.ImageVector

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.os.Build

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> onFinish() }

    val permissions = mutableListOf(
        Manifest.permission.CAMERA,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.READ_SMS
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            add(Manifest.permission.READ_PHONE_NUMBERS)
        }
    }

    val pages = listOf(
        OnboardingPage(
            "Your Digital Shield",
            "Advanced protection designed to help you understand and strengthen your digital security.",
            listOf(Color(0xFF00E5FF), Color(0xFF00B0FF)), // Bright Cyan/Blue
            Icons.Default.Shield
        ),
        OnboardingPage(
            "Detect Digital Risks",
            "Understand device, app, link, QR, and network security with specialized offline scanners.",
            listOf(Color(0xFFFFD600), Color(0xFFFF9100)), // Amber/Orange
            Icons.Default.Radar
        ),
        OnboardingPage(
            "Privacy Stays With You",
            "Core security analysis runs locally on your device. Your data never leaves your phone.",
            listOf(Color(0xFF7C4DFF), Color(0xFFD500F9)), // Purple/Magenta
            Icons.Default.PrivacyTip
        ),
        OnboardingPage(
            "Personal Cyber Analyst",
            "Chat with our intelligent AI to decode scams, analyze phishing links, and get personalized advice.",
            listOf(Color(0xFF00B0FF), Color(0xFF1DE9B6)), // Vivid Blue/Teal (AI branding)
            Icons.Default.AutoAwesome
        ),
        OnboardingPage(
            "Protection Starts Here",
            "Activate your personal digital Raksha and keep your mobile environment safe.",
            listOf(Color(0xFF00C853), Color(0xFF64DD17)), // Green/Lime
            Icons.Default.GppGood
        )
    )

    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            pages[pagerState.currentPage].colors[0].copy(alpha = 0.15f),
                            Color.Transparent
                        ),
                        radius = 1000f
                    )
                )
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { position ->
                OnboardingContent(pages[position])
            }

            OnboardingFooter(
                pageCount = pages.size,
                currentPage = pagerState.currentPage,
                onNext = {
                    if (pagerState.currentPage < pages.size - 1) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        permissionLauncher.launch(permissions.toTypedArray())
                    }
                },
                onSkip = { permissionLauncher.launch(permissions.toTypedArray()) }
            )
        }
    }
}

@Composable
fun OnboardingContent(page: OnboardingPage) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(240.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(page.colors)
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.size(236.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.background
            ) {
                Icon(
                    imageVector = page.icon,
                    contentDescription = null,
                    modifier = Modifier.size(80.dp).padding(16.dp),
                    tint = page.colors[0]
                )
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        Text(
            text = page.title,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = page.description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )
    }
}

@Composable
fun OnboardingFooter(
    pageCount: Int,
    currentPage: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onSkip) {
            Text("SKIP", color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(pageCount) { index ->
                Box(
                    modifier = Modifier
                        .size(if (index == currentPage) 24.dp else 8.dp, 8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (index == currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                )
            }
        }

        Button(
            onClick = onNext,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text(
                if (currentPage == pageCount - 1) "ACTIVATE" else "NEXT",
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

data class OnboardingPage(
    val title: String, 
    val description: String,
    val colors: List<Color>,
    val icon: ImageVector
)
