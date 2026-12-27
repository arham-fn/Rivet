package com.future.life.ui.aliya

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.future.life.domain.AliyaEmotion
import com.future.life.domain.AliyaFace
import com.future.life.ui.theme.LocalFutureReducedMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

private const val C_STR = "#46f0ad"
private val LED_CYAN = Color(0xFF46F0AD)
private val LED_DARK = Color(0xFF0D5C43)
private val LED_DEEP = Color(0xFF062B20)
private val LED_HI = Color(0xFFEAFFF6)
private val FX_PINK = Color(0xFFF27A9B)
private val FX_RED = Color(0xFFF0606A)
private val FX_YEL = Color(0xFFF2CF7A)
private val FX_BLUE = Color(0xFF8CC4F5)
private val FX_GREY = Color(0xFF8D9BB0)
private val FX_GLOOM = Color(0xFF5566B8)
private val FX_FIRE = Color(0xFFF79A4A)

private val TOP_A = Color(0xFF394756)
private val TOP_B = Color(0xFF202A35)
private val FRONT_A = Color(0xFF283340)
private val FRONT_B = Color(0xFF141B24)
private val SIDE_A = Color(0xFF1B242E)
private val SIDE_B = Color(0xFF0C1117)
private val STEEL_A = Color(0xFF9FB0BE)
private val STEEL_B = Color(0xFF394754)
private val DARK_A = Color(0xFF2D3844)
private val DARK_B = Color(0xFF0E1319)
private val GLASS_A = Color(0xFF0A141C)
private val GLASS_B = Color(0xFF03070A)
private val GOLD_A = Color(0xFF12D9E8)
private val GOLD_B = Color(0xFF0E6B78)
private val LENS_A = Color(0xFF0A1A22)
private val LENS_B = Color(0xFF020608)
private val SCREW_DARK = Color(0xFF121A22)
private val SCREW_HI = Color(0xFF6B8092)
private val SEAM = Color(0xFF12D9E8)

private data class MoodDef(
    val e: String = "open",
    val mouth: String = "flat",
    val fx: String = "",
    val hr: Float = 0f,
    val hy: Float = 0f,
    val an: Float = 0f,
    val g: Float = 0.8f,
    val motion: String = "none",
    val blinkMs: Float = 3800f
)

private fun moodDef(emotion: AliyaEmotion): MoodDef = when (emotion) {
    AliyaEmotion.NEUTRAL -> MoodDef()
    AliyaEmotion.HAPPY -> MoodDef(e = "arc", mouth = "smile", fx = "blush", hr = 3f, an = 8f, motion = "bob")
    AliyaEmotion.PROUD -> MoodDef(e = "arc", mouth = "grin", fx = "sparkle", hy = -14f, g = 1f)
    AliyaEmotion.SMUG -> MoodDef(e = "half", mouth = "smirk", fx = "glint", hr = -8f, an = -10f)
    AliyaEmotion.ANNOYED -> MoodDef(e = "flat", mouth = "frown", fx = "vein", hy = 6f, an = -18f)
    AliyaEmotion.IRRITATED -> MoodDef(e = "angry", mouth = "teeth", fx = "vein vein2 steam", an = -28f, g = 1f, motion = "twitch")
    AliyaEmotion.FLUSTERED -> MoodDef(e = "squeeze", mouth = "wavy", fx = "blush sweat sweat2", hr = 8f, an = 14f, motion = "jitter")
    AliyaEmotion.EMBARRASSED -> MoodDef(e = "down", mouth = "wavy", fx = "blush bigblush", hy = 13f, hr = -7f, an = -30f)
    AliyaEmotion.SUSPICIOUS -> MoodDef(e = "half|flat", mouth = "flat", fx = "dots", hr = 7f, motion = "scan")
    AliyaEmotion.DISAPPOINTED -> MoodDef(e = "sad", mouth = "frown", fx = "gloom", hy = 16f, an = -40f, g = 0.45f)
    AliyaEmotion.POUTING -> MoodDef(e = "side", mouth = "pout", fx = "blush puff", hr = 11f, an = -12f)
    AliyaEmotion.SLEEPY -> MoodDef(e = "closed", mouth = "o", fx = "zzz", hr = 10f, hy = 16f, an = -55f, g = 0.4f, motion = "nodoff")
    AliyaEmotion.BORED -> MoodDef(e = "half", mouth = "flat", fx = "dots", hr = -10f, hy = 8f, an = -22f, g = 0.55f)
    AliyaEmotion.CURIOUS -> MoodDef(e = "wide", mouth = "o", fx = "question", hr = 13f, an = 25f)
    AliyaEmotion.CONFUSED -> MoodDef(e = "spiral", mouth = "wavy", fx = "question question2", hr = -13f, an = 35f)
    AliyaEmotion.EXCITED -> MoodDef(e = "star", mouth = "grin", fx = "sparkle exclaim", hy = -9f, an = 22f, g = 1f, motion = "bounce")
    AliyaEmotion.RELIEVED -> MoodDef(e = "arc", mouth = "o", fx = "sigh sweat", hy = 7f, motion = "sigh")
    AliyaEmotion.WORRIED -> MoodDef(e = "shiny", mouth = "wavy", fx = "sweat gloom", hy = 8f, hr = 5f, an = -25f, motion = "tremble")
    AliyaEmotion.GENTLE -> MoodDef(e = "soft", mouth = "smile", hr = 7f, an = 5f, g = 0.65f)
    AliyaEmotion.MISCHIEVOUS -> MoodDef(e = "open|wink", mouth = "cat", fx = "horns", hr = -11f, an = 18f, motion = "sway")
    AliyaEmotion.FOCUSED -> MoodDef(e = "target", mouth = "flat", fx = "scanline", g = 1f, blinkMs = 7000f)
    AliyaEmotion.DETERMINED -> MoodDef(e = "angry", mouth = "smirk", fx = "fire", hy = -6f, an = 12f, g = 1f)
    AliyaEmotion.PLAYFULLY_AFFECTIONATE -> MoodDef(e = "heart|wink", mouth = "cat", fx = "blush hearts", hr = 12f, an = 16f, motion = "sway")
    AliyaEmotion.QUIETLY_SATISFIED -> MoodDef(e = "closed", mouth = "cat", fx = "blush note", hr = 4f, an = -4f, g = 0.65f)
}

