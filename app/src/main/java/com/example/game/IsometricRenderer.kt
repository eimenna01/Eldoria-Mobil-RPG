package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.example.data.HeroClass
import com.example.data.RuneElement
import com.example.data.SoloDungeon
import com.example.data.WorldZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal fun DrawScope.renderEldoriaWorld(
    engine: EldoriaWorldEngine,
    textMeasurer: TextMeasurer,
    assets: EldoriaWorldAssets
) {
    val metrics = engine.computeIsoMetrics(size)
    val shakeX = if (engine.screenShake > 0f) (Random.nextFloat() - 0.5f) * engine.screenShake * 3.5f else 0f
    val shakeY = if (engine.screenShake > 0f) (Random.nextFloat() - 0.5f) * engine.screenShake * 3.5f else 0f
    val camIso = engine.worldToIso(engine.playerX, engine.playerY, 0f, metrics)
    val originX = size.width * 0.5f - camIso.x + shakeX
    val originY = size.height * 0.48f - camIso.y + shakeY

    fun project(wx: Float, wy: Float, wz: Float = 0f): Offset {
        val p = engine.worldToIso(wx, wy, wz, metrics)
        return Offset(originX + p.x, originY + p.y)
    }

    val currentDungeon = engine.activeDungeon
    val animTime = engine.animTime

    // 0. Atmospheric sky / cavern backdrop
    val bgColors = when {
        currentDungeon != null -> listOf(Color(0xFF06050D), currentDungeon.floorColor.copy(alpha = 0.72f), Color(0xFF04030A))
        engine.zone == WorldZone.VALENGRAD -> listOf(Color(0xFF0B1324), Color(0xFF152238), Color(0xFF0A101D))
        engine.zone == WorldZone.WHISPER_WOODS -> listOf(Color(0xFF07130E), Color(0xFF10281D), Color(0xFF06100B))
        engine.zone == WorldZone.FROST_PEAK -> listOf(Color(0xFF081523), Color(0xFF142E47), Color(0xFF07111C))
        else -> listOf(Color(0xFF190909), Color(0xFF2B1111), Color(0xFF100606))
    }
    drawRect(brush = Brush.verticalGradient(bgColors))

    // Subtle horizon moon / arcane aura behind the world
    val horizonGlow = when {
        currentDungeon != null -> currentDungeon.accentColor
        engine.zone == WorldZone.VALENGRAD -> Color(0xFFE4B858)
        engine.zone == WorldZone.WHISPER_WOODS -> Color(0xFF34D399)
        engine.zone == WorldZone.FROST_PEAK -> Color(0xFF38BDF8)
        else -> Color(0xFFF97316)
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(horizonGlow.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.22f),
            radius = size.minDimension * 0.65f
        ),
        radius = size.minDimension * 0.65f,
        center = Offset(size.width * 0.5f, size.height * 0.22f)
    )

    // 1. Textured 3D Isometric Terrain Tiles (Painter's Order: gx+gy ascending, viewport culled)
    val tileDstW = ceil(metrics.tileW).toInt() + 2
    val tileDstH = ceil(metrics.tileW * (168f / 256f)).toInt() + 2
    val halfTileW = metrics.tileW * 0.5f
    val mapSize = EldoriaWorldEngine.MAP_SIZE

    for (sum in 0..(mapSize * 2 - 2)) {
        for (gx in 0 until mapSize) {
            val gy = sum - gx
            if (gy !in 0 until mapSize) continue

            val isEdge = gx <= 1 || gy <= 1 || gx >= mapSize - 2 || gy >= mapSize - 2
            val elev = if (isEdge) 0.42f else 0f
            val pTop = project(gx.toFloat(), gy.toFloat(), elev)

            // Viewport culling
            if (pTop.x + halfTileW < -tileDstW || pTop.x - halfTileW > size.width + tileDstW ||
                pTop.y + tileDstH < -tileDstH || pTop.y > size.height + tileDstH
            ) {
                continue
            }

            val isCrossRoad = (abs(gx - 11) <= 1 || abs(gy - 11) <= 1)
            val isPlaza = gx in 8..14 && gy in 7..13
            val tileBmp = selectTerrainTile(
                assets = assets,
                zone = engine.zone,
                dungeon = currentDungeon,
                gx = gx,
                gy = gy,
                isEdge = isEdge,
                isRoad = isCrossRoad || isPlaza
            )

            val tintColorFilter = when {
                currentDungeon == SoloDungeon.FROST_SANCTUM && !isEdge ->
                    ColorFilter.tint(Color(0xFFBDE8FF), BlendMode.Modulate)
                currentDungeon == SoloDungeon.ANCIENT_SEALS && !isEdge ->
                    ColorFilter.tint(Color(0xFFFFB899), BlendMode.Modulate)
                isEdge -> ColorFilter.tint(Color(0xFFD5DBE6), BlendMode.Modulate)
                else -> null
            }

            drawImage(
                image = tileBmp,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(tileBmp.width, tileBmp.height),
                dstOffset = IntOffset((pTop.x - halfTileW).roundToInt() - 1, pTop.y.roundToInt() - 1),
                dstSize = IntSize(tileDstW, tileDstH),
                colorFilter = tintColorFilter
            )

            // Ash Citadel glowing lava fissure accents on special tiles
            if (!isEdge && engine.zone == WorldZone.ASH_CITADEL && currentDungeon == null && (gx * 5 + gy * 3) % 11 == 0) {
                val center = project(gx + 0.5f, gy + 0.5f, 0.02f)
                val pulse = 0.45f + 0.25f * sin(animTime * 4f + gx + gy)
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFF97316).copy(alpha = pulse), Color.Transparent),
                        center = center,
                        radius = metrics.tileW * 0.28f
                    ),
                    topLeft = Offset(center.x - metrics.tileW * 0.28f, center.y - metrics.tileH * 0.28f),
                    size = Size(metrics.tileW * 0.56f, metrics.tileH * 0.56f)
                )
            }
        }
    }

    // 2. Ground Rings & Boss Attack Telegraphs
    for (r in engine.rings) {
        val t = (r.age / r.duration).coerceIn(0f, 1f)
        val curRad = r.maxRadius * (0.35f + 0.65f * t)
        val center = project(r.wx, r.wy, 0.05f)
        val rx = curRad * metrics.tileW * 0.5f
        val ry = curRad * metrics.tileH * 0.5f
        val alpha = (1f - t).coerceIn(0f, 1f)
        if (r.filled) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(r.color.copy(alpha = alpha * 0.34f), r.color.copy(alpha = alpha * 0.06f)),
                    center = center,
                    radius = rx.coerceAtLeast(1f)
                ),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f)
            )
        }
        drawOval(
            color = r.color.copy(alpha = alpha * 0.9f),
            topLeft = Offset(center.x - rx, center.y - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = (metrics.tileW * 0.022f).coerceIn(2.5f, 5f))
        )
    }

    for (m in engine.monsters) {
        if (m.telegraphTimer > 0f) {
            val center = project(m.telegraphX, m.telegraphY, 0.06f)
            val rx = m.telegraphRadius * metrics.tileW * 0.5f
            val ry = m.telegraphRadius * metrics.tileH * 0.5f
            val fillRatio = 1f - (m.telegraphTimer / m.telegraphDuration).coerceIn(0f, 1f)
            drawOval(
                color = Color(0xFFEF4444).copy(alpha = 0.24f),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f)
            )
            drawOval(
                color = Color(0xFFEF4444).copy(alpha = 0.55f),
                topLeft = Offset(center.x - rx * fillRatio, center.y - ry * fillRatio),
                size = Size(rx * 2f * fillRatio, ry * 2f * fillRatio)
            )
            drawOval(
                color = Color(0xFFFCA5A5),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 3f)
            )
        }
    }

    // 3. Depth-sorted 3D Entities (Props, Totems, Loot Orbs, Monsters, Player)
    val drawables = mutableListOf<Pair<Float, () -> Unit>>()

    for (prop in engine.props) {
        drawables += (prop.wx + prop.wy) to {
            drawIsoProp(prop, ::project, metrics, animTime, textMeasurer, assets)
        }
    }

    for (totem in engine.totems) {
        drawables += (totem.wx + totem.wy) to {
            val base = project(totem.wx, totem.wy, 0f)
            val s = metrics.tileW / 180f
            val bob = sin(animTime * 5f) * 6f * s
            drawOval(Color.Black.copy(alpha = 0.38f), Offset(base.x - 24f * s, base.y - 11f * s), Size(48f * s, 22f * s))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF34D399).copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(base.x, base.y - 38f * s),
                    radius = 52f * s
                ),
                radius = 52f * s,
                center = Offset(base.x, base.y - 38f * s)
            )
            drawRect(Color(0xFF065F46), Offset(base.x - 9f * s, base.y - 54f * s + bob), Size(18f * s, 50f * s))
            drawRect(Color(0xFF10B981), Offset(base.x - 6f * s, base.y - 50f * s + bob), Size(12f * s, 42f * s))
            drawCircle(Color(0xFF38D9E8), 14f * s, Offset(base.x, base.y - 64f * s + bob))
            drawCircle(Color.White.copy(alpha = 0.85f), 6f * s, Offset(base.x, base.y - 64f * s + bob))
        }
    }

    for (orb in engine.lootOrbs) {
        drawables += (orb.wx + orb.wy) to {
            val s = metrics.tileW / 180f
            val base = project(orb.wx, orb.wy, 0.25f + sin(orb.bobPhase) * 0.14f)
            val ground = project(orb.wx, orb.wy, 0f)
            val orbColor = orb.rarity?.color ?: Color(0xFFE4B858)
            drawOval(Color.Black.copy(alpha = 0.35f), Offset(ground.x - 16f * s, ground.y - 7f * s), Size(32f * s, 14f * s))
            // Vertical loot beam for Rare+ gear
            if (orb.itemName != null) {
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, orbColor.copy(alpha = 0.65f), orbColor),
                        startY = base.y - 95f * s,
                        endY = base.y
                    ),
                    start = Offset(base.x, base.y - 95f * s),
                    end = base,
                    strokeWidth = 6f * s,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbColor.copy(alpha = 0.55f), Color.Transparent),
                    center = base,
                    radius = 30f * s
                ),
                radius = 30f * s,
                center = base
            )
            drawCircle(orbColor, 11f * s, base)
            drawCircle(Color.White.copy(alpha = 0.85f), 4.5f * s, Offset(base.x - 3f * s, base.y - 3f * s))
        }
    }

    for (ghost in engine.afterimages) {
        drawables += (ghost.wx + ghost.wy - 0.02f) to {
            val tileW = metrics.tileW
            val t = (ghost.age / ghost.duration).coerceIn(0f, 1f)
            val pos = project(ghost.wx, ghost.wy, ghost.wz)
            val heroBmp = when (engine.heroClass) {
                HeroClass.KNIGHT -> assets.heroKnight
                HeroClass.MAGE -> assets.heroMage
                HeroClass.SHADOW -> assets.heroShadow
                HeroClass.PRIEST -> assets.heroPriest
            }
            drawSpriteGrounded(
                bitmap = heroBmp,
                groundCenter = Offset(pos.x, pos.y + tileW * 0.04f),
                targetHeight = tileW * 1.02f,
                scaleX = ghost.facingScaleX,
                alpha = (1f - t) * 0.54f,
                colorFilter = ColorFilter.tint(ghost.tintColor, BlendMode.SrcAtop)
            )
        }
    }

    for (m in engine.monsters) {
        drawables += (m.wx + m.wy) to {
            drawIsoMonster(m, engine.zone, currentDungeon, ::project, metrics, textMeasurer, assets)
        }
    }

    drawables += (engine.playerX + engine.playerY) to {
        drawIsoPlayer(engine, ::project, metrics, assets)
    }

    drawables.sortBy { it.first }
    for ((_, fn) in drawables) fn()

    // 4. Sweeping 3D Slash Arcs, Hit Impacts, 3D Particles & Projectiles
    renderSlashArcs(engine, ::project, metrics)
    renderImpacts(engine, ::project, metrics)
    renderParticles(engine, ::project, metrics)

    for (p in engine.projectiles) {
        val s = metrics.tileW / 180f
        val pos = project(p.wx, p.wy, p.wz)
        val tailPos = project(p.wx - p.vx * 0.04f, p.wy - p.vy * 0.04f, p.wz)
        drawLine(
            color = p.color.copy(alpha = 0.55f),
            start = tailPos,
            end = pos,
            strokeWidth = (p.radius * 26f * s).coerceAtLeast(6f),
            cap = StrokeCap.Round
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(p.color.copy(alpha = 0.6f), Color.Transparent),
                center = pos,
                radius = p.radius * 46f * s
            ),
            radius = p.radius * 46f * s,
            center = pos
        )
        drawCircle(p.color, p.radius * 20f * s, pos)
        drawCircle(Color.White, p.radius * 9f * s, pos)
    }

    // 5. Floating Damage / Loot Text with Shadow Contrast
    for (ft in engine.floatingTexts) {
        val pos = project(ft.wx, ft.wy, ft.wz)
        val alpha = (1f - (ft.age / ft.duration)).coerceIn(0f, 1f)
        val fontSize = if (ft.isCrit) 18.sp else 14.sp
        val shadowLayout = textMeasurer.measure(
            text = ft.text,
            style = TextStyle(fontSize = fontSize, fontWeight = FontWeight.ExtraBold, color = Color.Black.copy(alpha = alpha * 0.75f))
        )
        drawText(
            textLayoutResult = shadowLayout,
            topLeft = Offset(pos.x - shadowLayout.size.width * 0.5f + 1.5f, pos.y - shadowLayout.size.height * 0.5f + 1.5f)
        )
        val layout = textMeasurer.measure(
            text = ft.text,
            style = TextStyle(fontSize = fontSize, fontWeight = FontWeight.ExtraBold, color = ft.color.copy(alpha = alpha))
        )
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(pos.x - layout.size.width * 0.5f, pos.y - layout.size.height * 0.5f)
        )
    }

    // 6. Ambient Drifting Biome Particles (Snow / Embers / Fireflies / Golden Motes)
    drawBiomeParticles(engine, animTime, currentDungeon)
}

