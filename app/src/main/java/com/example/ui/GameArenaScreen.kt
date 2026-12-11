package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HeroCharacter
import com.example.data.InventoryItem
import com.example.data.ItemSlot
import com.example.data.PlayerAccount
import com.example.data.RuneElement
import com.example.data.SoloDungeon
import com.example.data.WorldZone
import com.example.data.skillsForClass
import com.example.game.EldoriaWorldEngine
import com.example.game.rememberEldoriaWorldAssets
import com.example.ui.theme.CitadelSurface
import com.example.ui.theme.EmberCrimson
import com.example.ui.theme.EmeraldLife
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RunicStone
import com.example.ui.theme.SealCyan
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class ArenaModal {
    NONE,
    BAG_AND_FORGE,
    WORLD_MAP,
    SOLO_DUNGEON,
    SKILLS_AND_GUILD
}

@Composable
fun GameArenaScreen(
    account: PlayerAccount?,
    hero: HeroCharacter,
    inventory: List<InventoryItem>,
    engine: EldoriaWorldEngine,
    statusBanner: String?,
    onDismissBanner: () -> Unit,
    onCombatRewards: (List<com.example.game.CombatRewardEvent>) -> Unit,
    onTravelZone: (WorldZone) -> Unit,
    onEnterDungeon: (SoloDungeon) -> Unit,
    onExitDungeon: () -> Unit,
    onUpgradeItem: (InventoryItem) -> Unit,
    onToggleEquip: (InventoryItem) -> Unit,
    onDrinkPotionItem: (InventoryItem) -> Unit,
    onBrewPotion: () -> Unit,
    onSellItem: (InventoryItem) -> Unit,
    onSocketRune: (RuneElement) -> Unit,
    onUpdateGuild: (String) -> Unit,
    onExitToHall: () -> Unit
) {
    val heroItems = remember(inventory, hero.id) { inventory.filter { it.heroId == hero.id } }
    val equippedPotion = remember(heroItems) { heroItems.firstOrNull { it.equipped && it.slotEnum() == ItemSlot.POTION } }
    val heroClass = hero.classEnum()
    val classSkills = remember(heroClass) { skillsForClass(heroClass) }

    var activeModal by remember { mutableStateOf(ArenaModal.NONE) }
    var hud by remember { mutableStateOf(engine.snapshotHud()) }
    var frameTick by remember { mutableLongStateOf(0L) }
    val textMeasurer = rememberTextMeasurer()
    val worldAssets = rememberEldoriaWorldAssets()

    BackHandler {
        if (activeModal != ArenaModal.NONE) {
            activeModal = ArenaModal.NONE
        } else {
            onExitToHall()
        }
    }

    // Keep hero stats synced with equipped gear & Firestore level
    LaunchedEffect(hero, heroItems) {
        val equipped = heroItems.filter { it.equipped }
        val wPower = equipped.filter { it.slotEnum() == ItemSlot.WEAPON }.sumOf { it.powerBonus.toInt() }
        val aPower = equipped.filter { it.slotEnum() == ItemSlot.ARMOR }.sumOf { it.powerBonus.toInt() }
        val pPower = equipped.firstOrNull { it.slotEnum() == ItemSlot.POTION }?.powerBonus?.toInt() ?: 0
        engine.configureHero(hero, wPower, aPower, pPower)
    }

    // 60fps Frame-Synced Game Loop
    LaunchedEffect(hero.id) {
        var lastNanos = 0L
        var hudAccum = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now

                val rewards = engine.step(dt)
                if (rewards.isNotEmpty()) {
                    onCombatRewards(rewards)
                }

                frameTick = now
                hudAccum += dt
                if (hudAccum >= 0.08f) {
                    hudAccum = 0f
                    hud = engine.snapshotHud()
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // 3D Isometric Game Canvas (Tap-to-move + 2-finger pinch-to-zoom)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { tapOffset ->
                        engine.handleMapTap(
                            tapOffset,
                            androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat())
                        )
                    }
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount >= 2) {
                                val zoomChange = event.calculateZoom()
                                if (zoomChange != 1f) {
                                    engine.adjustCameraZoom(zoomChange)
                                    event.changes.forEach { it.consume() }
                                }
                            } else if (pressedCount == 0) {
                                break
                            }
                        }
                    }
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            frameTick
            engine.render(this, textMeasurer, worldAssets)
        }

        // Top HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Hero Status Panel
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CitadelSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, heroClass.accentColor.copy(alpha = 0.55f)),
                    modifier = Modifier.widthIn(min = 190.dp, max = 250.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${hero.name} • Sv.${hero.level}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${hero.gold}G",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold
                            )
                        }

                        // HP Bar
                        LinearProgressIndicator(
                            progress = { (hud.hp.toFloat() / hud.maxHp.toFloat()).coerceIn(0f, 1f) },
                            color = EmeraldLife,
                            trackColor = ObsidianBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "HP ${hud.hp}/${hud.maxHp}" + if (hud.shield > 0) " (+${hud.shield})" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldLife
                            )
                            Text(
                                text = "${heroClass.resourceNameTr} ${hud.resource}",
                                style = MaterialTheme.typography.labelSmall,
                                color = heroClass.accentColor
                            )
                        }

                        // Class Resource Bar
                        LinearProgressIndicator(
                            progress = { (hud.resource.toFloat() / hud.maxResource.toFloat()).coerceIn(0f, 1f) },
                            color = heroClass.accentColor,
                            trackColor = ObsidianBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        // XP Bar
                        val xpNeed = hero.xpToNextLevel().coerceAtLeast(1L)
                        LinearProgressIndicator(
                            progress = { (hero.xp.toFloat() / xpNeed.toFloat()).coerceIn(0f, 1f) },
                            color = RoyalGold,
                            trackColor = ObsidianBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }

                // Top Right Action Buttons (Zone Map, Solo Dungeon, Bag/Equip, Skills/Guild, Exit)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CitadelSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, SealCyan.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeModal = ArenaModal.WORLD_MAP }
                            .testTag("zone_map_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Explore, contentDescription = "Bölgeler", tint = SealCyan, modifier = Modifier.size(17.dp))
                            Text(
                                text = hud.zoneTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (hud.dungeonRun != null) Color(0xFF3B1A5A) else CitadelSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.75f)),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeModal = ArenaModal.SOLO_DUNGEON }
                            .testTag("solo_dungeon_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = "Solo Zindan", tint = Color(0xFFC084FC))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CitadelSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeModal = ArenaModal.BAG_AND_FORGE }
                            .testTag("bag_forge_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Backpack, contentDescription = "Envanter ve Ekipman", tint = RoyalGold)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CitadelSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeModal = ArenaModal.SKILLS_AND_GUILD }
                            .testTag("skills_guild_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Shield, contentDescription = "Yetenek ve Lonca", tint = TextIvory)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CitadelSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onExitToHall() }
                            .testTag("exit_arena_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = "Kahraman Salonuna Dön", tint = TextMuted)
                        }
                    }
                }
            }

            // Camera Zoom Preset Toggle Pill (Yakın / Orta / Geniş)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CitadelSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            engine.cycleCameraZoom()
                            hud = engine.snapshotHud()
                        }
                        .testTag("camera_zoom_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Kamera Yakınlaştır",
                            tint = RoyalGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Kamera: ${hud.cameraZoomLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextIvory
                        )
                    }
                }
            }

            // Solo Dungeon Wave & Timer Banner
            hud.dungeonRun?.let { run ->
                val mm = run.elapsedSec / 60
                val ss = run.elapsedSec % 60
                val timeStr = "%02d:%02d".format(mm, ss)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CitadelSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.5.dp, if (run.completed) RoyalGold else run.dungeon.accentColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dungeon_wave_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (run.completed) {
                                    "${run.dungeon.titleTr} TEMİZLENDİ!"
                                } else {
                                    "${run.dungeon.titleTr} • Dalga ${run.currentWave}/${run.totalWaves}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (run.completed) RoyalGold else run.dungeon.accentColor
                            )
                            Text(
                                text = if (run.completed) {
                                    "Süre $timeStr • Ödüller çantana eklendi"
                                } else {
                                    "Kalan Düşman: ${run.enemiesRemaining} • Süre: $timeStr"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextIvory
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = (if (run.completed) RoyalGold else EmberCrimson).copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, if (run.completed) RoyalGold else EmberCrimson),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onExitDungeon() }
                                .testTag("exit_dungeon_button")
                        ) {
                            Text(
                                text = if (run.completed) "Tamamla & Çık" else "Çık",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (run.completed) RoyalGold else EmberCrimson,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Target / Boss HP & Stagger HUD
            if (hud.targetName != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CitadelSurface.copy(alpha = 0.9f),
                    border = BorderStroke(
                        1.dp,
                        if (hud.targetIsBoss) RoyalGold else EmberCrimson.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(min = 220.dp, max = 320.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = hud.targetName!!,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hud.targetIsBoss) RoyalGold else TextIvory
                            )
                            Text(
                                text = "${hud.targetHp}/${hud.targetMaxHp}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (hud.targetHp.toFloat() / hud.targetMaxHp.toFloat()).coerceIn(0f, 1f) },
                            color = if (hud.targetIsBoss) RoyalGold else EmberCrimson,
                            trackColor = ObsidianBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        LinearProgressIndicator(
                            progress = { (hud.targetStagger / hud.targetMaxStagger.coerceAtLeast(1f)).coerceIn(0f, 1f) },
                            color = Color(0xFFFACC15),
                            trackColor = ObsidianBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            if (hud.autoHuntEnabled) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = SealCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SealCyan),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(100.dp))
                        .clickable {
                            if (engine.zone.isSafeHub) {
                                activeModal = ArenaModal.WORLD_MAP
                            }
                        }
                        .testTag("auto_hunt_status_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = SealCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "OTO AV • ${hud.autoHuntStatus}",
                            style = MaterialTheme.typography.labelLarge,
                            color = SealCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (statusBanner != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CitadelSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable { onDismissBanner() }
                ) {
                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.labelLarge,
                        color = RoyalGold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Contextual Interaction Prompts (Portal / Blacksmith)
        if (hud.nearPortal || hud.nearSmith) {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = CitadelSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, if (hud.nearPortal) SealCyan else RoyalGold),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 145.dp)
                    .clickable {
                        activeModal = if (hud.nearPortal) ArenaModal.WORLD_MAP else ArenaModal.BAG_AND_FORGE
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (hud.nearPortal) Icons.Rounded.Explore else Icons.Rounded.Hardware,
                        contentDescription = null,
                        tint = if (hud.nearPortal) SealCyan else RoyalGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (hud.nearPortal) "Portalı Aç (Bölge Seç)" else "Demirci Torin (+12 Yükselt & Rün)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextIvory
                    )
                }
            }
        }

        // Bottom-Left: Virtual Analog Joystick
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 20.dp, bottom = 22.dp)
        ) {
            VirtualJoystick(
                accentColor = heroClass.accentColor,
                onMove = { jx, jy ->
                    engine.joyX = jx
                    engine.joyY = jy
                }
            )
        }

        // Bottom-Right: Auto-Hunt + Attack + Dash + Potion + 4 Class Skills
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Auto-Hunt Toggle Pill (48dp min touch target)
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (hud.autoHuntEnabled) SealCyan.copy(alpha = 0.24f) else CitadelSurface.copy(alpha = 0.9f),
                border = BorderStroke(
                    width = if (hud.autoHuntEnabled) 2.dp else 1.dp,
                    color = if (hud.autoHuntEnabled) SealCyan else SlateBorder
                ),
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .clickable { engine.toggleAutoHunt() }
                    .testTag("auto_hunt_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Otomatik Avlanma",
                        tint = if (hud.autoHuntEnabled) SealCyan else RoyalGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (hud.autoHuntEnabled) "OTO AV: AÇIK" else "OTO AV",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hud.autoHuntEnabled) SealCyan else TextIvory
                    )
                }
            }

            // Top row of 4 class skills
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                classSkills.forEachIndexed { idx, spec ->
                    val cd = hud.skillCooldowns.getOrElse(idx) { 0f }
                    val canPay = hud.resource >= spec.resourceCost && cd <= 0f
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (canPay) CitadelSurface.copy(alpha = 0.92f) else ObsidianBg.copy(alpha = 0.8f),
                        border = BorderStroke(
                            1.5.dp,
                            if (canPay) spec.color else SlateBorder
                        ),
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { engine.castSkill(idx) }
                            .testTag("skill_button_$idx")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (cd > 0f) {
                                Text(
                                    text = "${cd.roundToInt()}s",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SealCyan
                                )
                            } else {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = spec.color
                                )
                                Text(
                                    text = spec.nameTr.split(" ").first(),
                                    fontSize = 9.sp,
                                    color = TextIvory,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Bottom row: Potion + Dash + Primary Attack
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = CitadelSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.5.dp, if (equippedPotion != null) EmeraldLife else SlateBorder),
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .clickable { engine.drinkPotion() }
                        .testTag("potion_button")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.LocalDrink,
                            contentDescription = "İksir İç",
                            tint = if (equippedPotion != null) EmeraldLife else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (equippedPotion != null) "x${equippedPotion.quantity}" else "İKSİR",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (equippedPotion != null) EmeraldLife else TextMuted
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = CitadelSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.5.dp, if (hud.dashCooldown <= 0f) SealCyan else SlateBorder),
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .clickable { engine.triggerDash() }
                        .testTag("dash_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (hud.dashCooldown > 0f) "${hud.dashCooldown.roundToInt()}s" else "KAÇIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hud.dashCooldown <= 0f) SealCyan else TextMuted
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = heroClass.accentColor,
                    border = BorderStroke(2.dp, TextIvory.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .clickable { engine.triggerBasicAttack() }
                        .testTag("basic_attack_button")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = "Saldır", tint = ObsidianBg, modifier = Modifier.size(26.dp))
                        Text(
                            text = "VUR",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianBg
                        )
                    }
                }
            }
        }

        // Modals
        if (activeModal != ArenaModal.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.76f))
                    .clickable { activeModal = ArenaModal.NONE },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CitadelSurface,
                    border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .widthIn(max = 560.dp)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .clickable(enabled = false) {}
                ) {
                    when (activeModal) {
                        ArenaModal.BAG_AND_FORGE -> InventoryEquipmentModalContent(
                            hero = hero,
                            items = heroItems,
                            onUpgrade = onUpgradeItem,
                            onToggleEquip = onToggleEquip,
                            onDrinkPotion = onDrinkPotionItem,
                            onBrewPotion = onBrewPotion,
                            onSell = onSellItem,
                            onSocketRune = onSocketRune,
                            onClose = { activeModal = ArenaModal.NONE }
                        )
                        ArenaModal.WORLD_MAP -> WorldMapContent(
                            currentZone = engine.zone,
                            heroLevel = hero.level.toInt(),
                            onSelectZone = { z ->
                                onTravelZone(z)
                                activeModal = ArenaModal.NONE
                            },
                            onOpenDungeons = { activeModal = ArenaModal.SOLO_DUNGEON },
                            onClose = { activeModal = ArenaModal.NONE }
                        )
                        ArenaModal.SOLO_DUNGEON -> SoloDungeonModalContent(
                            heroLevel = hero.level.toInt(),
                            activeDungeon = hud.dungeonRun?.dungeon,
                            onEnterDungeon = { d ->
                                onEnterDungeon(d)
                                activeModal = ArenaModal.NONE
                            },
                            onExitDungeon = {
                                onExitDungeon()
                                activeModal = ArenaModal.NONE
                            },
                            onClose = { activeModal = ArenaModal.NONE }
                        )
                        ArenaModal.SKILLS_AND_GUILD -> SkillsAndGuildContent(
                            account = account,
                            hero = hero,
                            onUpdateGuild = onUpdateGuild,
                            onClose = { activeModal = ArenaModal.NONE }
                        )
                        ArenaModal.NONE -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    accentColor: Color,
    onMove: (Float, Float) -> Unit
) {
    val maxRadius = 110f
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .size(124.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val dist = hypot(next.x, next.y)
                        knobOffset = if (dist > maxRadius) {
                            Offset(next.x / dist * maxRadius, next.y / dist * maxRadius)
                        } else {
                            next
                        }
                        onMove(knobOffset.x / maxRadius, knobOffset.y / maxRadius)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = CitadelSurface.copy(alpha = 0.55f),
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f)),
            modifier = Modifier.size(104.dp)
        ) {}

        Surface(
            shape = CircleShape,
            color = accentColor.copy(alpha = 0.85f),
            border = BorderStroke(2.dp, TextIvory.copy(alpha = 0.8f)),
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(44.dp)
        ) {}
    }
}