/**
 * Native Jetpack Compose Canvas port of aliya_rig.js & aliya_motion_reference.js.
 * One Aliya. One consistent industrial robot design. All 24 moods.
 */
@Composable
fun AliyaAvatar(
    emotion: AliyaEmotion,
    @Suppress("UNUSED_PARAMETER") face: AliyaFace = AliyaFace.ORIGINAL,
    @Suppress("UNUSED_PARAMETER") accent: Color = LED_CYAN,
    @Suppress("UNUSED_PARAMETER") casing: Color = Color.Unspecified,
    @Suppress("UNUSED_PARAMETER") visor: Color = Color.Unspecified,
    @Suppress("UNUSED_PARAMETER") border: Color = Color.Unspecified,
    @Suppress("UNUSED_PARAMETER") alertColor: Color = FX_RED,
    size: Dp = 64.dp,
    animateIdle: Boolean = true,
    talking: Boolean = false,
    speed: Float = 1f,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalFutureReducedMotion.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var active by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) active = true
            else if (event == Lifecycle.Event.ON_PAUSE) active = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val currentEmotion by rememberUpdatedState(emotion)
    var simTimeMs by remember { mutableFloatStateOf(700f) }
    var shownEmotion by remember { mutableStateOf(emotion) }
    var switchAt by remember { mutableFloatStateOf(-999f) }
    var curHr by remember { mutableFloatStateOf(moodDef(emotion).hr) }
    var curHy by remember { mutableFloatStateOf(moodDef(emotion).hy) }
    var curAn by remember { mutableFloatStateOf(moodDef(emotion).an) }
    var curG by remember { mutableFloatStateOf(moodDef(emotion).g) }

    var nextBlink by remember { mutableFloatStateOf(1800f) }
    var blinkAt by remember { mutableFloatStateOf(-999f) }
    var nextDoubleBlink by remember { mutableStateOf(false) }
    var nextGaze by remember { mutableFloatStateOf(1400f) }
    var gazeX by remember { mutableFloatStateOf(0f) }
    var gazeY by remember { mutableFloatStateOf(0f) }
    var lastFrameNanos by remember { mutableLongStateOf(0L) }

    LaunchedEffect(emotion) {
        if (emotion != shownEmotion) {
            switchAt = simTimeMs
            if (reducedMotion || !animateIdle) {
                shownEmotion = emotion
                switchAt = -999f
                val goal = moodDef(emotion)
                curHr = goal.hr; curHy = goal.hy; curAn = goal.an; curG = goal.g
            }
        }
    }

    LaunchedEffect(active, animateIdle, reducedMotion, speed) {
        if (!active || !animateIdle || reducedMotion) return@LaunchedEffect
        val rng = Random(42)
        lastFrameNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val rawDt = if (lastFrameNanos == 0L) 16f else (nanos - lastFrameNanos) / 1_000_000f
                lastFrameNanos = nanos
                val dt = rawDt.coerceIn(0f, 50f) * speed
                simTimeMs += dt

                // Switch to the latest requested emotion cleanly mid-blink
                if (switchAt >= 0f && simTimeMs - switchAt >= 100f) {
                    shownEmotion = currentEmotion
                    if (simTimeMs - switchAt >= 220f) {
                        switchAt = -999f
                    }
                } else if (switchAt < 0f && shownEmotion != currentEmotion) {
                    switchAt = simTimeMs
                }

                val goal = moodDef(shownEmotion)
                val k = 1f - exp(-dt / 120f)
                curHr += (goal.hr - curHr) * k
                curHy += (goal.hy - curHy) * k
                curAn += (goal.an - curAn) * k
                curG += (goal.g - curG) * k

                if (simTimeMs > nextBlink) {
                    blinkAt = simTimeMs
                    if (nextDoubleBlink) {
                        nextDoubleBlink = false
                        nextBlink = simTimeMs + 220f
                    } else {
                        nextDoubleBlink = rng.nextFloat() < 0.22f
                        nextBlink = simTimeMs + goal.blinkMs * (0.55f + rng.nextFloat() * 0.7f)
                    }
                }
                if (simTimeMs > nextGaze) {
                    if (rng.nextFloat() < 0.55f) {
                        gazeX = 0f; gazeY = 0f
                    } else {
                        gazeX = rng.nextFloat() * 14f - 7f
                        gazeY = rng.nextFloat() * 8f - 4f
                    }
                    nextGaze = simTimeMs + 1100f + rng.nextFloat() * 2200f
                }
            }
        }
    }

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    } else Modifier

    val smallMode = size < 64.dp

    Canvas(
        modifier = modifier
            .size(size)
            .then(clickMod)
    ) {
        val T = simTimeMs
        val goal = moodDef(shownEmotion)
        val q = (T - blinkAt) / 170f
        val w = (T - switchAt) / 220f
        val shut = if (!reducedMotion && switchAt >= 0f && w in 0f..1f) sin(w * PI).toFloat() else 0f
        val blink = if (!reducedMotion && q in 0f..1f) sin(q * PI).toFloat() else 0f

        var breath = if (!reducedMotion) sin(T / 520f) * 5.5f else 0f
        var dy = if (!reducedMotion) sin(T / 520f) * 6.5f else 0f
        var dr = if (!reducedMotion) sin(T / 1100f) * 4.5f else 0f
        var ant = if (!reducedMotion) sin(T / 480f) * 10f else 0f
        var gx = if (!reducedMotion) gazeX * 1.4f + sin(T / 1400f) * 4f else 0f
        var gy = if (!reducedMotion) gazeY * 1.2f else 0f
        val talkAmp = if (talking && !reducedMotion) abs(sin(T / 90f)) * 11f else 0f

        if (!reducedMotion && animateIdle) {
            when (goal.motion) {
                "bob" -> dy += sin(T / 250f) * 4f
                "bounce" -> { dy -= abs(sin(T / 170f)) * 11f; ant += sin(T / 90f) * 9f }
                "jitter" -> { gx += sin(T / 110f) * 5f; dr += sin(T / 140f) * 2f; ant += sin(T / 60f) * 6f }
                "twitch" -> if (T % 1400f < 220f) { ant += sin(T / 18f) * 14f; dr += sin(T / 25f) * 2f }
                "eyeroll" -> {
                    val u = (T % 3600f) / 900f
                    if (u < 1f) { gx += -sin(u * 6.28f) * 16f; gy += -sin(u * 3.14f) * 20f }
                }
                "scan" -> gx += sin(T / 520f) * 11f
                "nodoff" -> {
                    val u = (T % 4200f) / 4200f
                    dy += if (u < 0.85f) u * 16f else (1f - u) * 90f
                    dr += u * 4f
                }
                "sigh" -> {
                    val u = sin(T / 1100f)
                    breath += u * 7f; dy += u * 4f
                }
                "tremble" -> { dr += sin(T / 55f) * 0.7f; gx += sin(T / 300f) * 4f }
                "sway" -> { dr += sin(T / 480f) * 5f; ant += sin(T / 300f) * 10f }
            }
        }

        // Exact framing rule from spec:
        // >= 64dp -> viewBox 20 4 360 376 (head + shoulders)
        // < 64dp  -> viewBox 30 4 340 300 (head only)
        val vbX = if (smallMode) 30f else 20f
        val vbY = 4f
        val vbW = if (smallMode) 340f else 360f
        val vbH = if (smallMode) 300f else 376f
        val s = minOf(this.size.width / vbW, this.size.height / vbH)
        val offX = (this.size.width - vbW * s) / 2f - vbX * s
        val offY = (this.size.height - vbH * s) / 2f - vbY * s

        val topBrush = Brush.verticalGradient(listOf(TOP_A, TOP_B), 60f, 320f)
        val frontBrush = Brush.verticalGradient(listOf(FRONT_A, FRONT_B), 90f, 450f)
        val sideBrush = Brush.verticalGradient(listOf(SIDE_A, SIDE_B), 100f, 450f)
        val steelBrush = Brush.linearGradient(listOf(STEEL_A, STEEL_B), Offset(80f, 100f), Offset(320f, 360f))
        val darkBrush = Brush.horizontalGradient(listOf(DARK_A, DARK_B), 100f, 300f)
        val glassBrush = Brush.verticalGradient(listOf(GLASS_A, GLASS_B), 114f, 242f)
        val goldBrush = Brush.radialGradient(listOf(GOLD_A, GOLD_B))
        val lensBrush = Brush.radialGradient(listOf(LENS_A, LENS_B))

        val hy = curHy + dy
        val hr = curHr + dr
        val open = 1f - shut
        val turn = if (!reducedMotion) sin(T / 2300f) * 3f + gx * 0.35f else 0f
        val glowPulse = if (!reducedMotion) (0.72f + 0.28f * sin(T / 700f)) * (0.55f + 0.45f * curG) else 0.8f

        withTransform({
            translate(left = offX, top = offY)
            scale(scaleX = s, scaleY = s, pivot = Offset.Zero)
        }) {
            // Soft ambient halo behind Aliya
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LED_CYAN.copy(alpha = 0.22f * glowPulse),
                        LED_CYAN.copy(alpha = 0.08f * glowPulse),
                        Color.Transparent
                    ),
                    center = Offset(200f, 178f),
                    radius = 190f
                ),
                radius = 190f,
                center = Offset(200f, 178f)
            )

            if (!smallMode) {
                // Body & Shoulders (head+shoulders framing)
                translate(top = breath) {
                    drawArm(side = -1, frontBrush, sideBrush, topBrush, steelBrush, goldBrush, darkBrush)
                    drawArm(side = 1, frontBrush, sideBrush, topBrush, steelBrush, goldBrush, darkBrush)
                    // Torso main block
                    drawPoly(listOf(112f to 324f, 148f to 302f, 252f to 302f, 288f to 324f, 264f to 422f, 136f to 422f), frontBrush)
                    drawPoly(listOf(112f to 324f, 148f to 302f, 160f to 348f, 136f to 422f), topBrush)
                    drawPoly(listOf(288f to 324f, 252f to 302f, 240f to 348f, 264f to 422f), sideBrush)
                    drawPoly(listOf(148f to 302f, 252f to 302f, 236f to 320f, 164f to 320f), darkBrush)
                    drawPoly(listOf(162f to 326f, 238f to 326f, 254f to 350f, 244f to 408f, 156f to 408f, 146f to 350f), sideBrush)
                    drawPoly(listOf(166f to 330f, 234f to 330f, 248f to 352f, 239f to 402f, 161f to 402f, 152f to 352f), frontBrush)
                    // Chest core LED with pulsing radial glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(LED_CYAN.copy(alpha = 0.42f * glowPulse), Color.Transparent),
                            center = Offset(200f, 366f),
                            radius = 42f
                        ),
                        radius = 42f,
                        center = Offset(200f, 366f)
                    )
                    drawCircle(steelBrush, 29f, Offset(200f, 366f))
                    drawCircle(Color(0xFF10181A), 22f, Offset(200f, 366f))
                    drawCircle(LED_CYAN.copy(alpha = 0.3f * glowPulse), 16f, Offset(200f, 366f))
                    drawCircle(LED_CYAN.copy(alpha = 0.65f + 0.35f * glowPulse), 10f, Offset(200f, 366f))
                    drawCircle(LED_HI, 3.5f, Offset(196f, 361f))
                }
                // Neck
                drawRoundRect(darkBrush, Offset(174f, 250f), Size(52f, 58f), CornerRadius(8f))
                drawLine(Color(0xFF0B0F12), Offset(174f, 280f), Offset(226f, 280f), 4f)
                drawLine(Color(0xFF0B0F12), Offset(174f, 292f), Offset(226f, 292f), 4f)
            }

            // Head group
            withTransform({
                translate(top = hy * 0.8f)
                rotate(degrees = hr * 0.8f, pivot = Offset(200f, 280f))
            }) {
                // Antenna with glowing tip
                withTransform({
                    rotate(degrees = curAn + ant, pivot = Offset(122f, 76f))
                }) {
                    drawLine(Color(0xFF8B98A1), Offset(122f, 80f), Offset(106f, 34f), 5f, StrokeCap.Round)
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(LED_CYAN.copy(alpha = 0.55f * glowPulse), Color.Transparent),
                            center = Offset(106f, 32f),
                            radius = 24f
                        ),
                        radius = 24f,
                        center = Offset(106f, 32f)
                    )
                    drawCircle(steelBrush, 10f, Offset(106f, 32f))
                    drawCircle(LED_CYAN.copy(alpha = 0.55f + 0.45f * glowPulse), 5.5f, Offset(106f, 32f))
                    drawCircle(LED_HI, 2f, Offset(104.5f, 30.5f))
                }

                // Back/side panels parallax
                translate(left = -turn * 0.6f) {
                    // Acoustic side ear pods with pulsing cyan LED strip
                    drawPoly(listOf(44f to 132f, 70f to 116f, 70f to 238f, 44f to 220f), sideBrush)
                    drawLine(LED_CYAN.copy(alpha = 0.25f * glowPulse), Offset(54f, 148f), Offset(54f, 206f), 9f, StrokeCap.Round)
                    drawLine(LED_CYAN.copy(alpha = 0.65f + 0.35f * glowPulse), Offset(54f, 150f), Offset(54f, 204f), 3.5f, StrokeCap.Round)
                    drawPoly(listOf(356f to 132f, 330f to 116f, 330f to 238f, 356f to 220f), sideBrush)
                    drawLine(LED_CYAN.copy(alpha = 0.25f * glowPulse), Offset(346f, 148f), Offset(346f, 206f), 9f, StrokeCap.Round)
                    drawLine(LED_CYAN.copy(alpha = 0.65f + 0.35f * glowPulse), Offset(346f, 150f), Offset(346f, 204f), 3.5f, StrokeCap.Round)
                    // Top brushed-steel crown
                    drawPoly(listOf(108f to 90f, 132f to 62f, 268f to 62f, 292f to 90f), topBrush)
                    drawPoly(listOf(70f to 118f, 90f to 90f, 132f to 62f, 108f to 90f), TOP_A)
                    drawPoly(listOf(330f to 118f, 310f to 90f, 268f to 62f, 292f to 90f), TOP_B)
                    // Illuminated crown vent bar
                    drawRoundRect(Color(0xFF0B1117), Offset(164f, 70f), Size(72f, 12f), CornerRadius(6f))
                    drawLine(LED_CYAN.copy(alpha = 0.22f * glowPulse), Offset(172f, 76f), Offset(228f, 76f), 8f, StrokeCap.Round)
                    drawLine(LED_CYAN.copy(alpha = 0.6f + 0.4f * glowPulse), Offset(174f, 76f), Offset(226f, 76f), 3f, StrokeCap.Round)
                }

                // Under-chin bevel
                drawPoly(listOf(70f to 236f, 104f to 268f, 296f to 268f, 330f to 236f, 330f to 248f, 296f to 280f, 104f to 280f, 70f to 248f), sideBrush)
                // Main graphite chassis shell
                val shell = listOf(70f to 118f, 108f to 90f, 292f to 90f, 330f to 118f, 330f to 236f, 296f to 268f, 104f to 268f, 70f to 236f)
                drawPoly(shell, frontBrush)
                drawLine(Color(0xFF5A7185), Offset(71f, 119f), Offset(108f, 91f), 2.5f)
                drawLine(Color(0xFF5A7185), Offset(108f, 91f), Offset(292f, 91f), 2.5f)
                drawLine(Color(0xFF5A7185), Offset(292f, 91f), Offset(329f, 119f), 2.5f)

                // Front OLED display faceplate parallax
                translate(left = turn) {
                    // Precision steel bezel with cyan edge highlight
                    drawPoly(listOf(86f to 126f, 114f to 104f, 286f to 104f, 314f to 126f, 314f to 230f, 288f to 252f, 112f to 252f, 86f to 230f), steelBrush)
                    // Deep curved OLED display screen
                    val plate = listOf(94f to 132f, 118f to 112f, 282f to 112f, 306f to 132f, 306f to 224f, 284f to 244f, 116f to 244f, 94f to 224f)
                    drawPoly(plate, glassBrush)
                    drawPolyStroke(plate, Color(0xFF0A1218), 6f)
                    drawPolyStroke(plate, LED_CYAN.copy(alpha = 0.25f + 0.3f * glowPulse), 2.5f)

                    // Steel lens rings with glowing eye halos
                    for (ex in listOf(152f, 248f)) {
                        drawCircle(steelBrush, 44f, Offset(ex, 170f))
                        drawCircle(lensBrush, 39f, Offset(ex, 170f))
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(
                                    LED_CYAN.copy(alpha = 0.36f * glowPulse),
                                    LED_CYAN.copy(alpha = 0.10f * glowPulse),
                                    Color.Transparent
                                ),
                                center = Offset(ex + gx * 0.4f, 170f + gy * 0.4f),
                                radius = 48f
                            ),
                            radius = 48f,
                            center = Offset(ex + gx * 0.4f, 170f + gy * 0.4f)
                        )
                        drawCircle(Color.Black, 39f, Offset(ex, 170f), style = Stroke(3f))
                    }

                    // Eyes
                    val names = goal.e.split("|")
                    val leftEye = names[0]
                    val rightEye = if (names.size > 1) names[1] else names[0]
                    val blinkable = setOf("open", "wide", "shiny", "side", "down")
                    val lSq = max(0.05f, if (leftEye in blinkable) open * (1f - blink * 0.93f) else open)
                    val rSq = max(0.05f, if (rightEye in blinkable) open * (1f - blink * 0.93f) else open)

                    withTransform({
                        translate(152f + gx * 0.6f, 170f + gy * 0.6f)
                        scale(1f, lSq, Offset.Zero)
                    }) { drawEyeSymbol(leftEye, -1) }

                    withTransform({
                        translate(248f + gx * 0.6f, 170f + gy * 0.6f)
                        scale(1f, rSq, Offset.Zero)
                    }) { drawEyeSymbol(rightEye, 1) }

                    // Mouth
                    withTransform({
                        translate(200f, 224f)
                        scale(0.62f, 0.62f, Offset.Zero)
                        translate(-200f, -270f)
                    }) {
                        if (talkAmp > 2f) {
                            drawRoundRect(LED_DARK, Offset(182f, 272f - talkAmp), Size(36f, talkAmp * 2f), CornerRadius(4f))
                            drawRoundRect(LED_CYAN, Offset(182f, 272f - talkAmp), Size(36f, talkAmp * 2f), CornerRadius(4f), style = Stroke(5f))
                        } else {
                            drawMouthSymbol(goal.mouth)
                        }
                    }

                    // Mood FX (simplified off below 64dp)
                    if (!smallMode && goal.fx.isNotEmpty()) {
                        withTransform({
                            translate(200f, 178f)
                            scale(0.76f, 0.76f, Offset.Zero)
                            translate(-200f, -200f)
                        }) {
                            goal.fx.split(" ").filter { it.isNotEmpty() }.forEach { fxName ->
                                drawFx(fxName, T)
                            }
                        }
                    }

                    // Glass sheen
                    drawPoly(listOf(102f to 136f, 122f to 118f, 200f to 118f, 120f to 206f, 102f to 206f), Color.White.copy(alpha = 0.07f))
                    // Chin vent
                    drawPoly(listOf(166f to 252f, 234f to 252f, 224f to 286f, 176f to 286f), topBrush)
                    drawPoly(listOf(176f to 286f, 224f to 286f, 218f to 297f, 182f to 297f), sideBrush)
                    drawLine(SEAM, Offset(186f, 266f), Offset(214f, 266f), 3f)
                    drawLine(SEAM, Offset(189f, 275f), Offset(211f, 275f), 3f)
                }

                // Corner screws
                for (sx in listOf(82f, 318f)) {
                    drawScrew(sx, 124f); drawScrew(sx, 232f)
                }
                for (sx in listOf(108f, 292f)) {
                    drawScrew(sx, 99f); drawScrew(sx, 260f)
                }
            }
        }
    }
}