private fun selectTerrainTile(
    assets: EldoriaWorldAssets,
    zone: WorldZone,
    dungeon: SoloDungeon?,
    gx: Int,
    gy: Int,
    isEdge: Boolean,
    isRoad: Boolean
): ImageBitmap {
    if (isEdge) return assets.tileWallBorder
    if (dungeon != null) {
        return when (dungeon) {
            SoloDungeon.SHADOW_VAULT -> assets.tileDungeonShadow
            SoloDungeon.FROST_SANCTUM -> assets.tileFrostIce
            SoloDungeon.ANCIENT_SEALS -> assets.tileAshObsidian
        }
    }
    return when (zone) {
        WorldZone.VALENGRAD -> if (isRoad) assets.tileHubRoad else assets.tileHubStone
        WorldZone.WHISPER_WOODS -> {
            val hash = (gx * 7 + gy * 13) % 9
            if (hash == 0 || hash == 4 || abs(gx - 11) <= 1) assets.tileForestDirt else assets.tileForestGrass
        }
        WorldZone.FROST_PEAK -> assets.tileFrostIce
        WorldZone.ASH_CITADEL -> assets.tileAshObsidian
    }
}

private fun DrawScope.drawSpriteGrounded(
    bitmap: ImageBitmap,
    groundCenter: Offset,
    targetHeight: Float,
    flipHorizontal: Boolean = false,
    scaleX: Float = if (flipHorizontal) -1f else 1f,
    scaleY: Float = 1f,
    tiltDeg: Float = 0f,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null
) {
    val aspect = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
    val dstH = targetHeight.roundToInt().coerceAtLeast(16)
    val dstW = (targetHeight * aspect).roundToInt().coerceAtLeast(16)
    val left = (groundCenter.x - dstW * 0.5f).roundToInt()
    val top = (groundCenter.y - dstH).roundToInt()
    val clampedScaleY = scaleY.coerceIn(0.62f, 1.45f)
    val rawScaleX = if (abs(scaleX) < 0.14f) (if (scaleX < 0f) -0.14f else 0.14f) else scaleX
    val finalScaleX = rawScaleX / clampedScaleY
    val needsTransform = abs(finalScaleX - 1f) > 0.005f || abs(clampedScaleY - 1f) > 0.005f || abs(tiltDeg) > 0.1f

    if (needsTransform) {
        withTransform({
            if (abs(tiltDeg) > 0.1f) {
                rotate(degrees = tiltDeg, pivot = groundCenter)
            }
            scale(scaleX = finalScaleX, scaleY = clampedScaleY, pivot = groundCenter)
        }) {
            drawImage(
                image = bitmap,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(bitmap.width, bitmap.height),
                dstOffset = IntOffset(left, top),
                dstSize = IntSize(dstW, dstH),
                alpha = alpha,
                colorFilter = colorFilter
            )
        }
    } else {
        drawImage(
            image = bitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(bitmap.width, bitmap.height),
            dstOffset = IntOffset(left, top),
            dstSize = IntSize(dstW, dstH),
            alpha = alpha,
            colorFilter = colorFilter
        )
    }
}

