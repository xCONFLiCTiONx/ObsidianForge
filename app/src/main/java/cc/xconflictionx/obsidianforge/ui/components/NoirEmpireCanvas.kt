package cc.xconflictionx.obsidianforge.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.xconflictionx.obsidianforge.R
import cc.xconflictionx.obsidianforge.model.DeliveryPopup
import cc.xconflictionx.obsidianforge.model.ExtractionSiteType
import cc.xconflictionx.obsidianforge.model.GameState
import cc.xconflictionx.obsidianforge.viewmodel.ForgeMechanics
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val InkBlack = Color(0xFF08080A)
private val ParchmentIvory = Color(0xFFEAE2D0)
private val BrassGold = Color(0xFFD99B43)
private val MoltenAmber = Color(0xFFF38020)
private val EtchedGray = Color(0xFF443F38)

private fun spriteForSite(siteType: ExtractionSiteType): Int = when (siteType) {
    ExtractionSiteType.SHAFT_ALPHA, ExtractionSiteType.FERRITE_QUARRY -> R.drawable.site_basalt
    ExtractionSiteType.EMBER_FISSURE, ExtractionSiteType.CALDERA_VEIN -> R.drawable.site_caldera
    ExtractionSiteType.CRYO_RIFT, ExtractionSiteType.ABYSSAL_FAULT -> R.drawable.site_cryo
    ExtractionSiteType.SINGULARITY_CORE -> R.drawable.site_singularity
}