private fun DrawScope.drawArm(
    side: Int,
    front: Brush,
    sideBrush: Brush,
    top: Brush,
    steel: Brush,
    gold: Brush,
    dark: Brush
) {
    fun mx(x: Float) = if (side < 0) x else 400f - x
    drawLine(dark, Offset(mx(96f), 350f), Offset(mx(64f), 418f), 34f, StrokeCap.Round)
    drawLine(if (side < 0) Color(0xFFF4702C) else Color(0xFFC23A2C), Offset(mx(90f), 356f), Offset(mx(70f), 400f), 24f, StrokeCap.Round)
    // Shoulder ball joint
    drawCircle(Color.Black.copy(alpha = 0.3f), 35f, Offset(mx(96f), 345f))
    drawCircle(steel, 33f, Offset(mx(96f), 342f))
    drawCircle(gold, 22f, Offset(mx(96f), 342f))
    drawCircle(dark, 12f, Offset(mx(96f), 342f))
    drawScrew(mx(96f), 342f, 7f)
}

private fun DrawScope.drawScrew(x: Float, y: Float, r: Float = 4f) {
    drawCircle(SCREW_DARK, r, Offset(x, y))
    drawCircle(SCREW_HI, r * 0.6f, Offset(x - 0.8f, y - 0.8f))
    drawLine(SCREW_DARK, Offset(x - r * 0.5f, y), Offset(x + r * 0.5f, y), 1.2f)
}