private fun DrawScope.drawIsoProp(
    prop: IsoProp,
    project: (Float, Float, Float) -> Offset,
    metrics: IsoMetrics,
    animTime: Float,
    textMeasurer: TextMeasurer,
    assets: EldoriaWorldAssets
) {
    val base = project(prop.wx, prop.wy, prop.wz)
    val tileW = metrics.tileW
    val s = tileW / 180f
    var labelYOffset = -tileW * 0.9f

    when (prop.type) {
        PropType.PINE_TREE -> {
            drawOval(Color.Black.copy(alpha = 0.35f), Offset(base.x - tileW * 0.24f, base.y - tileW * 0.11f), Size(tileW * 0.48f, tileW * 0.22f))
            drawSpriteGrounded(assets.propPine, Offset(base.x, base.y + tileW * 0.04f), tileW * 1.45f)
            labelYOffset = -tileW * 1.48f
        }
        PropType.OAK_TREE -> {
            drawOval(Color.Black.copy(alpha = 0.36f), Offset(base.x - tileW * 0.26f, base.y - tileW * 0.12f), Size(tileW * 0.52f, tileW * 0.24f))
            drawSpriteGrounded(assets.propOak, Offset(base.x, base.y + tileW * 0.04f), tileW * 1.52f)
            labelYOffset = -tileW * 1.55f
        }
        PropType.STONE_PILLAR -> {
            drawOval(Color.Black.copy(alpha = 0.35f), Offset(base.x - tileW * 0.22f, base.y - tileW * 0.10f), Size(tileW * 0.44f, tileW * 0.20f))
            drawSpriteGrounded(
                bitmap = assets.propRock,
                groundCenter = Offset(base.x, base.y + tileW * 0.05f),
                targetHeight = tileW * 1.05f,
                colorFilter = ColorFilter.tint(Color(0xFF94A3B8), BlendMode.Modulate)
            )
            labelYOffset = -tileW * 1.08f
        }
        PropType.CASTLE_ARCH -> {
            drawOval(Color.Black.copy(alpha = 0.38f), Offset(base.x - tileW * 0.46f, base.y - tileW * 0.14f), Size(tileW * 0.92f, tileW * 0.28f))
            drawSpriteGrounded(
                bitmap = assets.propArch,
                groundCenter = Offset(base.x, base.y + tileW * 0.12f),
                targetHeight = tileW * 1.65f,
                colorFilter = ColorFilter.tint(Color(0xFFB4C0D4), BlendMode.Modulate)
            )
            labelYOffset = -tileW * 1.65f
        }
        PropType.CASTLE_WALL -> {
            drawOval(Color.Black.copy(alpha = 0.32f), Offset(base.x - tileW * 0.42f, base.y - tileW * 0.12f), Size(tileW * 0.84f, tileW * 0.24f))
            drawSpriteGrounded(
                bitmap = assets.propCastleWall,
                groundCenter = Offset(base.x, base.y + tileW * 0.10f),
                targetHeight = tileW * 1.15f,
                colorFilter = ColorFilter.tint(Color(0xFFA7B3C7), BlendMode.Modulate)
            )
        }
        PropType.BANNER -> {
            drawOval(Color.Black.copy(alpha = 0.28f), Offset(base.x - tileW * 0.12f, base.y - tileW * 0.06f), Size(tileW * 0.24f, tileW * 0.12f))
            drawSpriteGrounded(assets.propBanner, Offset(base.x, base.y + tileW * 0.03f), tileW * 1.05f)
        }
        PropType.LIGHTPOST -> {
            val flicker = 0.82f + 0.18f * sin(animTime * 7f + prop.wx)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFBBF24).copy(alpha = 0.26f * flicker), Color.Transparent),
                    center = base,
                    radius = tileW * 0.72f
                ),
                radius = tileW * 0.72f,
                center = base
            )
            drawSpriteGrounded(assets.propLightpost, Offset(base.x, base.y + tileW * 0.03f), tileW * 1.25f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.75f * flicker), Color.Transparent),
                    center = Offset(base.x, base.y - tileW * 1.05f),
                    radius = tileW * 0.34f
                ),
                radius = tileW * 0.34f,
                center = Offset(base.x, base.y - tileW * 1.05f)
            )
        }
        PropType.PORTAL_RING -> {
            val pulse = 0.86f + 0.14f * sin(animTime * 4f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF38D9E8).copy(alpha = 0.42f * pulse), Color.Transparent),
                    center = base,
                    radius = tileW * 0.62f
                ),
                topLeft = Offset(base.x - tileW * 0.62f, base.y - metrics.tileH * 0.62f),
                size = Size(tileW * 1.24f, metrics.tileH * 1.24f)
            )
            drawOval(
                color = Color(0xFF38D9E8),
                topLeft = Offset(base.x - tileW * 0.44f, base.y - metrics.tileH * 0.44f),
                size = Size(tileW * 0.88f, metrics.tileH * 0.88f),
                style = Stroke(width = 4.5f * s)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF67E8F9).copy(alpha = 0.55f), Color(0xFF0284C7).copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(base.x, base.y - tileW * 0.45f),
                    radius = tileW * 0.44f * pulse
                ),
                radius = tileW * 0.44f * pulse,
                center = Offset(base.x, base.y - tileW * 0.45f)
            )
            drawCircle(
                color = Color(0xFFE0F2FE),
                radius = tileW * 0.18f,
                center = Offset(base.x, base.y - tileW * 0.46f + sin(animTime * 3.5f) * 5f * s),
                style = Stroke(width = 3f * s)
            )
            labelYOffset = -tileW * 0.98f
        }
        PropType.FORGE_ANVIL -> {
            val glow = 0.72f + 0.28f * sin(animTime * 8f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF97316).copy(alpha = 0.35f * glow), Color.Transparent),
                    center = base,
                    radius = tileW * 0.68f
                ),
                radius = tileW * 0.68f,
                center = base
            )
            drawOval(Color.Black.copy(alpha = 0.45f), Offset(base.x - 32f * s, base.y - 14f * s), Size(64f * s, 28f * s))
            // Stone hearth base + iron anvil silhouette
            drawRect(Color(0xFF334155), Offset(base.x - 24f * s, base.y - 36f * s), Size(48f * s, 32f * s))
            drawRect(Color(0xFF1E293B), Offset(base.x - 30f * s, base.y - 46f * s), Size(60f * s, 14f * s))
            drawCircle(Color(0xFFF97316).copy(alpha = glow), 16f * s, Offset(base.x, base.y - 52f * s))
            drawCircle(Color(0xFFFDE047).copy(alpha = glow), 8f * s, Offset(base.x, base.y - 54f * s))
            labelYOffset = -tileW * 0.8f
        }
        PropType.ICE_CRYSTAL -> {
            drawOval(Color.Black.copy(alpha = 0.35f), Offset(base.x - tileW * 0.22f, base.y - tileW * 0.1f), Size(tileW * 0.44f, tileW * 0.2f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.3f), Color.Transparent),
                    center = Offset(base.x, base.y - tileW * 0.35f),
                    radius = tileW * 0.5f
                ),
                radius = tileW * 0.5f,
                center = Offset(base.x, base.y - tileW * 0.35f)
            )
            drawSpriteGrounded(
                bitmap = assets.propRock,
                groundCenter = Offset(base.x, base.y + tileW * 0.04f),
                targetHeight = tileW * 1.1f,
                colorFilter = ColorFilter.tint(Color(0xFF7DD3FC), BlendMode.Modulate)
            )
            val shard = Path().apply {
                moveTo(base.x, base.y - tileW * 0.95f)
                lineTo(base.x + tileW * 0.14f, base.y - tileW * 0.3f)
                lineTo(base.x, base.y - tileW * 0.05f)
                lineTo(base.x - tileW * 0.14f, base.y - tileW * 0.3f)
                close()
            }
            drawPath(shard, Color(0xFFBAE6FD).copy(alpha = 0.42f))
        }
        PropType.LAVA_BRAZIER -> {
            val flicker = 0.8f + 0.2f * sin(animTime * 9f + prop.wx)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF97316).copy(alpha = 0.38f * flicker), Color.Transparent),
                    center = base,
                    radius = tileW * 0.65f
                ),
                radius = tileW * 0.65f,
                center = base
            )
            drawOval(Color.Black.copy(alpha = 0.45f), Offset(base.x - 26f * s, base.y - 12f * s), Size(52f * s, 24f * s))
            drawRect(Color(0xFF1F2937), Offset(base.x - 16f * s, base.y - 52f * s), Size(32f * s, 48f * s))
            drawRect(Color(0xFF475569), Offset(base.x - 22f * s, base.y - 58f * s), Size(44f * s, 10f * s))
            drawCircle(Color(0xFFEA580C), 20f * s * flicker, Offset(base.x, base.y - 68f * s))
            drawCircle(Color(0xFFFACC15), 11f * s * flicker, Offset(base.x, base.y - 72f * s))
            labelYOffset = -tileW * 0.78f
        }
        PropType.NPC_ELDER -> {
            drawOval(Color.Black.copy(alpha = 0.4f), Offset(base.x - tileW * 0.2f, base.y - tileW * 0.09f), Size(tileW * 0.4f, tileW * 0.18f))
            drawOval(Color(0xFF38BDF8).copy(alpha = 0.45f), Offset(base.x - tileW * 0.24f, base.y - tileW * 0.11f), Size(tileW * 0.48f, tileW * 0.22f), style = Stroke(width = 2.5f * s))
            drawSpriteGrounded(assets.heroMage, Offset(base.x, base.y + tileW * 0.04f), tileW * 0.92f)
            // Golden quest marker diamond above NPC
            val qBob = sin(animTime * 4f) * 5f * s
            drawCircle(Color(0xFFE4B858), 7f * s, Offset(base.x, base.y - tileW * 1.02f + qBob))
            labelYOffset = -tileW * 1.12f
        }
        PropType.NPC_SMITH -> {
            drawOval(Color.Black.copy(alpha = 0.4f), Offset(base.x - tileW * 0.2f, base.y - tileW * 0.09f), Size(tileW * 0.4f, tileW * 0.18f))
            drawSpriteGrounded(
                bitmap = assets.heroKnight,
                groundCenter = Offset(base.x, base.y + tileW * 0.04f),
                targetHeight = tileW * 0.9f,
                flipHorizontal = true,
                colorFilter = ColorFilter.tint(Color(0xFFFDBA74), BlendMode.Modulate)
            )
            labelYOffset = -tileW * 1.02f
        }
        PropType.NPC_GUARD -> {
            drawOval(Color.Black.copy(alpha = 0.38f), Offset(base.x - tileW * 0.19f, base.y - tileW * 0.08f), Size(tileW * 0.38f, tileW * 0.16f))
            drawSpriteGrounded(
                bitmap = assets.heroKnight,
                groundCenter = Offset(base.x, base.y + tileW * 0.04f),
                targetHeight = tileW * 0.88f,
                flipHorizontal = prop.wx > 11f,
                colorFilter = ColorFilter.tint(Color(0xFFCBD5E1), BlendMode.Modulate)
            )
            labelYOffset = -tileW * 0.98f
        }
    }

    if (prop.label.isNotEmpty()) {
        val layout = textMeasurer.measure(
            text = prop.label,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC))
        )
        val lx = base.x - layout.size.width * 0.5f
        val ly = base.y + labelYOffset - layout.size.height
        drawRoundRect(
            color = Color(0xFF0A0E17).copy(alpha = 0.72f),
            topLeft = Offset(lx - 8f, ly - 3f),
            size = Size(layout.size.width + 16f, layout.size.height + 6f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
        )
        drawText(textLayoutResult = layout, topLeft = Offset(lx, ly))
    }
}

