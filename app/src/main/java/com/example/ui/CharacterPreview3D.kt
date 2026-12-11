package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HeroClass
import com.example.data.SkillTreeNode
import com.example.data.skillTreeForClass
import com.example.ui.theme.CitadelSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RunicStone
import com.example.ui.theme.SealCyan
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Hero3DPreviewCard(
    heroClass: HeroClass,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    var yawAngle by remember(heroClass) { mutableFloatStateOf(0.55f) }
    var animTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(heroClass) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                last = now
                animTime += dt
                if (isSelected) {
                    yawAngle += dt * 0.75f
                }
            }
        }
    }

    val accent = heroClass.accentColor
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) CitadelSurface else CitadelSurface.copy(alpha = 0.76f),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) accent else SlateBorder
        ),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onSelect() }
            .testTag("preview_card_3d_${heroClass.name}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 3D Turntable Isometric Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = if (isSelected) 0.25f else 0.12f),
                                ObsidianBg
                            )
                        )
                    )
                    .pointerInput(heroClass) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            yawAngle += dragAmount * 0.015f
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val baseY = size.height * 0.74f
                    val bob = sin(animTime * 3.2f) * 3.5f

                    // 3D Isometric Stone Pedestal
                    val pedTop = Path().apply {
                        moveTo(cx, baseY - 22f)
                        lineTo(cx + 52f, baseY)
                        lineTo(cx, baseY + 22f)
                        lineTo(cx - 52f, baseY)
                        close()
                    }
                    drawPath(pedTop, Color(0xFF28344B))
                    drawPath(pedTop, accent.copy(alpha = 0.5f), style = Stroke(width = 1.5f))

                    val pedLeft = Path().apply {
                        moveTo(cx - 52f, baseY)
                        lineTo(cx, baseY + 22f)
                        lineTo(cx, baseY + 34f)
                        lineTo(cx - 52f, baseY + 12f)
                        close()
                    }
                    drawPath(pedLeft, Color(0xFF1A2334))

                    val pedRight = Path().apply {
                        moveTo(cx, baseY + 22f)
                        lineTo(cx + 52f, baseY)
                        lineTo(cx + 52f, baseY + 12f)
                        lineTo(cx, baseY + 34f)
                        close()
                    }
                    drawPath(pedRight, Color(0xFF131A28))

                    // Rotating Rune Seal Ring
                    drawOval(
                        color = accent.copy(alpha = if (isSelected) 0.75f else 0.35f),
                        topLeft = Offset(cx - 42f, baseY - 17f),
                        size = Size(84f, 34f),
                        style = Stroke(width = 2f)
                    )
                    for (i in 0 until 4) {
                        val a = yawAngle + i * 1.57f
                        val rx = cx + cos(a) * 40f
                        val ry = baseY + sin(a) * 15f
                        drawCircle(accent, 3.2f, Offset(rx, ry))
                    }

                    // Drop shadow
                    drawOval(
                        color = Color.Black.copy(alpha = 0.45f),
                        topLeft = Offset(cx - 20f, baseY - 8f),
                        size = Size(40f, 16f)
                    )

                    // 3D-shaded Character Silhouette based on yawAngle
                    val facingCos = cos(yawAngle)
                    val facingSin = sin(yawAngle)

                    // Legs
                    drawRect(Color(0xFF1E293B), Offset(cx - 10f, baseY - 22f), Size(8f, 20f))
                    drawRect(Color(0xFF1E293B), Offset(cx + 2f, baseY - 22f), Size(8f, 20f))

                    // Cloak / Back depth
                    val cloakOffset = -facingCos * 5f
                    drawRect(
                        color = accent.copy(alpha = 0.42f),
                        topLeft = Offset(cx - 15f + cloakOffset, baseY - 56f - bob),
                        size = Size(30f, 36f)
                    )

                    // 3D Split-shaded Torso (left lighter, right darker for depth)
                    drawRect(
                        color = accent.copy(alpha = 0.92f),
                        topLeft = Offset(cx - 13f, baseY - 58f - bob),
                        size = Size(13f, 36f)
                    )
                    drawRect(
                        color = accent.copy(alpha = 0.65f),
                        topLeft = Offset(cx, baseY - 58f - bob),
                        size = Size(13f, 36f)
                    )
                    // Shoulder pauldrons
                    drawCircle(accent, 7f, Offset(cx - 14f, baseY - 54f - bob))
                    drawCircle(accent.copy(alpha = 0.78f), 7f, Offset(cx + 14f, baseY - 54f - bob))

                    // Head & Class Headgear
                    drawCircle(Color(0xFFF3D2B3), 10f, Offset(cx, baseY - 70f - bob))
                    when (heroClass) {
                        HeroClass.KNIGHT -> {
                            drawArc(
                                color = Color(0xFFE2E8F0),
                                startAngle = 180f,
                                sweepAngle = 180f,
                                useCenter = true,
                                topLeft = Offset(cx - 11f, baseY - 82f - bob),
                                size = Size(22f, 18f)
                            )
                            drawRect(accent, Offset(cx - 2f, baseY - 86f - bob), Size(4f, 10f))
                        }
                        HeroClass.MAGE -> {
                            val hat = Path().apply {
                                moveTo(cx, baseY - 98f - bob)
                                lineTo(cx + 16f, baseY - 74f - bob)
                                lineTo(cx - 16f, baseY - 74f - bob)
                                close()
                            }
                            drawPath(hat, accent)
                        }
                        HeroClass.SHADOW -> {
                            drawArc(
                                color = Color(0xFF3B0764),
                                startAngle = 170f,
                                sweepAngle = 200f,
                                useCenter = true,
                                topLeft = Offset(cx - 12f, baseY - 82f - bob),
                                size = Size(24f, 20f)
                            )
                        }
                        HeroClass.PRIEST -> {
                            drawCircle(
                                color = Color(0xFFFDE68A),
                                radius = 14f,
                                center = Offset(cx, baseY - 84f - bob),
                                style = Stroke(width = 2.5f)
                            )
                        }
                    }

                    // Class Signature 3D Weapon orbiting with yawAngle
                    val handX = cx + facingCos * 18f
                    val handY = baseY - 40f - bob + facingSin * 6f
                    when (heroClass) {
                        HeroClass.KNIGHT -> {
                            // Broadsword + Kite Shield
                            drawLine(
                                color = Color(0xFFF8FAFC),
                                start = Offset(handX, handY),
                                end = Offset(handX + facingCos * 14f, handY - 34f),
                                strokeWidth = 5f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = RoyalGold,
                                start = Offset(handX - 6f, handY - 4f),
                                end = Offset(handX + 6f, handY - 4f),
                                strokeWidth = 4f
                            )
                            val shX = cx - facingCos * 16f
                            val shY = baseY - 40f - bob
                            drawCircle(RoyalGold, 11f, Offset(shX, shY))
                            drawCircle(Color(0xFF1E293B), 7f, Offset(shX, shY))
                        }
                        HeroClass.MAGE -> {
                            // Arcane Staff + Levitating Crystal
                            drawLine(
                                color = Color(0xFF854D0E),
                                start = Offset(handX, handY + 18f),
                                end = Offset(handX + facingCos * 6f, handY - 36f),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                            drawCircle(accent.copy(alpha = 0.35f), 12f, Offset(handX + facingCos * 6f, handY - 42f))
                            drawCircle(Color.White, 5f, Offset(handX + facingCos * 6f, handY - 42f))
                        }
                        HeroClass.SHADOW -> {
                            // Twin Amethyst Daggers
                            drawLine(
                                color = accent,
                                start = Offset(cx + 15f, baseY - 38f - bob),
                                end = Offset(cx + 30f, baseY - 54f - bob),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = accent,
                                start = Offset(cx - 15f, baseY - 38f - bob),
                                end = Offset(cx - 30f, baseY - 54f - bob),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                        }
                        HeroClass.PRIEST -> {
                            // Spirit Staff + Emerald Orb
                            drawLine(
                                color = Color(0xFFD97706),
                                start = Offset(handX, handY + 16f),
                                end = Offset(handX, handY - 36f),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                            drawCircle(accent, 8f, Offset(handX, handY - 40f))
                            drawCircle(Color(0xFFFDE68A), 4f, Offset(handX, handY - 40f))
                        }
                    }
                }

                // 3D badge top-right
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianBg.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = "3D • Çevir",
                        fontSize = 10.sp,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = heroClass.titleTr,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                maxLines = 1
            )
            Text(
                text = heroClass.roleTr,
                style = MaterialTheme.typography.bodyMedium,
                color = TextIvory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = RunicStone
            ) {
                Text(
                    text = "Kaynak: ${heroClass.resourceNameTr}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun ClassStatsPanel(heroClass: HeroClass) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CitadelSurface,
        border = BorderStroke(1.dp, heroClass.accentColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${heroClass.titleTr} • Detaylı İstatistikler",
                    style = MaterialTheme.typography.titleLarge,
                    color = heroClass.accentColor
                )
                Text(
                    text = "Menzil ${heroClass.attackRange}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = SealCyan
                )
            }

            Text(
                text = heroClass.loreTr,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            // Quick numeric stat chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip("Can", "${heroClass.baseHp}", heroClass.accentColor, Modifier.weight(1f))
                StatChip("Saldırı", "${heroClass.baseAttack}", Color(0xFFF97316), Modifier.weight(1f))
                StatChip("Zırh", "${heroClass.baseDefense}", SealCyan, Modifier.weight(1f))
                StatChip("Kritik", "%${heroClass.critChancePct}", Color(0xFFA855F7), Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(2.dp))

            StatRatingBar("Saldırı Gücü", heroClass.attackRating, Color(0xFFF97316))
            StatRatingBar("Savunma & Dayanıklılık", heroClass.defenseRating, RoyalGold)
            StatRatingBar("Hareket & Saldırı Hızı", heroClass.speedRating, Color(0xFFA855F7))
            StatRatingBar("Kritik Vuruş Şansı", heroClass.critRating, Color(0xFFEC4899))
            StatRatingBar("Kitle Kontrol & Denge Kırma", heroClass.controlRating, SealCyan)
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = RunicStone,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = color)
            Text(label, fontSize = 11.sp, color = TextMuted)
        }
    }
}