@Composable
private fun SoloDungeonModalContent(
    heroLevel: Int,
    activeDungeon: SoloDungeon?,
    onEnterDungeon: (SoloDungeon) -> Unit,
    onExitDungeon: () -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Solo Zindanlar", style = MaterialTheme.typography.titleLarge, color = Color(0xFFC084FC))
                Text("3 Dalga + Boss • Garantili Destansı/Efsanevi Sandık", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = TextMuted)
            }
        }

        SoloDungeon.entries.forEach { dungeon ->
            val isRunning = activeDungeon == dungeon
            val canComfortably = heroLevel >= dungeon.recommendedLevel
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isRunning) dungeon.accentColor.copy(alpha = 0.16f) else RunicStone,
                border = BorderStroke(1.dp, if (isRunning) dungeon.accentColor else dungeon.accentColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dungeon_card_${dungeon.name}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dungeon.titleTr, style = MaterialTheme.typography.titleMedium, color = dungeon.accentColor)
                            Text(dungeon.subtitleTr, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        }
                        Text(
                            text = if (canComfortably) "Önerilen Sv.${dungeon.recommendedLevel}" else "Zor (Sv.${dungeon.recommendedLevel}+)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (canComfortably) EmeraldLife else EmberCrimson
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ödül: +${dungeon.rewardXp} XP • +${dungeon.rewardGold} Altın",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGold
                        )
                        Button(
                            onClick = {
                                if (isRunning) onExitDungeon() else onEnterDungeon(dungeon)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRunning) EmberCrimson else dungeon.accentColor,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("enter_dungeon_${dungeon.name}")
                        ) {
                            Text(if (isRunning) "Zindandan Çık" else "Zindana Gir", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldMapContent(
    currentZone: WorldZone,
    heroLevel: Int,
    onSelectZone: (WorldZone) -> Unit,
    onOpenDungeons: () -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Eldoria Bölge Portalı", style = MaterialTheme.typography.titleLarge, color = SealCyan)
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = TextMuted)
            }
        }

        WorldZone.entries.forEach { z ->
            val isHere = z == currentZone
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isHere) SealCyan.copy(alpha = 0.14f) else RunicStone,
                border = BorderStroke(1.dp, if (isHere) SealCyan else SlateBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectZone(z) }
                    .testTag("travel_zone_${z.name}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(z.titleTr, style = MaterialTheme.typography.titleMedium, color = TextIvory)
                        Text(z.subtitleTr, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                    }
                    Text(
                        text = if (isHere) "BURADASIN" else if (heroLevel >= z.recommendedLevel) "IŞINLAN" else "ZOR (Sv.${z.recommendedLevel}+)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHere) SealCyan else if (heroLevel >= z.recommendedLevel) RoyalGold else EmberCrimson
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onOpenDungeons,
            border = BorderStroke(1.dp, Color(0xFFC084FC)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("portal_open_dungeons_button")
        ) {
            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFC084FC))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Solo Zindan Kapısını Aç (3 Zindan)", color = Color(0xFFC084FC))
        }
    }
}