private fun DrawScope.drawIsoMonster(
    m: MonsterEntity,
    zone: WorldZone,
    dungeon: SoloDungeon?,
    project: (Float, Float, Float) -> Offset,
    metrics: IsoMetrics,
    textMeasurer: TextMeasurer,
    assets: EldoriaWorldAssets
) {
    val tileW = metrics.tileW
    val s = tileW / 180f
    val strideZ = when {
        m.isDummy -> 0f
        m.isMoving -> abs(sin(m.animPhase * 2.1f)) * 0.11f
        else -> abs(sin(m.animPhase)) * 0.035f
    }
    val ground = project(m.wx, m.wy, 0f)
    val bodyBase = project(m.wx, m.wy, m.wz + strideZ)
    val scale = if (m.isBoss) 1.38f else 1.0f
    val heightShadowFactor = (1f / (1f + (m.wz + strideZ) * 0.55f)).coerceIn(0.42f, 1f)

    // Ground-pinned 3D shadow (shrinks & softens as monster jumps/knocks up)
    drawOval(
        color = Color.Black.copy(alpha = 0.45f * heightShadowFactor),
        topLeft = Offset(
            ground.x - tileW * 0.24f * scale * heightShadowFactor,
            ground.y - tileW * 0.11f * scale * heightShadowFactor
        ),
        size = Size(
            tileW * 0.48f * scale * heightShadowFactor,
            tileW * 0.22f * scale * heightShadowFactor
        )
    )

    // Boss arcane ground circle
    if (m.isBoss) {
        val pulse = 0.88f + 0.12f * sin(m.animPhase * 1.4f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(m.accentColor.copy(alpha = 0.3f), Color.Transparent),
                center = ground,
                radius = tileW * 0.48f * pulse
            ),
            topLeft = Offset(ground.x - tileW * 0.48f * pulse, ground.y - metrics.tileH * 0.48f * pulse),
            size = Size(tileW * 0.96f * pulse, metrics.tileH * 0.96f * pulse)
        )
        drawOval(
            color = m.accentColor.copy(alpha = 0.75f),
            topLeft = Offset(ground.x - tileW * 0.38f, ground.y - metrics.tileH * 0.38f),
            size = Size(tileW * 0.76f, metrics.tileH * 0.76f),
            style = Stroke(width = 3f * s)
        )
    }

    val tint = when {
        m.hitFlash > 0.25f -> ColorFilter.tint(Color(0xFFFFCCCC), BlendMode.Plus)
        m.freezeTimer > 0f -> ColorFilter.tint(Color(0xFF7DD3FC), BlendMode.Modulate)
        m.burnTimer > 0f -> ColorFilter.tint(Color(0xFFFDBA74), BlendMode.Modulate)
        else -> null
    }

    val spriteH = tileW * (if (m.isBoss) 1.32f else 0.94f)
    if (m.isDummy) {
        val wobble = if (m.hitFlash > 0.1f) sin(m.animPhase * 18f) * 5f * m.hitFlash else 0f
        withTransform({
            rotate(degrees = wobble, pivot = ground)
            scale(scaleX = 1f / m.squashY, scaleY = m.squashY, pivot = ground)
        }) {
            drawRect(Color(0xFF5C3A21), Offset(ground.x - 6f * s, ground.y - 76f * s), Size(12f * s, 76f * s))
            drawRect(Color(0xFF784B2A), Offset(ground.x - 32f * s, ground.y - 62f * s), Size(64f * s, 10f * s))
            drawRect(Color(0xFFD6B37C), Offset(ground.x - 18f * s, ground.y - 74f * s), Size(36f * s, 44f * s))
            drawCircle(Color(0xFF991B1B), 13f * s, Offset(ground.x, ground.y - 54f * s))
            drawCircle(Color(0xFFE4B858), 6f * s, Offset(ground.x, ground.y - 54f * s))
            drawCircle(Color(0xFFE5C48F), 13f * s, Offset(ground.x, ground.y - 90f * s))
        }
    } else {
        val (mobBmp, biomeTint) = selectMonsterSprite(assets, m, zone, dungeon)
        val effectiveFilter = tint ?: biomeTint?.let { ColorFilter.tint(it, BlendMode.Modulate) }
        val signDir = if (m.facingScreenX < 0f) -1f else 1f
        val leanDeg = when {
            m.attackAnimTimer > 0f -> 11f * signDir
            m.isMoving -> 5f * signDir
            else -> 0f
        }
        drawSpriteGrounded(
            bitmap = mobBmp,
            groundCenter = Offset(bodyBase.x, bodyBase.y + tileW * 0.04f),
            targetHeight = spriteH,
            scaleX = m.facingScreenX,
            scaleY = m.squashY,
            tiltDeg = leanDeg,
            colorFilter = effectiveFilter
        )
    }

    val topY = bodyBase.y - spriteH - 12f * s
    if (m.staggerTimer > 0f) {
        drawCircle(Color(0xFFFACC15), 7f * s, Offset(bodyBase.x - 16f * s, topY - 12f * s))
        drawCircle(Color(0xFFFACC15), 7f * s, Offset(bodyBase.x + 16f * s, topY - 12f * s))
    }

    // Crisp HP & Stagger bar following 3D height
    val barW = if (m.isBoss) 118f * s else 78f * s
    val barH = if (m.isBoss) 9f * s else 7f * s
    val barTop = topY - 8f * s
    drawRoundRect(
        color = Color(0xFF0B1120).copy(alpha = 0.88f),
        topLeft = Offset(bodyBase.x - barW * 0.5f - 2f, barTop - 2f),
        size = Size(barW + 4f, barH + (if (m.isBoss) 9f * s else 4f)),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
    )
    val hpRatio = (m.hp / m.maxHp).coerceIn(0f, 1f)
    drawRect(
        color = if (m.isBoss) Color(0xFFF59E0B) else Color(0xFFEF4444),
        topLeft = Offset(bodyBase.x - barW * 0.5f, barTop),
        size = Size(barW * hpRatio, barH)
    )
    if (m.isBoss) {
        val stagRatio = (m.stagger / m.maxStagger).coerceIn(0f, 1f)
        drawRect(Color(0xFFFACC15), Offset(bodyBase.x - barW * 0.5f, barTop + barH + 2f), Size(barW * stagRatio, 4.5f * s))
    }

    val label = textMeasurer.measure(
        text = m.nameTr,
        style = TextStyle(
            fontSize = if (m.isBoss) 12.sp else 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (m.isBoss) Color(0xFFFDE68A) else Color(0xFFF1F5F9)
        )
    )
    drawText(
        textLayoutResult = label,
        topLeft = Offset(bodyBase.x - label.size.width * 0.5f, barTop - label.size.height - 4f)
    )
}

