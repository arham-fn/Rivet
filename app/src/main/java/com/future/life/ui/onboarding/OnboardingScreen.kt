package com.future.life.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.future.life.ui.FutureViewModel
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureCheckbox
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.PrimaryButton
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(vm: FutureViewModel) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var understood by remember { mutableStateOf(false) }
    val primaryBlob = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
    val secondaryBlob = MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = primaryBlob,
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.95f, size.height * 0.08f)
            )
            drawCircle(
                color = secondaryBlob,
                radius = size.minDimension * 0.38f,
                center = Offset(size.width * 0.05f, size.height * 0.9f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(36.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("F", style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text("RIVET", style = MaterialTheme.typography.labelMedium, letterSpacing = 3.sp, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.weight(1f))
                if (pagerState.currentPage < 2) {
                    Surface(
                        onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                        shape = CircleShape,
                        color = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Text("Skip", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) { page ->
                when (page) {
                    0 -> PageIntro()
                    1 -> PageFeatures()
                    else -> PagePrivacy(
                        name = name,
                        onNameChange = { name = it },
                        understood = understood,
                        onUnderstoodChange = { understood = it }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { index ->
                    val active = index == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(7.dp)
                            .width(if (active) 26.dp else 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }

            AnimatedContent(
                targetState = pagerState.currentPage,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "onboardingAction"
            ) { page ->
                if (page < 2) {
                    PrimaryButton(
                        text = if (page == 0) "See what's inside" else "Almost there",
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(page + 1) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Column {
                        PrimaryButton(
                            text = "Begin with RIVET",
                            onClick = { vm.completeOnboarding(name) },
                            enabled = understood,
                            icon = Icons.Rounded.Check,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (understood) "You can change everything later in Settings." else "Please confirm you understand the local-only storage above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun PageIntro() {
    Column(Modifier.fillMaxWidth()) {
        Text(
            "A LIFE, WELL KEPT",
            style = MaterialTheme.typography.labelMedium,
            letterSpacing = 3.sp,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.height(14.dp))
        Text(
            "Make room\nfor what\nmatters.",
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 46.sp, lineHeight = 48.sp),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(18.dp))
        Text(
            "RIVET is a calm, private place for your habits, plans, goals and reflections — designed to feel like a favourite notebook, not another feed.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(26.dp))
        FutureCard(containerColor = MaterialTheme.colorScheme.surface) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text(
                    "Small, steady steps. Clear days. A future you can see taking shape.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun PageFeatures() {
    Column(Modifier.fillMaxWidth()) {
        Text(
            "LOCAL-FIRST COMMAND SYSTEM",
            style = MaterialTheme.typography.labelMedium,
            letterSpacing = 2.sp,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.height(12.dp))
        Text("Built for speed. Ready.", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(18.dp))
        FeatureRow(Icons.Rounded.SelfImprovement, "Habits & routines", "Daily protocols with flexible schedules, streaks, skip days and reusable routines.")
        FeatureRow(Icons.Rounded.CalendarMonth, "Planner, tasks & calendar", "Time-block your day, batch tasks, and track events in one local calendar.")
        FeatureRow(Icons.Rounded.TrackChanges, "Goals & telemetry", "Track milestones, custom metrics, and live charts on your device.")
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, body: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.Top) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(46.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(3.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PagePrivacy(name: String, onNameChange: (String) -> Unit, understood: Boolean, onUnderstoodChange: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text(
            "PRIVATE BY DESIGN",
            style = MaterialTheme.typography.labelMedium,
            letterSpacing = 2.sp,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.height(12.dp))
        Text("Yours alone. Truly.", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(10.dp))
        Text(
            "Your data is stored on this phone with no account, no cloud sync, and no analytics. If you add your own Gemini API key, Aliya chat sends your message and some app context (including task titles) to Google.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(18.dp))

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(10.dp))
                    Text("No backup. No recovery.", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "All of your information lives only on this device. If you uninstall RIVET, clear its data, or lose this device, your habits, tasks, notes and history are permanently gone and cannot be restored.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FutureCheckbox(
                        checked = understood,
                        onCheckedChange = onUnderstoodChange,
                        shapeCircle = false,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "I understand my data lives only on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        FutureTextField(
            value = name,
            onValueChange = onNameChange,
            label = "What should we call you? (optional)",
            placeholder = "Your first name or nickname"
        )
    }
}