private fun DrawScope.drawPoly(pts: List<Pair<Float, Float>>, brush: Brush) {
    val p = Path().apply {
        moveTo(pts[0].first, pts[0].second)
        for (i in 1 until pts.size) lineTo(pts[i].first, pts[i].second)
        close()
    }
    drawPath(p, brush)
}

private fun DrawScope.drawPoly(pts: List<Pair<Float, Float>>, color: Color) {
    val p = Path().apply {
        moveTo(pts[0].first, pts[0].second)
        for (i in 1 until pts.size) lineTo(pts[i].first, pts[i].second)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawPolyStroke(pts: List<Pair<Float, Float>>, color: Color, width: Float) {
    val p = Path().apply {
        moveTo(pts[0].first, pts[0].second)
        for (i in 1 until pts.size) lineTo(pts[i].first, pts[i].second)
        close()
    }
    drawPath(p, color, style = Stroke(width, join = StrokeJoin.Round))
}

private fun DrawScope.drawStar(cx: Float, cy: Float, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(cx, cy - r)
        quadraticTo(cx, cy, cx + r, cy)
        quadraticTo(cx, cy, cx, cy + r)
        quadraticTo(cx, cy, cx - r, cy)
        quadraticTo(cx, cy, cx, cy - r)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawHeart(cx: Float, cy: Float, s: Float, color: Color) {
    withTransform({
        translate(cx, cy)
        scale(s, s, Offset.Zero)
    }) {
        val p = Path().apply {
            moveTo(0f, 18f)
            cubicTo(-30f, -2f, -18f, -26f, 0f, -10f)
            cubicTo(18f, -26f, 30f, -2f, 0f, 18f)
            close()
        }
        drawPath(p, color)
    }
}

private fun DrawScope.drawEyeSymbol(name: String, side: Int) {
    when (name) {
        "open" -> {
            drawCircle(LED_DARK, 32f, Offset.Zero)
            drawCircle(LED_CYAN, 32f, Offset.Zero, style = Stroke(6f))
            drawCircle(LED_CYAN, 19f, Offset.Zero)
            drawCircle(LED_DEEP, 10f, Offset.Zero)
            drawCircle(LED_HI, 7f, Offset(9f, -10f))
            drawCircle(LED_HI, 3f, Offset(-8f, 9f))
        }
        "wide" -> {
            drawCircle(LED_CYAN, 30f, Offset.Zero)
            drawCircle(LED_DEEP, 17f, Offset.Zero)
            drawCircle(Color.White, 8f, Offset(8f, -9f))
        }
        "arc" -> {
            val p = Path().apply { moveTo(-25f, 9f); quadraticTo(0f, -27f, 25f, 9f) }
            drawPath(p, LED_CYAN, style = Stroke(11f, cap = StrokeCap.Round))
        }
        "soft" -> {
            val p1 = Path().apply { moveTo(-24f, 3f); quadraticTo(0f, -15f, 24f, 3f) }
            val p2 = Path().apply { moveTo(-14f, 14f); quadraticTo(0f, 22f, 14f, 14f) }
            drawPath(p1, LED_CYAN, style = Stroke(9f, cap = StrokeCap.Round))
            drawPath(p2, LED_CYAN, style = Stroke(4f, cap = StrokeCap.Round))
        }
        "closed" -> {
            val p = Path().apply { moveTo(-25f, -2f); quadraticTo(0f, 18f, 25f, -2f) }
            drawPath(p, LED_CYAN, style = Stroke(9f, cap = StrokeCap.Round))
        }
        "flat" -> drawRoundRect(LED_CYAN, Offset(-24f, -4f), Size(48f, 14f), CornerRadius(9f))
        "half" -> {
            drawRoundRect(LED_CYAN, Offset(-24f, 0f), Size(48f, 24f), CornerRadius(9f))
            drawLine(LED_CYAN, Offset(-28f, -1f), Offset(28f, -1f), 6f, StrokeCap.Round)
            drawCircle(Color.White, 5f, Offset(9f, 11f))
        }
        "angry" -> {
            val ly = if (side < 0) -22f else -2f
            val ry = if (side < 0) -2f else -22f
            val p = Path().apply { moveTo(-25f, ly); lineTo(25f, ry); lineTo(25f, 18f); quadraticTo(0f, 30f, -25f, 18f); close() }
            drawPath(p, LED_CYAN)
        }
        "sad" -> {
            val ly = if (side < 0) -2f else -18f
            val ry = if (side < 0) -18f else -2f
            val p = Path().apply { moveTo(-25f, ly); lineTo(25f, ry); lineTo(25f, 16f); quadraticTo(0f, 28f, -25f, 16f); close() }
            drawPath(p, LED_CYAN)
        }
        "squeeze" -> {
            val p = Path().apply {
                if (side < 0) { moveTo(-18f, -20f); lineTo(18f, 0f); lineTo(-18f, 20f) }
                else { moveTo(18f, -20f); lineTo(-18f, 0f); lineTo(18f, 20f) }
            }
            drawPath(p, LED_CYAN, style = Stroke(10f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        "down" -> {
            drawRoundRect(LED_CYAN, Offset(-24f, -10f), Size(48f, 32f), CornerRadius(9f))
            drawCircle(LED_DEEP, 9f, Offset(0f, 11f))
        }
        "side" -> {
            drawRoundRect(LED_CYAN, Offset(-24f, -22f), Size(48f, 44f), CornerRadius(9f))
            drawCircle(LED_DEEP, 10f, Offset(13f, 0f))
        }
        "shiny" -> {
            drawCircle(LED_CYAN, 29f, Offset.Zero)
            drawCircle(Color.White, 10f, Offset(9f, -10f))
            drawCircle(Color.White, 7f, Offset(-10f, 8f))
            drawCircle(Color.White, 3f, Offset(8f, 14f))
        }
        "spiral" -> {
            val p = Path().apply {
                moveTo(0f, 0f)
                quadraticTo(7f, -7f, 10f, 2f)
                quadraticTo(11f, 15f, -3f, 15f)
                quadraticTo(-21f, 12f, -18f, -5f)
                quadraticTo(-11f, -25f, 9f, -22f)
                quadraticTo(31f, -14f, 26f, 8f)
                quadraticTo(18f, 31f, -8f, 28f)
            }
            drawPath(p, LED_CYAN, style = Stroke(5f, cap = StrokeCap.Round))
        }
        "star" -> {
            drawStar(0f, 0f, 34f, FX_YEL)
            drawCircle(Color.White, 6f, Offset.Zero)
        }
        "heart" -> drawHeart(0f, 0f, 1.35f, FX_PINK)
        "target" -> {
            drawCircle(LED_CYAN, 25f, Offset.Zero, style = Stroke(6f))
            drawCircle(LED_CYAN, 8f, Offset.Zero)
            drawLine(LED_CYAN, Offset(0f, -34f), Offset(0f, -22f), 4f, StrokeCap.Round)
            drawLine(LED_CYAN, Offset(0f, 22f), Offset(0f, 34f), 4f, StrokeCap.Round)
            drawLine(LED_CYAN, Offset(-34f, 0f), Offset(-22f, 0f), 4f, StrokeCap.Round)
            drawLine(LED_CYAN, Offset(22f, 0f), Offset(34f, 0f), 4f, StrokeCap.Round)
        }
        "wink" -> {
            val p = Path().apply {
                if (side < 0) { moveTo(-18f, -16f); lineTo(14f, 0f); lineTo(-18f, 16f) }
                else { moveTo(18f, -16f); lineTo(-14f, 0f); lineTo(18f, 16f) }
            }
            drawPath(p, LED_CYAN, style = Stroke(9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun DrawScope.drawMouthSymbol(name: String) {
    when (name) {
        "flat" -> drawLine(LED_CYAN, Offset(180f, 270f), Offset(220f, 270f), 7f, StrokeCap.Round)
        "smile" -> drawPath(Path().apply { moveTo(174f, 264f); quadraticTo(200f, 290f, 226f, 264f) }, LED_CYAN, style = Stroke(7f, cap = StrokeCap.Round))
        "frown" -> drawPath(Path().apply { moveTo(178f, 280f); quadraticTo(200f, 260f, 222f, 280f) }, LED_CYAN, style = Stroke(7f, cap = StrokeCap.Round))
        "smirk" -> drawPath(Path().apply { moveTo(176f, 272f); quadraticTo(205f, 282f, 228f, 258f) }, LED_CYAN, style = Stroke(7f, cap = StrokeCap.Round))
        "grin" -> {
            val p = Path().apply { moveTo(168f, 258f); lineTo(232f, 258f); quadraticTo(224f, 296f, 200f, 296f); quadraticTo(176f, 296f, 168f, 258f); close() }
            drawPath(p, LED_DARK)
            drawPath(p, LED_CYAN, style = Stroke(6f, join = StrokeJoin.Round))
        }
        "o" -> {
            drawCircle(LED_DARK, 10f, Offset(200f, 272f))
            drawCircle(LED_CYAN, 10f, Offset(200f, 272f), style = Stroke(5f))
        }
        "wavy" -> {
            val p = Path().apply { moveTo(172f, 274f); lineTo(181f, 266f); lineTo(191f, 275f); lineTo(200f, 266f); lineTo(210f, 275f); lineTo(219f, 266f); lineTo(228f, 273f) }
            drawPath(p, LED_CYAN, style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        "teeth" -> {
            val p = Path().apply { moveTo(170f, 260f); lineTo(230f, 260f); lineTo(224f, 286f); lineTo(176f, 286f); close() }
            drawPath(p, LED_CYAN, style = Stroke(4f))
            drawLine(LED_CYAN, Offset(172f, 273f), Offset(228f, 273f), 4f)
            drawLine(LED_CYAN, Offset(190f, 261f), Offset(190f, 285f), 4f)
            drawLine(LED_CYAN, Offset(210f, 261f), Offset(210f, 285f), 4f)
        }
        "pout" -> drawPath(Path().apply { moveTo(188f, 276f); quadraticTo(200f, 262f, 212f, 276f) }, LED_CYAN, style = Stroke(8f, cap = StrokeCap.Round))
        "cat" -> drawPath(Path().apply { moveTo(178f, 266f); quadraticTo(189f, 282f, 200f, 268f); quadraticTo(211f, 282f, 222f, 266f) }, LED_CYAN, style = Stroke(6f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawFx(name: String, T: Float) {
    when (name) {
        "blush" -> {
            for (x in listOf(122f, 278f)) {
                drawOval(FX_PINK.copy(alpha = 0.28f), Offset(x - 19f, 236f), Size(38f, 16f))
                drawLine(FX_PINK, Offset(x - 10f, 248f), Offset(x - 5f, 240f), 2f)
                drawLine(FX_PINK, Offset(x, 248f), Offset(x + 5f, 240f), 2f)
                drawLine(FX_PINK, Offset(x + 10f, 248f), Offset(x + 15f, 240f), 2f)
            }
        }
        "bigblush" -> {
            drawOval(FX_PINK.copy(alpha = 0.22f), Offset(94f, 230f), Size(60f, 28f))
            drawOval(FX_PINK.copy(alpha = 0.22f), Offset(246f, 230f), Size(60f, 28f))
        }
        "sweat" -> {
            val y = 130f + (T / 14f) % 26f
            drawCircle(FX_BLUE, 7f, Offset(292f, y + 10f))
        }
        "sweat2" -> {
            val y = 146f + (T / 18f + 17f) % 24f
            drawCircle(FX_BLUE, 6f, Offset(108f, y + 8f))
        }
        "vein", "vein2" -> {
            val x = if (name == "vein") 284f else 116f
            val sc = if (name == "vein") 0.75f + 0.1f * sin(T / 110f) else 0.5f
            withTransform({ translate(x, 140f); scale(sc, sc, Offset.Zero) }) {
                drawPath(Path().apply { moveTo(-14f, -5f); quadraticTo(-5f, -5f, -5f, -14f) }, FX_RED, style = Stroke(6f, cap = StrokeCap.Round))
                drawPath(Path().apply { moveTo(5f, -14f); quadraticTo(5f, -5f, 14f, -5f) }, FX_RED, style = Stroke(6f, cap = StrokeCap.Round))
                drawPath(Path().apply { moveTo(14f, 5f); quadraticTo(5f, 5f, 5f, 14f) }, FX_RED, style = Stroke(6f, cap = StrokeCap.Round))
                drawPath(Path().apply { moveTo(-5f, 14f); quadraticTo(-5f, 5f, -14f, 5f) }, FX_RED, style = Stroke(6f, cap = StrokeCap.Round))
            }
        }
        "steam" -> {
            val off = (T / 40f) % 22f
            val a = (1f - off / 22f).coerceIn(0f, 1f)
            drawCircle(FX_GREY.copy(alpha = a), 5f, Offset(108f, 150f - off))
            drawCircle(FX_GREY.copy(alpha = a), 5f, Offset(292f, 150f - off))
        }
        "sparkle" -> {
            val pts = listOf(112f to 140f, 288f to 148f, 268f to 128f)
            pts.forEachIndexed { i, q -> drawStar(q.first, q.second, 4f + 5f * abs(sin(T / 300f + i * 2f)), FX_YEL) }
        }
        "glint" -> drawStar(282f, 158f, 3f + 7f * max(0f, sin(T / 600f)), Color.White)
        "dots" -> {
            val step = (T / 450f).toInt() % 4
            for (i in 0..2) drawCircle(LED_CYAN.copy(alpha = if (step > i) 1f else 0.15f), 3f, Offset(264f + i * 13f, 136f))
        }
        "gloom" -> {
            for (x in listOf(122f, 136f, 150f, 250f, 264f, 278f)) {
                val len = if (x == 136f || x == 264f) 34f else if (x == 150f || x == 250f) 20f else 24f
                drawLine(FX_GLOOM, Offset(x, 126f), Offset(x, 126f + len), 2.5f)
            }
        }
        "puff" -> {
            drawCircle(FX_GREY.copy(alpha = 0.8f), 7f, Offset(284f, 262f))
            drawCircle(FX_GREY.copy(alpha = 0.8f), 5f, Offset(292f, 265f))
            drawCircle(FX_GREY.copy(alpha = 0.8f), 5f, Offset(288f, 257f))
        }
        "zzz" -> {
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor(C_STR)
                isFakeBoldText = true
                textAlign = android.graphics.Paint.Align.CENTER
            }
            for (i in 0..2) {
                val u = (T / 1800f + i / 3f) % 1f
                paint.textSize = 10f + u * 12f
                paint.alpha = ((1f - u * 0.7f) * 255).toInt()
                drawContext.canvas.nativeCanvas.drawText("Z", 262f + u * 30f, 166f - u * 36f, paint)
            }
        }
        "question", "question2" -> {
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#f2cf7a")
                isFakeBoldText = true
                textSize = if (name == "question") 30f else 22f
                textAlign = android.graphics.Paint.Align.CENTER
            }
            val x = if (name == "question") 284f else 114f
            val y = if (name == "question") 152f + sin(T / 300f) * 3f else 156f - sin(T / 300f) * 3f
            drawContext.canvas.nativeCanvas.drawText("?", x, y, paint)
        }
        "exclaim" -> {
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#f0606a")
                isFakeBoldText = true
                textSize = 32f
                textAlign = android.graphics.Paint.Align.CENTER
            }
            drawContext.canvas.nativeCanvas.drawText("!", 200f, 148f + sin(T / 120f) * 3f, paint)
        }
        "sigh" -> {
            val a = (0.3f + 0.5f * abs(sin(T / 1100f))).coerceIn(0f, 1f)
            drawCircle(FX_GREY.copy(alpha = a), 5f, Offset(256f, 276f))
            drawCircle(FX_GREY.copy(alpha = a), 8f, Offset(269f, 279f))
        }
        "horns" -> {
            drawPoly(listOf(118f to 148f, 123f to 128f, 136f to 142f), FX_RED)
            drawPoly(listOf(282f to 148f, 277f to 128f, 264f to 142f), FX_RED)
        }
        "scanline" -> {
            drawRect(LED_CYAN.copy(alpha = 0.35f), Offset(96f, 122f + (T / 9f) % 160f), Size(208f, 2f))
        }
        "fire" -> {
            for (x in listOf(110f, 290f)) {
                val y = 142f + sin(T / 90f + x) * 2f
                drawCircle(FX_FIRE, 9f, Offset(x, y))
                drawPoly(listOf(x - 8f to y, x to y - 16f, x + 8f to y), FX_FIRE)
            }
        }
        "hearts" -> {
            for (i in 0..1) {
                val u = (T / 2000f + i / 2f) % 1f
                drawHeart(if (i == 1) 112f else 288f, 190f - u * 56f, 0.45f, FX_PINK.copy(alpha = 1f - u))
            }
        }
        "note" -> {
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor(C_STR)
                isFakeBoldText = true
                textSize = 26f
                textAlign = android.graphics.Paint.Align.CENTER
            }
            drawContext.canvas.nativeCanvas.drawText("♪", 284f, 152f + sin(T / 400f) * 4f, paint)
        }
    }
}