private fun selectMonsterSprite(
    assets: EldoriaWorldAssets,
    m: MonsterEntity,
    zone: WorldZone,
    dungeon: SoloDungeon?
): Pair<ImageBitmap, Color?> {
    if (m.isBoss) {
        return when {
            dungeon == SoloDungeon.SHADOW_VAULT -> assets.mobDemon to Color(0xFFC084FC)
            dungeon == SoloDungeon.FROST_SANCTUM -> assets.mobDragon to Color(0xFF7DD3FC)
            dungeon == SoloDungeon.ANCIENT_SEALS -> assets.mobDragon to null
            zone == WorldZone.WHISPER_WOODS -> assets.mobYeti to Color(0xFF86EFAC)
            zone == WorldZone.FROST_PEAK -> assets.mobDragon to Color(0xFF93C5FD)
            else -> assets.mobDragon to null
        }
    }
    return when {
        dungeon == SoloDungeon.SHADOW_VAULT -> assets.mobGoblin to Color(0xFFC4B5FD)
        dungeon == SoloDungeon.FROST_SANCTUM || zone == WorldZone.FROST_PEAK -> assets.mobYeti to null
        dungeon == SoloDungeon.ANCIENT_SEALS || zone == WorldZone.ASH_CITADEL -> assets.mobDemon to null
        m.nameTr.contains("Kurt", ignoreCase = true) -> assets.mobGoblin to Color(0xFF94A3B8)
        else -> assets.mobGoblin to null
    }
}