@Composable
private fun SkillsAndGuildContent(
    account: PlayerAccount?,
    hero: HeroCharacter,
    onUpdateGuild: (String) -> Unit,
    onClose: () -> Unit
) {
    val cls = hero.classEnum()
    var guildDraft by remember(account?.guildName) { mutableStateOf(account?.guildName ?: "Gümüş Mühür") }

    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("${cls.titleTr} • ${hero.subclass}", style = MaterialTheme.typography.titleLarge, color = cls.accentColor)
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = TextMuted)
            }
        }

        Text(
            text = "Alt Edilen Canavar: ${hero.kills} • Dünya/Bölge Bossu: ${account?.bossesSlain ?: 0}",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )

        skillsForClass(cls).forEach { sk ->
            Surface(shape = RoundedCornerShape(10.dp), color = RunicStone) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${sk.index + 1}. ${sk.nameTr}", style = MaterialTheme.typography.titleMedium, color = sk.color)
                        Text("${sk.cooldownSec.toInt()}s • ${sk.resourceCost} ${cls.resourceNameTr}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    Text(sk.descTr, style = MaterialTheme.typography.bodyMedium, color = TextIvory)
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = guildDraft,
                onValueChange = { if (it.length <= 32) guildDraft = it },
                label = { Text("Lonca Adı") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RoyalGold,
                    unfocusedBorderColor = SlateBorder,
                    focusedTextColor = TextIvory,
                    unfocusedTextColor = TextIvory
                ),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { onUpdateGuild(guildDraft) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBg)
            ) {
                Text("Kaydet")
            }
        }
    }
}
