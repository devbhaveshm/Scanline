package com.scanline.app.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scanline.app.ui.theme.BorderCol
import com.scanline.app.ui.theme.Ink
import com.scanline.app.ui.theme.Mono
import com.scanline.app.ui.theme.Muted
import com.scanline.app.ui.theme.OnScan
import com.scanline.app.ui.theme.Panel2
import com.scanline.app.ui.theme.Scan
import com.scanline.app.ui.theme.ScanDim
import com.scanline.app.ui.theme.TextCol
import kotlinx.coroutines.launch

private data class Step(val icon: ImageVector, val title: String, val body: String)

private val steps = listOf(
    Step(
        Icons.Rounded.DocumentScanner,
        "Welcome to Scanline",
        "A private scanner that turns paper into clean PDFs. Everything runs on your phone — nothing is uploaded."
    ),
    Step(
        Icons.Rounded.CenterFocusStrong,
        "Smart Scan any document",
        "Tap the scan area to auto-detect edges, capture multiple pages, and straighten them automatically."
    ),
    Step(
        Icons.Rounded.AutoFixHigh,
        "Make every page pop",
        "Choose a filter — Enhance, Magic Color, Grayscale, or B&W — to clean up and sharpen each scan."
    ),
    Step(
        Icons.Rounded.Share,
        "Save & share in a tap",
        "Convert to PDF, then open it or send it straight to WhatsApp, email, or Drive."
    ),
    Step(
        Icons.Rounded.FolderOpen,
        "Search text & keep everything",
        "Turn on Searchable PDF to pull out text, and find every past scan in your private Library."
    )
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { steps.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == steps.lastIndex

    Column(
        Modifier
            .fillMaxSize()
            .background(Ink)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        // Skip
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Text(
                "Skip",
                color = Muted,
                fontFamily = Mono,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onFinish)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            )
        }

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            OnboardingPage(steps[page])
        }

        // Dots
        Row(
            Modifier.fillMaxWidth().padding(vertical = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(steps.size) { i ->
                val active = i == pagerState.currentPage
                val w by animateDpAsState(if (active) 22.dp else 7.dp, label = "dotW")
                val c by animateColorAsState(if (active) Scan else BorderCol, label = "dotC")
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .height(7.dp)
                        .width(w)
                        .clip(CircleShape)
                        .background(c)
                )
            }
        }

        // Primary button
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(Scan, ScanDim)))
                .clickable {
                    if (isLast) onFinish()
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (isLast) "Get started" else "Next",
                color = OnScan,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun OnboardingPage(step: Step) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .size(132.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(Panel2)
                .border(1.dp, BorderCol, RoundedCornerShape(32.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Scan.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(step.icon, contentDescription = null, tint = Scan, modifier = Modifier.size(44.dp))
            }
        }
        Spacer(Modifier.height(36.dp))
        Text(
            step.title,
            color = TextCol,
            fontWeight = FontWeight.Bold,
            fontSize = 23.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))
        Text(
            step.body,
            color = Muted,
            fontSize = 14.5.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}