private fun DrawScope.drawIsoPlayer(
    engine: EldoriaWorldEngine,
    project: (Float, Float, Float) -> Offset,
    metrics: IsoMetrics,
    assets: EldoriaWorldAssets
) {
    val tileW = metrics.tileW
    val s = tileW / 180f
    val animTime = engine.animTime
    val ground = project(engine.playerX, engine.playerY, 0f)
    val idleBreath = if (engine.isPlayerMoving || engine.playerZ > 0.02f) 0f else sin(animTime * 2.8f) * 0.02f
    val bodyPos = project(engine.playerX, engine.playerY, engine.playerZ + idleBreath)
    val accent = engine.heroClass.accentColor
    val heightShadowFactor = (1f / (1f + engine.playerZ * 0.65f)).coerceIn(0.45f, 1f)

    // Ground-pinned Drop Shadow + Class Ground Rune Ring (scales dynamically with 3D jump height)
    drawOval(
        color = Color.Black.copy(alpha = 0.48f * heightShadowFactor),
        topLeft = Offset(
            ground.x - tileW * 0.22f * heightShadowFactor,
            ground.y - tileW * 0.1f * heightShadowFactor
        ),
        size = Size(tileW * 0.44f * heightShadowFactor, tileW * 0.2f * heightShadowFactor)
    )
    drawOval(
        color = accent.copy(alpha = 0.72f),
        topLeft = Offset(ground.x - tileW * 0.28f, ground.y - metrics.tileH * 0.28f),
        size = Size(tileW * 0.56f, metrics.tileH * 0.56f),
        style = Stroke(width = 3f * s)
    )
    if (engine.autoHuntEnabled) {
        val pulse = 1f + 0.1f * sin(animTime * 6f)
        drawOval(
            color = Color(0xFF38D9E8).copy(alpha = 0.75f),
            topLeft = Offset(ground.x - tileW * 0.35f * pulse, ground.y - metrics.tileH * 0.35f * pulse),
            size = Size(tileW * 0.7f * pulse, metrics.tileH * 0.7f * pulse),
            style = Stroke(width = 2.5f * s)
        )
    }

    // Active rune weapon aura behind hero
    if (engine.runeElement != RuneElement.NONE) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(engine.runeElement.color.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(bodyPos.x, bodyPos.y - tileW * 0.48f),
                radius = tileW * 0.54f
            ),
            radius = tileW * 0.54f,
            center = Offset(bodyPos.x, bodyPos.y - tileW * 0.48f)
        )
    }

    val heroBmp = when (engine.heroClass) {
        HeroClass.KNIGHT -> assets.heroKnight
        HeroClass.MAGE -> assets.heroMage
        HeroClass.SHADOW -> assets.heroShadow
        HeroClass.PRIEST -> assets.heroPriest
    }

    // 3D animated Hero sprite (smooth turnaround scaleX, jump/land squashY, sprint/attack leanDeg)
    drawSpriteGrounded(
        bitmap = heroBmp,
        groundCenter = Offset(bodyPos.x, bodyPos.y + tileW * 0.04f),
        targetHeight = tileW * 1.02f,
        scaleX = engine.playerScaleX,
        scaleY = engine.playerSquashY,
        tiltDeg = engine.playerLeanDeg
    )

    // Active Shield Bubble tracks 3D body height
    if (engine.shield > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF38D9E8).copy(alpha = 0.08f), Color(0xFF38D9E8).copy(alpha = 0.32f)),
                center = Offset(bodyPos.x, bodyPos.y - tileW * 0.48f),
                radius = tileW * 0.56f
            ),
            radius = tileW * 0.56f,
            center = Offset(bodyPos.x, bodyPos.y - tileW * 0.48f)
        )
        drawCircle(
            color = Color(0xFF38D9E8).copy(alpha = 0.78f),
            radius = tileW * 0.56f,
            center = Offset(bodyPos.x, bodyPos.y - tileW * 0.48f),
            style = Stroke(width = 2.5f * s)
        )
    }
}