@Composable
fun NoirEmpireCanvas(
    state: GameState,
    deliveries: List<DeliveryPopup>,
    onSelectSite: (ExtractionSiteType?) -> Unit,
    onTapCitadel: () -> Unit,
    onTapAsteroid: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Interactive Pinch-to-Zoom & Drag-to-Pan Camera State
    var cameraZoom by remember { mutableFloatStateOf(1f) }
    var cameraPan by remember { mutableStateOf(Offset.Zero) }
    val isCameraMoved = abs(cameraZoom - 1f) > 0.04f || cameraPan.getDistance() > 16f

    LaunchedEffect(deliveries.isNotEmpty()) {
        while (deliveries.isNotEmpty()) {
            nowMs = System.currentTimeMillis()
            delay(16L)
        }
    }

    val infinite = rememberInfiniteTransition(label = "noir_world")
    val slowRot by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(32000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_rot"
    )
    val fastRot by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fast_rot"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val dustDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dust"
    )

    val lockedFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.12f) })
    }

    fun siteOffset(siteType: ExtractionSiteType, width: Float, height: Float): Offset {
        val cx = width * 0.5f
        val cy = height * 0.45f
        val maxR = minOf(width, height) * 0.44f
        val rad = siteType.mapAngleDeg * PI / 180.0
        val r = maxR * siteType.mapDistanceFraction
        return Offset(
            x = cx + (cos(rad) * r).toFloat(),
            y = cy + (sin(rad) * r * 1.24f).toFloat()
        )
    }

    Box(
        modifier = modifier
            .background(InkBlack)
            .onSizeChanged { boxSize = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val nextZoom = (cameraZoom * zoom).coerceIn(0.74f, 2.0f)
                    val maxPan = 280f * nextZoom
                    cameraZoom = nextZoom
                    cameraPan = Offset(
                        x = (cameraPan.x + pan.x).coerceIn(-maxPan, maxPan),
                        y = (cameraPan.y + pan.y).coerceIn(-maxPan, maxPan)
                    )
                }
            }
            .clickable(
                indication = null,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            ) { onSelectSite(null) }
    ) {
        // LAYER 1: Studio-Grade 1920s Art-Deco Noir Star-Chart Backdrop (subtle parallax)
        Image(
            painter = painterResource(id = R.drawable.bg_noir_cosmos),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = 0.90f
                    scaleX = 1.06f + (cameraZoom - 1f) * 0.25f
                    scaleY = 1.06f + (cameraZoom - 1f) * 0.25f
                    translationX = cameraPan.x * 0.25f
                    translationY = cameraPan.y * 0.25f
                }
        )

        // WORLD TRANSFORM CONTAINER (Pinch-Zoom + Drag-Pan)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = cameraZoom
                    scaleY = cameraZoom
                    translationX = cameraPan.x
                    translationY = cameraPan.y
                }
        ) {
            // LAYER 2: Twinkling Starfield, Orbital Rings, Glowing Corridors, Docking Shockwaves & Hub Aura
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val hub = Offset(w * 0.5f, h * 0.45f)
                val maxR = minOf(w, h) * 0.44f

                // Ambient twinkling starlight & drifting golden ember motes
                for (i in 0 until 34) {
                    val t = (dustDrift + i * 0.029f) % 1f
                    val dx = ((sin(i * 4.13) * 0.48 + 0.5) * w).toFloat()
                    val dy = h - t * h
                    val twinkle = (0.3f + 0.7f * sin((t * 6.0 + i) * PI).toFloat().let { abs(it) })
                    val alpha = sin(t * PI).toFloat().coerceIn(0f, 1f) * 0.55f * twinkle
                    drawCircle(
                        color = (if (i % 3 == 0) BrassGold else ParchmentIvory).copy(alpha = alpha),
                        radius = if (i % 5 == 0) 2.6f else 1.5f,
                        center = Offset(dx, dy)
                    )
                }

                // Concentric brass astrolabe rings around Citadel
                val rings = floatArrayOf(0.34f, 0.52f, 0.72f, 0.86f)
                rings.forEachIndexed { idx, frac ->
                    val rx = maxR * frac
                    val ry = rx * 1.24f
                    drawOval(
                        color = BrassGold.copy(alpha = if (idx % 2 == 0) 0.18f else 0.10f),
                        topLeft = Offset(hub.x - rx, hub.y - ry),
                        size = Size(rx * 2f, ry * 2f),
                        style = Stroke(
                            width = 1.2f,
                            pathEffect = if (idx % 2 == 1) PathEffect.dashPathEffect(floatArrayOf(10f, 10f)) else null
                        )
                    )
                }

                // Transit Corridors connecting Central Citadel to each Extraction Site
                ExtractionSiteType.entries.forEach { st ->
                    val inst = state.sites[st] ?: return@forEach
                    val sitePos = siteOffset(st, w, h)
                    val canUnlock = !inst.unlocked && state.emberMarks >= st.unlockCostEmberMarks
                    val primaryColor = st.yields.first().first.accentColor

                    if (inst.unlocked) {
                        drawLine(
                            color = primaryColor.copy(alpha = 0.20f),
                            start = hub,
                            end = sitePos,
                            strokeWidth = 6.5f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = BrassGold.copy(alpha = 0.58f),
                            start = hub,
                            end = sitePos,
                            strokeWidth = 1.6f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), -dustDrift * 150f)
                        )
                    } else {
                        drawLine(
                            color = if (canUnlock) MoltenAmber.copy(alpha = 0.48f) else EtchedGray.copy(alpha = 0.35f),
                            start = hub,
                            end = sitePos,
                            strokeWidth = 1.2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 8f))
                        )
                    }
                }

                // Docking Shockwaves rippling out from Citadel whenever a shuttle delivers ore
                val now = nowMs
                deliveries.forEach { d ->
                    val age = ((now - d.createdAtMs).coerceAtLeast(0L) / 700f).coerceIn(0f, 1f)
                    if (age < 1f) {
                        val waveR = 54f + age * 78f
                        drawCircle(
                            color = d.color.copy(alpha = (1f - age) * 0.72f),
                            radius = waveR,
                            center = hub,
                            style = Stroke(width = (1f - age) * 3.8f)
                        )
                    }
                }

                // Central Citadel Rotating Brass Astrolabe Rings & Furnace Glow
                val smelting = state.smelters.any { it.progress > 0f }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            MoltenAmber.copy(alpha = if (smelting) 0.48f else 0.26f),
                            BrassGold.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = hub,
                        radius = 132f * pulse
                    ),
                    radius = 132f * pulse,
                    center = hub,
                    blendMode = BlendMode.Plus
                )
                rotate(slowRot, pivot = hub) {
                    drawCircle(
                        color = BrassGold.copy(alpha = 0.72f),
                        radius = 60.dp.toPx(),
                        center = hub,
                        style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 8f)))
                    )
                }
                rotate(-slowRot * 1.4f, pivot = hub) {
                    drawCircle(
                        color = ParchmentIvory.copy(alpha = 0.38f),
                        radius = 66.dp.toPx(),
                        center = hub,
                        style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 14f)))
                    )
                }
            }

            // LAYER 3: 3D Illustrated Central Metropolis Foundry Citadel Sprite
            if (boxSize.width > 0 && boxSize.height > 0) {
                val hubPx = Offset(boxSize.width * 0.5f, boxSize.height * 0.45f)
                val hubSizeDp = 104.dp
                val hubHalfPx = with(density) { (hubSizeDp / 2).toPx() }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset((hubPx.x - hubHalfPx).roundToInt(), (hubPx.y - hubHalfPx).roundToInt())
                        }
                        .size(hubSizeDp)
                        .clip(CircleShape)
                        .border(2.dp, Brush.linearGradient(listOf(ParchmentIvory, BrassGold, MoltenAmber)), CircleShape)
                        .clickable { onTapCitadel() }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.hub_citadel),
                        contentDescription = "Metropolis Foundry Citadel",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = slowRot * 0.35f
                                scaleX = 1.06f
                                scaleY = 1.06f
                            }
                    )
                }

                // LAYER 4: All 7 Illustrated 3D Planetoid Extraction Sites
                ExtractionSiteType.entries.forEach { st ->
                    val inst = state.sites[st] ?: return@forEach
                    val pos = siteOffset(st, boxSize.width.toFloat(), boxSize.height.toFloat())
                    val selected = state.selectedSite == st
                    val canUnlock = !inst.unlocked && state.emberMarks >= st.unlockCostEmberMarks
                    val primaryColor = st.yields.first().first.accentColor
                    val nodeDp = (st.nodeRadiusDp * 2.25f).dp
                    val halfPx = with(density) { (nodeDp / 2).toPx() }
                    val pileFill = (inst.totalStockpiled() / 40.0).toFloat().coerceIn(0f, 1f)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset {
                                IntOffset((pos.x - halfPx - 14f).roundToInt(), (pos.y - halfPx - 10f).roundToInt())
                            }
                            .clickable { onSelectSite(st) }
                    ) {
                        Box(
                            modifier = Modifier.size(nodeDp + 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val c = Offset(size.width / 2f, size.height / 2f)
                                val r = nodeDp.toPx() / 2f

                                if (selected) {
                                    val selR = r + 10f * pulse
                                    val diamond = Path().apply {
                                        moveTo(c.x, c.y - selR)
                                        lineTo(c.x + selR, c.y)
                                        lineTo(c.x, c.y + selR)
                                        lineTo(c.x - selR, c.y)
                                        close()
                                    }
                                    drawPath(diamond, color = MoltenAmber, style = Stroke(width = 2.6f))
                                }

                                if (inst.unlocked) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            listOf(primaryColor.copy(alpha = 0.36f), Color.Transparent),
                                            center = c,
                                            radius = r * 1.48f * pulse
                                        ),
                                        radius = r * 1.48f * pulse,
                                        center = c
                                    )
                                    if (pileFill > 0.04f) {
                                        drawArc(
                                            color = if (pileFill > 0.72f) MoltenAmber else primaryColor,
                                            startAngle = -90f,
                                            sweepAngle = pileFill * 360f,
                                            useCenter = false,
                                            topLeft = Offset(c.x - r - 5f, c.y - r - 5f),
                                            size = Size((r + 5f) * 2f, (r + 5f) * 2f),
                                            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                                        )
                                    }
                                    // Orbiting brass mining drone + glowing laser impact spark
                                    val droneRad = ((fastRot + st.index * 53f) * PI / 180.0)
                                    val dronePos = Offset(
                                        c.x + (cos(droneRad) * (r + 8f)).toFloat(),
                                        c.y + (sin(droneRad) * (r + 8f)).toFloat()
                                    )
                                    val hitPos = Offset(
                                        c.x + (cos(droneRad) * (r * 0.72f)).toFloat(),
                                        c.y + (sin(droneRad) * (r * 0.72f)).toFloat()
                                    )
                                    drawLine(
                                        color = primaryColor.copy(alpha = 0.9f),
                                        start = dronePos,
                                        end = hitPos,
                                        strokeWidth = 2.4f,
                                        cap = StrokeCap.Round
                                    )
                                    // Bright laser impact flare on surface
                                    drawCircle(
                                        color = Color(0xFFFFF8E8).copy(alpha = 0.85f),
                                        radius = 3.2f * pulse,
                                        center = hitPos
                                    )
                                    drawCircle(color = ParchmentIvory, radius = 3.8f, center = dronePos)
                                    drawCircle(color = BrassGold, radius = 2.2f, center = dronePos)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(nodeDp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (selected) 2.2.dp else if (inst.unlocked) 1.5.dp else 1.2.dp,
                                        color = when {
                                            selected -> MoltenAmber
                                            inst.unlocked -> primaryColor.copy(alpha = 0.85f)
                                            canUnlock -> MoltenAmber.copy(alpha = 0.85f)
                                            else -> EtchedGray
                                        },
                                        shape = CircleShape
                                    )
                            ) {
                                Image(
                                    painter = painterResource(id = spriteForSite(st)),
                                    contentDescription = st.displayName,
                                    contentScale = ContentScale.Crop,
                                    colorFilter = if (!inst.unlocked) lockedFilter else null,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            alpha = if (inst.unlocked) 1f else if (canUnlock) 0.65f else 0.35f
                                            scaleX = 1.18f
                                            scaleY = 1.18f
                                        }
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .background(Color(0xDD0C0B0E))
                                .border(
                                    1.dp,
                                    when {
                                        selected -> MoltenAmber
                                        inst.unlocked -> BrassGold.copy(alpha = 0.75f)
                                        canUnlock -> MoltenAmber
                                        else -> EtchedGray
                                    }
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            val hasManager = state.siteManagers.containsKey(st)
                            Text(
                                text = if (inst.unlocked) {
                                    "${if (hasManager) "★ " else ""}${st.sectorCode} • L${inst.mineRateLevel}"
                                } else {
                                    "◈ ${formatShort(st.unlockCostEmberMarks)}"
                                },
                                color = when {
                                    inst.unlocked -> ParchmentIvory
                                    canUnlock -> MoltenAmber
                                    else -> Color(0xFF8C857A)
                                },
                                fontFamily = FontFamily.Serif,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            // LAYER 5: Multi-Shuttle Art-Deco Freighter Fleets with Twin Thruster Plumes
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val hub = Offset(w * 0.5f, h * 0.45f)

                ExtractionSiteType.entries.forEach { st ->
                    val inst = state.sites[st] ?: return@forEach
                    if (!inst.unlocked) return@forEach
                    val sitePos = siteOffset(st, w, h)
                    val fleetCount = ForgeMechanics.shuttlesOnCorridor(inst)

                    // Base round-trip cycle phase in [0, 2): [0,1) outbound, [1,2) inbound
                    val baseCycle = if (inst.shuttleInbound) 2f - inst.shuttleProgress else inst.shuttleProgress

                    for (sIdx in 0 until fleetCount) {
                        val phase = (baseCycle + (sIdx * 2f / fleetCount)) % 2f
                        val inbound = phase >= 1f
                        val t = if (inbound) 2f - phase else phase
                        val sx = hub.x + (sitePos.x - hub.x) * t
                        val sy = hub.y + (sitePos.y - hub.y) * t
                        val shuttlePos = Offset(sx, sy)
                        val angleDeg = if (inbound) st.mapAngleDeg + 180f else st.mapAngleDeg
                        val loaded = inbound && (sIdx > 0 || inst.totalCargo() > 0L)

                        val trailFrac = if (inbound) (t + 0.08f).coerceAtMost(1f) else (t - 0.08f).coerceAtLeast(0f)
                        val trailPos = Offset(
                            hub.x + (sitePos.x - hub.x) * trailFrac,
                            hub.y + (sitePos.y - hub.y) * trailFrac
                        )
                        drawLine(
                            brush = Brush.linearGradient(
                                listOf(Color.Transparent, if (loaded) MoltenAmber else ParchmentIvory.copy(alpha = 0.75f)),
                                start = trailPos,
                                end = shuttlePos
                            ),
                            start = trailPos,
                            end = shuttlePos,
                            strokeWidth = if (loaded) 6.5f else 3.8f,
                            cap = StrokeCap.Round
                        )

                        rotate(angleDeg, pivot = shuttlePos) {
                            val wings = Path().apply {
                                moveTo(shuttlePos.x + 15f, shuttlePos.y)
                                lineTo(shuttlePos.x - 4f, shuttlePos.y - 9f)
                                lineTo(shuttlePos.x - 10f, shuttlePos.y - 6f)
                                lineTo(shuttlePos.x - 6f, shuttlePos.y)
                                lineTo(shuttlePos.x - 10f, shuttlePos.y + 6f)
                                lineTo(shuttlePos.x - 4f, shuttlePos.y + 9f)
                                close()
                            }
                            drawPath(wings, color = if (loaded) BrassGold else ParchmentIvory)
                            drawPath(wings, color = InkBlack, style = Stroke(width = 1.6f))
                            drawCircle(
                                color = if (loaded) MoltenAmber else Color(0xFF7CC6D6),
                                radius = if (loaded) 4.2f else 2.6f,
                                center = Offset(shuttlePos.x + 1f, shuttlePos.y)
                            )
                        }
                    }
                }
            }

            // Floating Delivery Popups around the Citadel
            if (boxSize.width > 0 && boxSize.height > 0) {
                // Blazing Passing Rare Asteroid / Comet (tappable for instant windfall!)
                state.activeAsteroid?.let { ast ->
                    val ax = (ast.startX + (ast.endX - ast.startX) * ast.progress) * boxSize.width
                    val ay = (ast.startY + (ast.endY - ast.startY) * ast.progress) * boxSize.height
                    val astColor = if (ast.isGolden) MoltenAmber else Color(0xFF7CC6D6)
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((ax - 34f).roundToInt(), (ay - 34f).roundToInt()) }
                            .size(68.dp)
                            .clickable { onTapAsteroid() },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val c = Offset(size.width / 2f, size.height / 2f)
                            // Glowing pulse halo
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(astColor.copy(alpha = 0.75f), Color.Transparent),
                                    center = c,
                                    radius = 30f * pulse
                                ),
                                radius = 30f * pulse,
                                center = c
                            )
                            // Dashed target ring
                            drawCircle(
                                color = ParchmentIvory.copy(alpha = 0.85f),
                                radius = 20f * pulse,
                                center = c,
                                style = Stroke(width = 1.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)))
                            )
                            // Faceted meteor core
                            val core = Path().apply {
                                moveTo(c.x, c.y - 11f)
                                lineTo(c.x + 11f, c.y - 2f)
                                lineTo(c.x + 6f, c.y + 11f)
                                lineTo(c.x - 9f, c.y + 8f)
                                lineTo(c.x - 11f, c.y - 4f)
                                close()
                            }
                            drawPath(core, color = astColor)
                            drawPath(core, color = ParchmentIvory, style = Stroke(width = 1.5f))
                        }
                    }
                }

                val hubX = boxSize.width * 0.5f
                val hubY = boxSize.height * 0.45f
                deliveries.forEach { popup ->
                    val age = ((nowMs - popup.createdAtMs).coerceAtLeast(0L) / 1100f).coerceIn(0f, 1f)
                    val rad = popup.angleDeg * PI / 180.0
                    val px = hubX + (cos(rad) * (48f + age * 30f)).toFloat() - 24f
                    val py = hubY + (sin(rad) * (48f + age * 30f)).toFloat() - age * 28f
                    Text(
                        text = popup.text,
                        color = popup.color.copy(alpha = (1f - age).coerceIn(0f, 1f)),
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.offset { IntOffset(px.roundToInt(), py.roundToInt()) }
                    )
                }
            }
        }

        // Recenter Camera Pill (appears smoothly whenever user pans or zooms!)
        if (isCameraMoved) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 112.dp, end = 12.dp)
                    .background(Color(0xDD141216))
                    .border(1.dp, BrassGold)
                    .clickable {
                        cameraZoom = 1f
                        cameraPan = Offset.Zero
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "⌖ CENTER",
                    color = ParchmentIvory,
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

private fun formatShort(n: Long): String = when {
    n >= 1_000_000L -> "%.1fM".format(n / 1_000_000.0)
    n >= 10_000L -> "%.1fK".format(n / 1_000.0)
    else -> n.toString()
}