@Composable
private fun StatRatingBar(label: String, rating: Int, color: Color) {
    val animProgress by animateFloatAsState(
        targetValue = (rating / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420),
        label = "stat_bar"
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextIvory)
            Text("$rating/100", style = MaterialTheme.typography.labelSmall, color = color)
        }
        LinearProgressIndicator(
            progress = { animProgress },
            color = color,
            trackColor = ObsidianBg,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
fun InteractiveSkillTree(heroClass: HeroClass) {
    val nodes = remember(heroClass) { skillTreeForClass(heroClass) }
    var selectedNode by remember(heroClass) { mutableStateOf(nodes.first()) }

    val root = nodes.first { it.tier == 0 }
    val tier1 = nodes.filter { it.tier == 1 }
    val tier2 = nodes.filter { it.tier == 2 }
    val ult = nodes.first { it.tier == 3 }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CitadelSurface,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${heroClass.titleTr} • Yetenek Ağacı",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextIvory
                )
                Text(
                    text = "Düğüme dokun",
                    style = MaterialTheme.typography.labelSmall,
                    color = heroClass.accentColor
                )
            }

            // Visual Tree Canvas + Tiered Nodes
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBg.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                ) {
                    val cx = size.width * 0.5f
                    val leftX = size.width * 0.25f
                    val rightX = size.width * 0.75f
                    val y0 = size.height * 0.12f
                    val y1 = size.height * 0.37f
                    val y2 = size.height * 0.63f
                    val y3 = size.height * 0.88f

                    val lineColor = heroClass.accentColor.copy(alpha = 0.55f)
                    drawLine(lineColor, Offset(cx, y0), Offset(leftX, y1), strokeWidth = 3f)
                    drawLine(lineColor, Offset(cx, y0), Offset(rightX, y1), strokeWidth = 3f)
                    drawLine(lineColor, Offset(leftX, y1), Offset(leftX, y2), strokeWidth = 3f)
                    drawLine(lineColor, Offset(rightX, y1), Offset(rightX, y2), strokeWidth = 3f)
                    drawLine(lineColor, Offset(leftX, y2), Offset(cx, y3), strokeWidth = 3f)
                    drawLine(lineColor, Offset(rightX, y2), Offset(cx, y3), strokeWidth = 3f)
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Tier 0: Root
                    SkillTreeNodePill(
                        node = root,
                        isSelected = selectedNode.id == root.id,
                        onClick = { selectedNode = root },
                        modifier = Modifier.fillMaxWidth(0.58f)
                    )

                    // Tier 1: 2 Active Branches
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        tier1.forEach { n ->
                            SkillTreeNodePill(
                                node = n,
                                isSelected = selectedNode.id == n.id,
                                onClick = { selectedNode = n },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Tier 2: 2 Subclass Branches
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        tier2.forEach { n ->
                            SkillTreeNodePill(
                                node = n,
                                isSelected = selectedNode.id == n.id,
                                onClick = { selectedNode = n },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Tier 3: Ultimate
                    SkillTreeNodePill(
                        node = ult,
                        isSelected = selectedNode.id == ult.id,
                        onClick = { selectedNode = ult },
                        modifier = Modifier.fillMaxWidth(0.64f)
                    )
                }
            }

            // Selected Node Inspector
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RunicStone,
                border = BorderStroke(1.dp, selectedNode.color.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedNode.titleTr,
                            style = MaterialTheme.typography.titleMedium,
                            color = selectedNode.color
                        )
                        Text(
                            text = selectedNode.cooldownText,
                            style = MaterialTheme.typography.labelSmall,
                            color = SealCyan
                        )
                    }
                    Text(
                        text = selectedNode.tagTr,
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGold
                    )
                    Text(
                        text = selectedNode.descTr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextIvory
                    )
                }
            }
        }
    }
}

@Composable
private fun SkillTreeNodePill(
    node: SkillTreeNode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) node.color.copy(alpha = 0.22f) else CitadelSurface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) node.color else node.color.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag("skill_tree_node_${node.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(node.color, CircleShape)
                )
                Text(
                    text = node.titleTr,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = "Sv.${node.unlockLevel}",
                fontSize = 10.sp,
                color = node.color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