private fun DrawScope.renderSlashArcs(
    engine: EldoriaWorldEngine,
    project: (Float, Float, Float) -> Offset,
    metrics: IsoMetrics
) {
    val s = metrics.tileW / 180f
    for (arc in engine.slashArcs) {
        val t = (arc.age / arc.duration).coerceIn(0f, 1f)
        val alpha = (1f - t * t).coerceIn(0f, 1f)
        val center = project(arc.wx, arc.wy, arc.wz)
        val screenAngleDeg = Math.toDegrees(atan2Screen(arc.facingAngle)).toFloat()
        val rx = arc.radius * metrics.tileW * 0.46f
        val ry = rx * 0.56f

        when (arc.style) {
            SlashStyle.ARC_CW, SlashStyle.ARC_CCW -> {
                val dir = if (arc.style == SlashStyle.ARC_CW) 1f else -1f
                val startDeg = screenAngleDeg - 75f * dir + (t * 65f * dir)
                val sweepDeg = 125f * dir * (1f - t * 0.25f)
                // Outer colored slash trail
                drawArc(
                    color = arc.color.copy(alpha = alpha * 0.65f),
                    startAngle = startDeg,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(center.x - rx, center.y - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = (18f * s * (1f - t * 0.45f)).coerceAtLeast(3f), cap = StrokeCap.Round)
                )
                // Inner white hot blade edge
                drawArc(
                    color = Color.White.copy(alpha = alpha * 0.92f),
                    startAngle = startDeg + 10f * dir,
                    sweepAngle = sweepDeg * 0.8f,
                    useCenter = false,
                    topLeft = Offset(center.x - rx * 0.96f, center.y - ry * 0.96f),
                    size = Size(rx * 1.92f, ry * 1.92f),
                    style = Stroke(width = (6.5f * s * (1f - t * 0.5f)).coerceAtLeast(1.8f), cap = StrokeCap.Round)
                )
            }
            SlashStyle.WHIRLWIND -> {
                val spinStart = screenAngleDeg + t * 440f
                drawArc(
                    color = arc.color.copy(alpha = alpha * 0.72f),
                    startAngle = spinStart,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(center.x - rx, center.y - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = (16f * s * (1f - t * 0.35f)).coerceAtLeast(3f), cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color.White.copy(alpha = alpha * 0.9f),
                    startAngle = spinStart + 40f,
                    sweepAngle = 200f,
                    useCenter = false,
                    topLeft = Offset(center.x - rx * 0.88f, center.y - ry * 0.88f),
                    size = Size(rx * 1.76f, ry * 1.76f),
                    style = Stroke(width = (6f * s).coerceAtLeast(1.8f), cap = StrokeCap.Round)
                )
            }
            SlashStyle.THRUST -> {
                val tipX = arc.wx + cos(arc.facingAngle) * arc.radius * (0.4f + 0.8f * t)
                val tipY = arc.wy + sin(arc.facingAngle) * arc.radius * (0.4f + 0.8f * t)
                val tip = project(tipX, tipY, arc.wz)
                drawLine(
                    color = arc.color.copy(alpha = alpha * 0.75f),
                    start = center,
                    end = tip,
                    strokeWidth = (18f * s * (1f - t * 0.5f)).coerceAtLeast(3f),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = alpha * 0.95f),
                    start = center,
                    end = tip,
                    strokeWidth = (7f * s * (1f - t * 0.6f)).coerceAtLeast(1.8f),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = alpha * 0.8f), arc.color.copy(alpha = alpha * 0.45f), Color.Transparent),
                        center = tip,
                        radius = 30f * s
                    ),
                    radius = 30f * s,
                    center = tip
                )
            }
        }
    }
}

private fun DrawScope.renderImpacts(
    engine: EldoriaWorldEngine,
    project: (Float, Float, Float) -> Offset,
    metrics: IsoMetrics
) {
    val s = metrics.tileW / 180f
    for (imp in engine.impacts) {
        val t = (imp.age / imp.duration).coerceIn(0f, 1f)
        val alpha = (1f - t).coerceIn(0f, 1f)
        val pos = project(imp.wx, imp.wy, imp.wz)
        val baseRad = 38f * s * imp.intensity * (0.45f + 0.85f * t)

        // Glowing hit flash halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = alpha * 0.88f), imp.color.copy(alpha = alpha * 0.55f), Color.Transparent),
                center = pos,
                radius = baseRad.coerceAtLeast(4f)
            ),
            radius = baseRad.coerceAtLeast(4f),
            center = pos
        )

        // 8-point dynamic anime/ARPG hit starburst spikes
        val spikeCount = 8
        for (i in 0 until spikeCount) {
            val ang = imp.rotationSeed + i * (PI.toFloat() * 2f / spikeCount)
            val spikeLen = baseRad * (if (i % 2 == 0) 1.25f else 0.78f)
            val innerLen = baseRad * 0.22f
            val sx = pos.x + cos(ang) * innerLen
            val sy = pos.y + sin(ang) * innerLen
            val ex = pos.x + cos(ang) * spikeLen
            val ey = pos.y + sin(ang) * spikeLen
            drawLine(
                color = if (i % 2 == 0) Color.White.copy(alpha = alpha * 0.92f) else imp.color.copy(alpha = alpha * 0.85f),
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = (4.2f * s * imp.intensity * (1f - t * 0.6f)).coerceAtLeast(1.5f),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.renderParticles(
    engine: EldoriaWorldEngine,
    project: (Float, Float, Float) -> Offset,
    metrics: IsoMetrics
) {
    val s = metrics.tileW / 180f
    for (p in engine.particles) {
        val t = (p.age / p.duration).coerceIn(0f, 1f)
        val alpha = (1f - t * t).coerceIn(0f, 1f)
        val pos = project(p.wx, p.wy, p.wz)
        val tail = project(p.wx - p.vx * 0.028f, p.wy - p.vy * 0.028f, (p.wz - p.vz * 0.028f).coerceAtLeast(0f))
        val rad = (p.size * s * (1f - t * 0.45f)).coerceAtLeast(1.5f)
        drawLine(
            color = p.color.copy(alpha = alpha * 0.65f),
            start = tail,
            end = pos,
            strokeWidth = rad * 1.3f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = p.color.copy(alpha = alpha),
            radius = rad,
            center = pos
        )
    }
}

private fun atan2Screen(worldAngle: Float): Double {
    val wx = cos(worldAngle.toDouble())
    val wy = sin(worldAngle.toDouble())
    val sx = wx - wy
    val sy = (wx + wy) * 0.5
    return kotlin.math.atan2(sy, sx)
}

private fun DrawScope.drawBiomeParticles(
    engine: EldoriaWorldEngine,
    animTime: Float,
    dungeon: SoloDungeon?
) {
    val particleColor = when {
        dungeon == SoloDungeon.SHADOW_VAULT -> Color(0xFFC084FC)
        dungeon == SoloDungeon.FROST_SANCTUM -> Color(0xFFE0F2FE)
        dungeon == SoloDungeon.ANCIENT_SEALS -> Color(0xFFF97316)
        engine.zone == WorldZone.VALENGRAD -> Color(0xFFFDE68A)
        engine.zone == WorldZone.WHISPER_WOODS -> Color(0xFF6EE7B7)
        engine.zone == WorldZone.FROST_PEAK -> Color(0xFFE0F2FE)
        else -> Color(0xFFFB923C)
    }
    val fallDown = engine.zone == WorldZone.FROST_PEAK || dungeon == SoloDungeon.FROST_SANCTUM
    for (i in 0 until 18) {
        val seed = i * 37.7f
        val px = ((sin(seed + animTime * (0.25f + (i % 3) * 0.08f)) * 0.5f + 0.5f) * size.width)
        val rawY = ((seed * 0.13f + animTime * (if (fallDown) 0.09f else -0.07f)) % 1f)
        val py = (if (rawY < 0f) rawY + 1f else rawY) * size.height
        val alpha = 0.25f + 0.35f * abs(sin(animTime * 2.2f + i))
        drawCircle(
            color = particleColor.copy(alpha = alpha),
            radius = (2.5f + (i % 3) * 1.3f),
            center = Offset(px, py)
        )
    }
}
