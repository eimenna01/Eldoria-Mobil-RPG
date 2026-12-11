package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.data.DungeonRunSnapshot
import com.example.data.HeroCharacter
import com.example.data.HeroClass
import com.example.data.ItemRarity
import com.example.data.ItemSlot
import com.example.data.RuneElement
import com.example.data.SoloDungeon
import com.example.data.WorldZone
import com.example.data.skillsForClass
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class IsoProp(
    val id: String,
    val wx: Float,
    val wy: Float,
    val wz: Float = 0f,
    val type: PropType,
    val label: String = ""
)

enum class PropType {
    PINE_TREE,
    OAK_TREE,
    STONE_PILLAR,
    CASTLE_ARCH,
    CASTLE_WALL,
    BANNER,
    LIGHTPOST,
    PORTAL_RING,
    FORGE_ANVIL,
    ICE_CRYSTAL,
    LAVA_BRAZIER,
    NPC_ELDER,
    NPC_SMITH,
    NPC_GUARD
}

data class IsoMetrics(
    val tileW: Float,
    val tileH: Float,
    val zScale: Float
)

enum class CameraZoomPreset(val labelTr: String, val zoom: Float) {
    CLOSE("Yakın", 1.46f),
    MEDIUM("Orta", 1.24f),
    WIDE("Geniş", 0.90f)
}

data class MonsterEntity(
    val id: Int,
    var wx: Float,
    var wy: Float,
    val homeX: Float,
    val homeY: Float,
    val nameTr: String,
    val level: Int,
    val isBoss: Boolean,
    val isDummy: Boolean = false,
    var hp: Float,
    val maxHp: Float,
    var stagger: Float,
    val maxStagger: Float,
    var staggerTimer: Float = 0f,
    var freezeTimer: Float = 0f,
    var burnTimer: Float = 0f,
    var attackCooldown: Float = 0f,
    var telegraphTimer: Float = 0f,
    var telegraphDuration: Float = 1.15f,
    var telegraphRadius: Float = 2.2f,
    var telegraphX: Float = 0f,
    var telegraphY: Float = 0f,
    var hitFlash: Float = 0f,
    var animPhase: Float = Random.nextFloat() * 6.28f,
    val bodyColor: Color,
    val accentColor: Color,
    val xpReward: Long,
    val goldReward: Long,
    var wz: Float = 0f,
    var vz: Float = 0f,
    var knockVx: Float = 0f,
    var knockVy: Float = 0f,
    var facingScreenX: Float = if (wx < 11f) 1f else -1f,
    var targetFacingScreenX: Float = if (wx < 11f) 1f else -1f,
    var attackAnimTimer: Float = 0f,
    var squashY: Float = 1f,
    var isMoving: Boolean = false
)

enum class SlashStyle {
    ARC_CW,
    ARC_CCW,
    THRUST,
    WHIRLWIND
}

data class SlashArcVfx(
    val wx: Float,
    val wy: Float,
    val wz: Float,
    val facingAngle: Float,
    val radius: Float,
    val style: SlashStyle,
    val color: Color,
    var age: Float = 0f,
    val duration: Float = 0.24f
)

data class ImpactVfx(
    val wx: Float,
    val wy: Float,
    val wz: Float,
    val color: Color,
    val intensity: Float = 1f,
    val rotationSeed: Float = Random.nextFloat() * 6.28f,
    var age: Float = 0f,
    val duration: Float = 0.30f
)

data class ParticleVfx(
    var wx: Float,
    var wy: Float,
    var wz: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    val color: Color,
    val size: Float,
    val gravity: Float = 14f,
    var age: Float = 0f,
    val duration: Float = 0.45f
)

data class AfterimageGhost(
    val wx: Float,
    val wy: Float,
    val wz: Float,
    val facingScaleX: Float,
    val tintColor: Color,
    var age: Float = 0f,
    val duration: Float = 0.24f
)

data class ProjectileVfx(
    var wx: Float,
    var wy: Float,
    var wz: Float,
    val vx: Float,
    val vy: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color,
    val radius: Float,
    val damage: Float,
    val stagger: Float,
    val applyFreeze: Boolean = false,
    val applyBurn: Boolean = false,
    val hitIds: MutableSet<Int> = mutableSetOf()
)

data class GroundRingVfx(
    val wx: Float,
    val wy: Float,
    val maxRadius: Float,
    var age: Float,
    val duration: Float,
    val color: Color,
    val filled: Boolean = false
)

data class FloatingText(
    var wx: Float,
    var wy: Float,
    var wz: Float,
    val text: String,
    val color: Color,
    var age: Float,
    val duration: Float = 0.85f,
    val isCrit: Boolean = false
)

data class LootOrb(
    val id: Int,
    val wx: Float,
    val wy: Float,
    val gold: Long,
    val itemName: String?,
    val slot: ItemSlot?,
    val rarity: ItemRarity?,
    val powerBonus: Long,
    var bobPhase: Float = Random.nextFloat() * 6.28f
)

data class ActiveTotem(
    val wx: Float,
    val wy: Float,
    var life: Float,
    var pulseTimer: Float
)

data class CombatRewardEvent(
    val xpGained: Long = 0L,
    val goldGained: Long = 0L,
    val killsGained: Long = 0L,
    val bossKilled: Boolean = false,
    val droppedItemName: String? = null,
    val droppedSlot: ItemSlot? = null,
    val droppedRarity: ItemRarity? = null,
    val droppedPower: Long = 0L,
    val potionsConsumed: Int = 0,
    val dungeonCleared: SoloDungeon? = null
)

data class HudSnapshot(
    val hp: Int,
    val maxHp: Int,
    val resource: Int,
    val maxResource: Int,
    val shield: Int,
    val dashCooldown: Float,
    val skillCooldowns: List<Float>,
    val targetName: String?,
    val targetHp: Int,
    val targetMaxHp: Int,
    val targetStagger: Float,
    val targetMaxStagger: Float,
    val targetIsBoss: Boolean,
    val zoneTitle: String,
    val nearPortal: Boolean,
    val nearSmith: Boolean,
    val comboStep: Int,
    val autoHuntEnabled: Boolean,
    val autoHuntStatus: String,
    val dungeonRun: DungeonRunSnapshot?,
    val cameraZoomLabel: String = "Orta"
)

class EldoriaWorldEngine {
    companion object {
        const val MAP_SIZE = 22
        const val MIN_ZOOM = 0.78f
        const val MAX_ZOOM = 1.68f
    }

    var cameraZoom: Float = CameraZoomPreset.MEDIUM.zoom
        private set

    fun adjustCameraZoom(zoomFactor: Float) {
        cameraZoom = (cameraZoom * zoomFactor).coerceIn(MIN_ZOOM, MAX_ZOOM)
    }

    fun cycleCameraZoom() {
        cameraZoom = when {
            cameraZoom < 1.05f -> CameraZoomPreset.MEDIUM.zoom
            cameraZoom < 1.35f -> CameraZoomPreset.CLOSE.zoom
            else -> CameraZoomPreset.WIDE.zoom
        }
    }

    fun currentZoomLabel(): String = when {
        cameraZoom >= 1.35f -> CameraZoomPreset.CLOSE.labelTr
        cameraZoom <= 1.05f -> CameraZoomPreset.WIDE.labelTr
        else -> CameraZoomPreset.MEDIUM.labelTr
    }

    fun isAutoMoving(): Boolean = autoMoving

    var zone: WorldZone = WorldZone.VALENGRAD
        private set
    var heroClass: HeroClass = HeroClass.KNIGHT
        private set
    var heroLevel: Int = 1
        private set
    var runeElement: RuneElement = RuneElement.NONE
        private set
    var gearBonusAttack: Int = 0
        private set
    var gearBonusHp: Int = 0
        private set
    var equippedPotionPower: Int = 0
        private set

    var activeDungeon: SoloDungeon? = null
        private set
    var dungeonWave: Int = 0
        private set
    var dungeonElapsed: Float = 0f
        private set
    var dungeonCompleted: Boolean = false
        private set
    private var waveTransitionTimer = 0f

    // Player physics & combat state
    var playerX = 11f
    var playerY = 11f
    var playerZ = 0f
    var playerVz = 0f
    var playerLungeVx = 0f
    var playerLungeVy = 0f
    var walkPhase = 0f
    var playerScaleX = 1f
    var playerSquashY = 1f
    var playerLeanDeg = 0f
    var isPlayerMoving = false
    private var dustStepAccum = 0f
    private var dashGhostAccum = 0f

    var facingAngle = 0.78f
    var joyX = 0f
    var joyY = 0f
    var moveTarget: Pair<Float, Float>? = null

    var hp = 320f
    var maxHp = 320f
    var resource = 100f
    var maxResource = 100f
    var shield = 0f
    var shieldTimer = 0f

    var animTime = 0f
    var swingTimer = 0f
    var attackCooldown = 0f
    var comboStep = 0
    var dashTimer = 0f
    var dashCooldown = 0f
    var dashDirX = 0f
    var dashDirY = 0f
    var screenShake = 0f
    var bufferedSkill: Int? = null
    val skillCooldowns = FloatArray(4)

    var focusedMonsterId: Int? = null
    var nextEntityId = 1

    var autoHuntEnabled = false
    var autoHuntStatus = "Beklemede"
    private var autoPotionCooldown = 0f
    private var autoMoving = false

    val props = mutableListOf<IsoProp>()
    val monsters = mutableListOf<MonsterEntity>()
    val projectiles = mutableListOf<ProjectileVfx>()
    val rings = mutableListOf<GroundRingVfx>()
    val slashArcs = mutableListOf<SlashArcVfx>()
    val impacts = mutableListOf<ImpactVfx>()
    val particles = mutableListOf<ParticleVfx>()
    val afterimages = mutableListOf<AfterimageGhost>()
    val floatingTexts = mutableListOf<FloatingText>()
    val lootOrbs = mutableListOf<LootOrb>()
    val totems = mutableListOf<ActiveTotem>()
    private val pendingRewards = mutableListOf<CombatRewardEvent>()

    private var respawnTimer = 0f
    private var bossRespawnTimer = 0f

    fun configureHero(
        hero: HeroCharacter,
        equippedWeaponPower: Int,
        equippedArmorPower: Int,
        potionHealPower: Int = 0
    ) {
        val prevClass = heroClass
        heroClass = hero.classEnum()
        heroLevel = hero.level.toInt().coerceAtLeast(1)
        runeElement = hero.runeEnum()
        gearBonusAttack = equippedWeaponPower + (hero.weaponTier.toInt() * 5)
        gearBonusHp = equippedArmorPower + (hero.armorTier.toInt() * 18)
        equippedPotionPower = potionHealPower

        val newMaxHp = (heroClass.baseHp + (heroLevel - 1) * 28 + gearBonusHp).toFloat()
        val ratio = if (maxHp > 0f) (hp / maxHp).coerceIn(0.2f, 1f) else 1f
        maxHp = newMaxHp
        hp = if (prevClass != heroClass) newMaxHp else min(newMaxHp, maxHp * ratio)
        if (hp <= 0f) hp = newMaxHp
    }

    fun loadZone(targetZone: WorldZone) {
        activeDungeon = null
        dungeonWave = 0
        dungeonElapsed = 0f
        dungeonCompleted = false
        waveTransitionTimer = 0f
        zone = targetZone
        playerX = 11f
        playerY = 14f
        playerZ = 0f
        playerVz = 0f
        playerLungeVx = 0f
        playerLungeVy = 0f
        playerSquashY = 1f
        playerLeanDeg = 0f
        isPlayerMoving = false
        moveTarget = null
        focusedMonsterId = null
        props.clear()
        monsters.clear()
        projectiles.clear()
        rings.clear()
        slashArcs.clear()
        impacts.clear()
        particles.clear()
        afterimages.clear()
        lootOrbs.clear()
        totems.clear()
        hp = maxHp
        resource = maxResource
        autoMoving = false
        autoHuntStatus = when {
            !autoHuntEnabled -> "Beklemede"
            targetZone.isSafeHub -> "Valengrad • Eğitim / Bölge Geçişi"
            else -> "Hedef Aranıyor"
        }

        when (targetZone) {
            WorldZone.VALENGRAD -> {
                props += IsoProp("arch_gate", 11f, 2.3f, 0f, PropType.CASTLE_ARCH)
                props += IsoProp("wall_l", 7.4f, 2.3f, 0f, PropType.CASTLE_WALL)
                props += IsoProp("wall_r", 14.6f, 2.3f, 0f, PropType.CASTLE_WALL)
                props += IsoProp("banner_l", 9.4f, 2.8f, 0f, PropType.BANNER)
                props += IsoProp("banner_r", 12.6f, 2.8f, 0f, PropType.BANNER)
                props += IsoProp("portal_top", 11f, 3.6f, 0f, PropType.PORTAL_RING, "Bölge Portalı")
                props += IsoProp("npc_elder", 9.4f, 8.2f, 0f, PropType.NPC_ELDER, "Kâhin Alaric")
                props += IsoProp("forge", 15.2f, 9.5f, 0f, PropType.FORGE_ANVIL, "Demirci Torin")
                props += IsoProp("npc_smith", 14.2f, 9.5f, 0f, PropType.NPC_SMITH, "")
                props += IsoProp("guard_l", 8.5f, 4.6f, 0f, PropType.NPC_GUARD, "Muhafız")
                props += IsoProp("guard_r", 13.5f, 4.6f, 0f, PropType.NPC_GUARD, "Muhafız")
                props += IsoProp("lamp_1", 9.0f, 9.8f, 0f, PropType.LIGHTPOST)
                props += IsoProp("lamp_2", 13.0f, 9.8f, 0f, PropType.LIGHTPOST)
                props += IsoProp("lamp_3", 9.0f, 14.2f, 0f, PropType.LIGHTPOST)
                props += IsoProp("lamp_4", 13.0f, 14.2f, 0f, PropType.LIGHTPOST)
                props += IsoProp("p1", 5.5f, 6f, 0f, PropType.STONE_PILLAR)
                props += IsoProp("p2", 16.5f, 6f, 0f, PropType.STONE_PILLAR)
                props += IsoProp("t1", 3.5f, 9f, 0f, PropType.PINE_TREE)
                props += IsoProp("t2", 18.5f, 12f, 0f, PropType.OAK_TREE)
                props += IsoProp("t3", 4.5f, 16.5f, 0f, PropType.OAK_TREE)
                props += IsoProp("t4", 17.5f, 16.5f, 0f, PropType.PINE_TREE)
                // Training dummy in Valengrad so players can test combos immediately
                monsters += MonsterEntity(
                    id = nextEntityId++,
                    wx = 6.5f,
                    wy = 11.5f,
                    homeX = 6.5f,
                    homeY = 11.5f,
                    nameTr = "Eğitim Kuklası",
                    level = 1,
                    isBoss = false,
                    isDummy = true,
                    hp = 900f,
                    maxHp = 900f,
                    stagger = 100f,
                    maxStagger = 100f,
                    bodyColor = Color(0xFFB48A5A),
                    accentColor = Color(0xFFE4B858),
                    xpReward = 0L,
                    goldReward = 0L
                )
            }
            WorldZone.WHISPER_WOODS -> {
                props += IsoProp("portal_home", 11f, 18.5f, 0f, PropType.PORTAL_RING, "Valengrad Portalı")
                listOf(
                    4f to 4f, 17f to 5f, 3.5f to 13f, 18f to 14f, 7f to 17f, 15f to 17f, 11f to 3f
                ).forEachIndexed { idx, (x, y) ->
                    props += IsoProp("tree_$idx", x, y, 0f, if (idx % 2 == 0) PropType.PINE_TREE else PropType.OAK_TREE)
                }
                props += IsoProp("ruin_1", 7.5f, 8.5f, 0f, PropType.STONE_PILLAR)
                props += IsoProp("ruin_2", 14.5f, 8.5f, 0f, PropType.STONE_PILLAR)
                spawnZoneMonsters(includeBoss = true)
            }
            WorldZone.FROST_PEAK -> {
                props += IsoProp("portal_home", 11f, 18.5f, 0f, PropType.PORTAL_RING, "Valengrad Portalı")
                listOf(
                    4.5f to 5f, 16.5f to 5.5f, 5f to 14f, 16.5f to 14f, 11f to 3.5f
                ).forEachIndexed { idx, (x, y) ->
                    props += IsoProp("ice_$idx", x, y, 0f, PropType.ICE_CRYSTAL)
                }
                spawnZoneMonsters(includeBoss = true)
            }
            WorldZone.ASH_CITADEL -> {
                props += IsoProp("portal_home", 11f, 18.5f, 0f, PropType.PORTAL_RING, "Valengrad Portalı")
                props += IsoProp("citadel_arch", 11f, 2.6f, 0f, PropType.CASTLE_ARCH)
                props += IsoProp("citadel_ban_l", 8.8f, 3.2f, 0f, PropType.BANNER)
                props += IsoProp("citadel_ban_r", 13.2f, 3.2f, 0f, PropType.BANNER)
                listOf(
                    5.5f to 5.5f, 16.5f to 5.5f, 5.5f to 15.5f, 16.5f to 15.5f
                ).forEachIndexed { idx, (x, y) ->
                    props += IsoProp("brazier_$idx", x, y, 0f, PropType.LAVA_BRAZIER)
                }
                spawnZoneMonsters(includeBoss = true)
            }
        }
    }

    private fun spawnZoneMonsters(includeBoss: Boolean) {
        when (zone) {
            WorldZone.WHISPER_WOODS -> {
                val spots = listOf(6f to 8f, 15f to 8f, 7f to 12f, 15f to 12f)
                spots.forEachIndexed { i, (x, y) ->
                    val isWolf = i % 2 == 1
                    monsters += MonsterEntity(
                        id = nextEntityId++,
                        wx = x,
                        wy = y,
                        homeX = x,
                        homeY = y,
                        nameTr = if (isWolf) "Gölge Kurdu" else "Orman Goblini",
                        level = if (isWolf) 4 else 2,
                        isBoss = false,
                        hp = if (isWolf) 150f else 115f,
                        maxHp = if (isWolf) 150f else 115f,
                        stagger = 60f,
                        maxStagger = 60f,
                        bodyColor = if (isWolf) Color(0xFF4B5563) else Color(0xFF3F7D4C),
                        accentColor = if (isWolf) Color(0xFFF87171) else Color(0xFFFACC15),
                        xpReward = if (isWolf) 48L else 35L,
                        goldReward = if (isWolf) 28L else 20L
                    )
                }
                if (includeBoss) {
                    monsters += MonsterEntity(
                        id = nextEntityId++,
                        wx = 11f,
                        wy = 6f,
                        homeX = 11f,
                        homeY = 6f,
                        nameTr = "Kadim Orman Golemi",
                        level = 8,
                        isBoss = true,
                        hp = 520f,
                        maxHp = 520f,
                        stagger = 140f,
                        maxStagger = 140f,
                        bodyColor = Color(0xFF2D5A3B),
                        accentColor = Color(0xFF38D9E8),
                        xpReward = 180L,
                        goldReward = 140L
                    )
                }
            }
            WorldZone.FROST_PEAK -> {
                val spots = listOf(6f to 8f, 15.5f to 8.5f, 7.5f to 13f, 15f to 12.5f)
                spots.forEachIndexed { i, (x, y) ->
                    monsters += MonsterEntity(
                        id = nextEntityId++,
                        wx = x,
                        wy = y,
                        homeX = x,
                        homeY = y,
                        nameTr = if (i % 2 == 0) "Buzul Yeti" else "Kristal Muhafız",
                        level = 14 + i,
                        isBoss = false,
                        hp = 290f,
                        maxHp = 290f,
                        stagger = 90f,
                        maxStagger = 90f,
                        bodyColor = Color(0xFF38BDF8),
                        accentColor = Color(0xFFE0F2FE),
                        xpReward = 95L,
                        goldReward = 65L
                    )
                }
                if (includeBoss) {
                    monsters += MonsterEntity(
                        id = nextEntityId++,
                        wx = 11f,
                        wy = 6f,
                        homeX = 11f,
                        homeY = 6f,
                        nameTr = "Ayaz Ejderi Vael",
                        level = 18,
                        isBoss = true,
                        hp = 920f,
                        maxHp = 920f,
                        stagger = 180f,
                        maxStagger = 180f,
                        bodyColor = Color(0xFF0284C7),
                        accentColor = Color(0xFF7DD3FC),
                        xpReward = 340L,
                        goldReward = 260L
                    )
                }
            }
            WorldZone.ASH_CITADEL -> {
                val spots = listOf(6.5f to 9f, 15.5f to 9f, 8f to 13f)
                spots.forEach { (x, y) ->
                    monsters += MonsterEntity(
                        id = nextEntityId++,
                        wx = x,
                        wy = y,
                        homeX = x,
                        homeY = y,
                        nameTr = "Kül Şövalyesi",
                        level = 24,
                        isBoss = false,
                        hp = 420f,
                        maxHp = 420f,
                        stagger = 110f,
                        maxStagger = 110f,
                        bodyColor = Color(0xFF991B1B),
                        accentColor = Color(0xFFF97316),
                        xpReward = 150L,
                        goldReward = 110L
                    )
                }
                if (includeBoss) {
                    monsters += MonsterEntity(
                        id = nextEntityId++,
                        wx = 11f,
                        wy = 6.2f,
                        homeX = 11f,
                        homeY = 6.2f,
                        nameTr = "Kırık Mühür Lordu Malakor",
                        level = 30,
                        isBoss = true,
                        hp = 1480f,
                        maxHp = 1480f,
                        stagger = 220f,
                        maxStagger = 220f,
                        bodyColor = Color(0xFF450A0A),
                        accentColor = Color(0xFFF59E0B),
                        xpReward = 620L,
                        goldReward = 480L
                    )
                }
            }
            WorldZone.VALENGRAD -> Unit
        }
    }

    fun startSoloDungeon(dungeon: SoloDungeon) {
        activeDungeon = dungeon
        dungeonWave = 1
        dungeonElapsed = 0f
        dungeonCompleted = false
        waveTransitionTimer = 0f
        playerX = 11f
        playerY = 15.5f
        playerZ = 0f
        playerVz = 0f
        playerLungeVx = 0f
        playerLungeVy = 0f
        playerSquashY = 1f
        playerLeanDeg = 0f
        isPlayerMoving = false
        moveTarget = null
        focusedMonsterId = null
        props.clear()
        monsters.clear()
        projectiles.clear()
        rings.clear()
        slashArcs.clear()
        impacts.clear()
        particles.clear()
        afterimages.clear()
        lootOrbs.clear()
        totems.clear()
        hp = maxHp
        resource = maxResource
        autoMoving = false
        autoHuntStatus = if (autoHuntEnabled) "Zindan Dalga 1/${dungeon.totalWaves}" else "Beklemede"

        props += IsoProp("dungeon_exit", 11f, 18.2f, 0f, PropType.PORTAL_RING, "Zindan Çıkışı")
        val decoType = when (dungeon) {
            SoloDungeon.SHADOW_VAULT -> PropType.STONE_PILLAR
            SoloDungeon.FROST_SANCTUM -> PropType.ICE_CRYSTAL
            SoloDungeon.ANCIENT_SEALS -> PropType.LAVA_BRAZIER
        }
        listOf(5f to 5f, 17f to 5f, 5f to 11f, 17f to 11f, 5f to 16f, 17f to 16f).forEachIndexed { i, (px, py) ->
            props += IsoProp("d_prop_$i", px, py, 0f, decoType)
        }
        spawnDungeonWave(dungeon, 1)
        floatingTexts += FloatingText(playerX, playerY, 1.8f, "${dungeon.titleTr} • Dalga 1!", dungeon.accentColor, 0f, 1.4f, true)
    }

    fun exitSoloDungeon() {
        loadZone(zone)
    }

    private fun spawnDungeonWave(dungeon: SoloDungeon, wave: Int) {
        val baseLv = dungeon.recommendedLevel + (wave - 1) * 2
        val hpScale = when (dungeon) {
            SoloDungeon.SHADOW_VAULT -> 1.0f
            SoloDungeon.FROST_SANCTUM -> 2.1f
            SoloDungeon.ANCIENT_SEALS -> 3.4f
        }
        val spots = listOf(6.5f to 7.5f, 15.5f to 7.5f, 8f to 11.5f, 14f to 11.5f)
        val count = if (wave == 3) 2 else 3 + wave.coerceAtMost(1)
        spots.take(count).forEachIndexed { idx, (mx, my) ->
            val hpVal = (135f + wave * 35f) * hpScale
            val enemyName = when (dungeon) {
                SoloDungeon.SHADOW_VAULT -> if (idx % 2 == 0) "Mahzen Gölgesi" else "Karanlık Muhafız"
                SoloDungeon.FROST_SANCTUM -> if (idx % 2 == 0) "Tapınak Buzulu" else "Ayaz Nöbetçisi"
                SoloDungeon.ANCIENT_SEALS -> if (idx % 2 == 0) "Mühür İfriti" else "Kül Şövalyesi"
            }
            monsters += MonsterEntity(
                id = nextEntityId++,
                wx = mx,
                wy = my,
                homeX = mx,
                homeY = my,
                nameTr = enemyName,
                level = baseLv,
                isBoss = false,
                hp = hpVal,
                maxHp = hpVal,
                stagger = 75f,
                maxStagger = 75f,
                bodyColor = dungeon.wallColor,
                accentColor = dungeon.accentColor,
                xpReward = 45L * dungeon.recommendedLevel.coerceAtLeast(1) / 2L + 30L,
                goldReward = 25L + wave * 12L
            )
        }

        if (wave >= dungeon.totalWaves) {
            val bossHp = 580f * hpScale
            monsters += MonsterEntity(
                id = nextEntityId++,
                wx = 11f,
                wy = 6.2f,
                homeX = 11f,
                homeY = 6.2f,
                nameTr = dungeon.bossName,
                level = dungeon.recommendedLevel + 5,
                isBoss = true,
                hp = bossHp,
                maxHp = bossHp,
                stagger = 190f,
                maxStagger = 190f,
                bodyColor = dungeon.wallColor,
                accentColor = dungeon.accentColor,
                xpReward = dungeon.rewardXp / 2L,
                goldReward = dungeon.rewardGold / 2L
            )
        }
    }

    fun step(rawDt: Float): List<CombatRewardEvent> {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        animTime += dt
        if (screenShake > 0f) screenShake = max(0f, screenShake - dt * 18f)
        if (swingTimer > 0f) swingTimer = max(0f, swingTimer - dt)
        if (attackCooldown > 0f) attackCooldown = max(0f, attackCooldown - dt)
        if (dashCooldown > 0f) dashCooldown = max(0f, dashCooldown - dt)
        if (autoPotionCooldown > 0f) autoPotionCooldown = max(0f, autoPotionCooldown - dt)
        if (shieldTimer > 0f) {
            shieldTimer = max(0f, shieldTimer - dt)
            if (shieldTimer <= 0f) shield = 0f
        }
        for (i in skillCooldowns.indices) {
            if (skillCooldowns[i] > 0f) skillCooldowns[i] = max(0f, skillCooldowns[i] - dt)
        }

        // Passive resource & safe-zone regeneration
        val regenRate = if (zone.isSafeHub) 22f else 9f
        resource = min(maxResource, resource + regenRate * dt)
        if (zone.isSafeHub) {
            hp = min(maxHp, hp + 30f * dt)
        }

        // Input buffering execution
        bufferedSkill?.let { idx ->
            if (attackCooldown <= 0.08f) {
                bufferedSkill = null
                castSkill(idx)
            }
        }

        // Player movement / lunge / dash / 3D stride & gravity
        autoMoving = false
        var movedThisFrame = false
        var moveSpeedRatio = 1f

        if (abs(playerLungeVx) > 0.02f || abs(playerLungeVy) > 0.02f) {
            playerX = (playerX + playerLungeVx * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
            playerY = (playerY + playerLungeVy * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
            val lungeDecay = max(0f, 1f - 10.5f * dt)
            playerLungeVx *= lungeDecay
            playerLungeVy *= lungeDecay
        }

        if (dashTimer > 0f) {
            dashTimer = max(0f, dashTimer - dt)
            movedThisFrame = true
            val dashSpeed = 12.5f
            playerX = (playerX + dashDirX * dashSpeed * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
            playerY = (playerY + dashDirY * dashSpeed * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
            playerZ = sin((dashTimer / 0.18f) * PI).toFloat() * 0.62f
            playerVz = 0f
            dashGhostAccum += dt
            if (dashGhostAccum >= 0.036f) {
                dashGhostAccum = 0f
                afterimages += AfterimageGhost(
                    wx = playerX,
                    wy = playerY,
                    wz = playerZ,
                    facingScaleX = playerScaleX,
                    tintColor = Color(0xFF38D9E8)
                )
            }
        } else {
            val vx = joyX
            val vy = joyY
            if (hypot(vx, vy) > 0.08f) {
                moveTarget = null
                movedThisFrame = true
                moveSpeedRatio = min(1f, hypot(vx, vy))
                // Convert screen-space joystick (right/down) to isometric world vector
                val worldDx = vx + vy
                val worldDy = vy - vx
                val len = hypot(worldDx, worldDy).coerceAtLeast(0.001f)
                val nx = worldDx / len
                val ny = worldDy / len
                val speed = heroClass.baseSpeed * moveSpeedRatio
                playerX = (playerX + nx * speed * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
                playerY = (playerY + ny * speed * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
                facingAngle = atan2(ny, nx)
            } else if (moveTarget != null) {
                val (tx, ty) = moveTarget!!
                val dx = tx - playerX
                val dy = ty - playerY
                val dist = hypot(dx, dy)
                if (dist < 0.25f) {
                    moveTarget = null
                } else {
                    movedThisFrame = true
                    val nx = dx / dist
                    val ny = dy / dist
                    playerX = (playerX + nx * heroClass.baseSpeed * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
                    playerY = (playerY + ny * heroClass.baseSpeed * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
                    facingAngle = atan2(ny, nx)
                }
            } else if (autoHuntEnabled) {
                stepAutoHunt(dt)
                if (autoMoving) movedThisFrame = true
            }

            // Vertical 3D jump/gravity vs grounded 3D stride hop
            if (playerZ > 0f && playerVz != 0f || playerVz > 0f) {
                playerVz -= 24f * dt
                playerZ += playerVz * dt
                if (playerZ <= 0f) {
                    if (playerVz < -2.4f) {
                        playerSquashY = 0.78f
                        spawnBurstParticles(playerX, playerY, 0.08f, Color(0xFFD6CFC2), count = 5, speed = 2.6f)
                    }
                    playerZ = 0f
                    playerVz = 0f
                }
            } else if (movedThisFrame) {
                walkPhase += dt * (9.5f + moveSpeedRatio * 3.5f)
                playerZ = abs(sin(walkPhase)) * 0.14f
                dustStepAccum += dt
                if (dustStepAccum >= 0.23f) {
                    dustStepAccum = 0f
                    spawnDustPuff(playerX, playerY)
                }
            } else {
                playerZ = max(0f, playerZ - dt * 2.5f)
            }
        }

        isPlayerMoving = movedThisFrame
        val screenFaceX = cos(facingAngle) - sin(facingAngle)
        val targetSign = if (screenFaceX < -0.05f) -1f else 1f
        playerScaleX += (targetSign - playerScaleX) * min(1f, dt * 16f)
        val targetLean = when {
            dashTimer > 0f -> 15f * targetSign
            swingTimer > 0f -> 10.5f * targetSign
            movedThisFrame -> 6.5f * targetSign
            else -> 0f
        }
        playerLeanDeg += (targetLean - playerLeanDeg) * min(1f, dt * 14f)
        playerSquashY += (1f - playerSquashY) * min(1f, dt * 13f)

        // Totems (Priest)
        val totemIter = totems.iterator()
        while (totemIter.hasNext()) {
            val t = totemIter.next()
            t.life -= dt
            t.pulseTimer -= dt
            if (t.pulseTimer <= 0f) {
                t.pulseTimer = 1.0f
                hp = min(maxHp, hp + 18f)
                floatingTexts += FloatingText(playerX, playerY, 1.3f, "+18", Color(0xFF34D399), 0f)
                rings += GroundRingVfx(t.wx, t.wy, 3.6f, 0f, 0.45f, Color(0xFF34D399))
                monsters.filter { hypot(it.wx - t.wx, it.wy - t.wy) <= 3.6f }.forEach { m ->
                    applyDamageToMonster(m, playerAttackPower() * 0.7f, 16f, Color(0xFF34D399), isCrit = false)
                }
            }
            if (t.life <= 0f) totemIter.remove()
        }

        // Projectiles
        val projIter = projectiles.iterator()
        while (projIter.hasNext()) {
            val p = projIter.next()
            p.life -= dt
            p.wx += p.vx * dt
            p.wy += p.vy * dt
            for (m in monsters) {
                if (m.hp > 0f && m.id !in p.hitIds && hypot(m.wx - p.wx, m.wy - p.wy) <= p.radius + 0.7f) {
                    p.hitIds += m.id
                    if (p.applyFreeze) m.freezeTimer = 4.0f
                    if (p.applyBurn) m.burnTimer = 4.0f
                    val mult = if (m.freezeTimer > 0f && p.color == Color(0xFFFACC15)) 1.5f else 1f
                    applyDamageToMonster(
                        m,
                        p.damage * mult,
                        p.stagger,
                        p.color,
                        isCrit = mult > 1f
                    )
                    rings += GroundRingVfx(p.wx, p.wy, 1.2f, 0f, 0.28f, p.color, filled = true)
                }
            }
            if (p.life <= 0f) projIter.remove()
        }

        // Monster AI & Combat
        val monsterIter = monsters.iterator()
        while (monsterIter.hasNext()) {
            val m = monsterIter.next()
            if (m.hp <= 0f) {
                if (m.isDummy) {
                    m.hp = m.maxHp
                    m.stagger = m.maxStagger
                } else {
                    handleMonsterDefeated(m)
                    monsterIter.remove()
                }
                continue
            }

            m.animPhase += dt * 3.5f
            if (m.hitFlash > 0f) m.hitFlash = max(0f, m.hitFlash - dt * 5f)
            if (m.attackAnimTimer > 0f) m.attackAnimTimer = max(0f, m.attackAnimTimer - dt)
            m.squashY += (1f - m.squashY) * min(1f, dt * 12f)

            if (abs(m.knockVx) > 0.02f || abs(m.knockVy) > 0.02f) {
                m.wx = (m.wx + m.knockVx * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
                m.wy = (m.wy + m.knockVy * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
                val kDecay = max(0f, 1f - 9.5f * dt)
                m.knockVx *= kDecay
                m.knockVy *= kDecay
            }

            if (m.wz > 0f || m.vz != 0f) {
                m.vz -= 22f * dt
                m.wz += m.vz * dt
                if (m.wz <= 0f) {
                    if (m.vz < -2.2f) m.squashY = 0.80f
                    m.wz = 0f
                    m.vz = 0f
                }
            }

            val mScreenX = (playerX - m.wx) - (playerY - m.wy)
            if (abs(mScreenX) > 0.08f) {
                m.targetFacingScreenX = if (mScreenX < 0f) -1f else 1f
            }
            m.facingScreenX += (m.targetFacingScreenX - m.facingScreenX) * min(1f, dt * 12f)
            m.isMoving = false

            if (m.freezeTimer > 0f) m.freezeTimer = max(0f, m.freezeTimer - dt)
            if (m.burnTimer > 0f) {
                val prevSec = m.burnTimer.toInt()
                m.burnTimer = max(0f, m.burnTimer - dt)
                if (m.burnTimer.toInt() != prevSec) {
                    applyDamageToMonster(m, 10f + heroLevel * 2f, 2f, Color(0xFFF97316), isCrit = false)
                }
            }

            if (m.staggerTimer > 0f) {
                m.staggerTimer = max(0f, m.staggerTimer - dt)
                if (m.staggerTimer <= 0f) m.stagger = m.maxStagger
                continue
            }

            if (m.isDummy) continue

            val distToPlayer = hypot(playerX - m.wx, playerY - m.wy)
            val speedMult = if (m.freezeTimer > 0f) 0.5f else 1f

            if (m.telegraphTimer > 0f) {
                m.telegraphTimer -= dt
                val fillRatio = 1f - (m.telegraphTimer / m.telegraphDuration).coerceIn(0f, 1f)
                m.wz = max(m.wz, sin(fillRatio * PI).toFloat() * 0.72f)
                if (m.telegraphTimer <= 0f) {
                    m.wz = 0f
                    m.vz = 0f
                    m.squashY = 0.74f
                    rings += GroundRingVfx(m.telegraphX, m.telegraphY, m.telegraphRadius, 0f, 0.38f, m.accentColor, filled = true)
                    impacts += ImpactVfx(m.telegraphX, m.telegraphY, 0.3f, m.accentColor, intensity = 1.65f)
                    spawnBurstParticles(m.telegraphX, m.telegraphY, 0.25f, m.accentColor, count = 14, speed = 5.4f)
                    screenShake = max(screenShake, 4.5f)
                    if (hypot(playerX - m.telegraphX, playerY - m.telegraphY) <= m.telegraphRadius && dashTimer <= 0f) {
                        damagePlayer((18f + m.level * 3.5f))
                    }
                    m.attackCooldown = if (m.isBoss) 2.2f else 1.8f
                }
            } else if (distToPlayer < 7.5f) {
                if (m.attackCooldown > 0f) m.attackCooldown = max(0f, m.attackCooldown - dt)
                val attackRange = if (m.isBoss) 2.4f else 1.65f
                if (distToPlayer > attackRange) {
                    val nx = (playerX - m.wx) / distToPlayer
                    val ny = (playerY - m.wy) / distToPlayer
                    val moveSpd = (if (m.isBoss) 2.2f else 2.6f) * speedMult
                    m.wx += nx * moveSpd * dt
                    m.wy += ny * moveSpd * dt
                    m.isMoving = true
                } else if (m.attackCooldown <= 0f) {
                    if (m.isBoss) {
                        m.telegraphDuration = 1.15f
                        m.telegraphTimer = 1.15f
                        m.telegraphRadius = 2.8f
                        m.telegraphX = playerX
                        m.telegraphY = playerY
                    } else {
                        m.attackCooldown = 1.7f
                        m.attackAnimTimer = 0.26f
                        m.squashY = 1.16f
                        val ang = atan2(playerY - m.wy, playerX - m.wx)
                        m.knockVx = cos(ang) * 2.4f
                        m.knockVy = sin(ang) * 2.4f
                        slashArcs += SlashArcVfx(
                            wx = m.wx,
                            wy = m.wy,
                            wz = 0.55f,
                            facingAngle = ang,
                            radius = 1.25f,
                            style = SlashStyle.ARC_CW,
                            color = m.accentColor,
                            duration = 0.22f
                        )
                        if (dashTimer <= 0f) {
                            damagePlayer(8f + m.level * 1.8f)
                        }
                    }
                }
            } else {
                // Return gently toward patrol spot
                val dx = m.homeX - m.wx
                val dy = m.homeY - m.wy
                val homeDist = hypot(dx, dy)
                if (homeDist > 0.3f) {
                    m.wx += (dx / homeDist) * 1.5f * dt
                    m.wy += (dy / homeDist) * 1.5f * dt
                    m.isMoving = true
                }
            }
        }

        // Dungeon Wave Progression vs Overworld Respawn
        val currentDungeon = activeDungeon
        if (currentDungeon != null) {
            if (!dungeonCompleted) {
                dungeonElapsed += dt
                if (monsters.isEmpty()) {
                    waveTransitionTimer += dt
                    if (waveTransitionTimer >= 1.15f) {
                        waveTransitionTimer = 0f
                        if (dungeonWave < currentDungeon.totalWaves) {
                            dungeonWave++
                            spawnDungeonWave(currentDungeon, dungeonWave)
                            val waveText = if (dungeonWave == currentDungeon.totalWaves) {
                                "BOSS DALGASI • ${currentDungeon.bossName}!"
                            } else {
                                "DALGA $dungeonWave/${currentDungeon.totalWaves}!"
                            }
                            floatingTexts += FloatingText(playerX, playerY, 1.9f, waveText, currentDungeon.accentColor, 0f, 1.4f, true)
                            rings += GroundRingVfx(11f, 8f, 4.5f, 0f, 0.55f, currentDungeon.accentColor)
                        } else {
                            dungeonCompleted = true
                            hp = min(maxHp, hp + maxHp * 0.4f)
                            val clearSlot = if (Random.nextBoolean()) ItemSlot.WEAPON else ItemSlot.ARMOR
                            val clearRarity = if (currentDungeon == SoloDungeon.SHADOW_VAULT) ItemRarity.EPIC else ItemRarity.LEGENDARY
                            val clearNoun = if (clearSlot == ItemSlot.WEAPON) {
                                when (heroClass) {
                                    HeroClass.KNIGHT -> "Kılıcı"
                                    HeroClass.SHADOW -> "Hançeri"
                                    HeroClass.MAGE -> "Asası"
                                    HeroClass.PRIEST -> "Ruh Asası"
                                }
                            } else {
                                "Zırhı"
                            }
                            val clearBonus = currentDungeon.recommendedLevel * 4L + if (clearRarity == ItemRarity.LEGENDARY) 64L else 38L
                            pendingRewards += CombatRewardEvent(
                                xpGained = currentDungeon.rewardXp,
                                goldGained = currentDungeon.rewardGold,
                                droppedItemName = "${currentDungeon.titleTr.split(" ").first()} $clearNoun",
                                droppedSlot = clearSlot,
                                droppedRarity = clearRarity,
                                droppedPower = clearBonus,
                                dungeonCleared = currentDungeon
                            )
                            rings += GroundRingVfx(playerX, playerY, 4.5f, 0f, 0.7f, Color(0xFFE4B858), filled = true)
                            floatingTexts += FloatingText(playerX, playerY, 2.0f, "ZİNDAN TAMAMLANDI!", Color(0xFFE4B858), 0f, 1.8f, true)
                        }
                    }
                }
            }
        } else if (!zone.isSafeHub) {
            val regularCount = monsters.count { !it.isBoss }
            val hasBoss = monsters.any { it.isBoss }
            if (regularCount < 2) {
                respawnTimer += dt
                if (respawnTimer >= 4.0f) {
                    respawnTimer = 0f
                    spawnZoneMonsters(includeBoss = false)
                }
            }
            if (!hasBoss) {
                bossRespawnTimer += dt
                if (bossRespawnTimer >= 9.0f) {
                    bossRespawnTimer = 0f
                    spawnZoneMonsters(includeBoss = true)
                    floatingTexts += FloatingText(playerX, playerY, 1.8f, "Bölge Bossu Doğdu!", Color(0xFFF59E0B), 0f, 1.4f, true)
                }
            }
        }

        // Collect nearby Loot Orbs
        val orbIter = lootOrbs.iterator()
        while (orbIter.hasNext()) {
            val orb = orbIter.next()
            orb.bobPhase += dt * 4f
            val dist = hypot(orb.wx - playerX, orb.wy - playerY)
            if (dist < 1.8f) {
                pendingRewards += CombatRewardEvent(
                    goldGained = orb.gold,
                    droppedItemName = orb.itemName,
                    droppedSlot = orb.slot,
                    droppedRarity = orb.rarity,
                    droppedPower = orb.powerBonus
                )
                val label = orb.itemName ?: "+${orb.gold} Altın"
                val color = orb.rarity?.color ?: Color(0xFFE4B858)
                floatingTexts += FloatingText(orb.wx, orb.wy, 1.2f, label, color, 0f, 1.2f, orb.itemName != null)
                orbIter.remove()
            }
        }

        // VFX lifetimes
        val ringIter = rings.iterator()
        while (ringIter.hasNext()) {
            val r = ringIter.next()
            r.age += dt
            if (r.age >= r.duration) ringIter.remove()
        }

        val slashIter = slashArcs.iterator()
        while (slashIter.hasNext()) {
            val s = slashIter.next()
            s.age += dt
            if (s.age >= s.duration) slashIter.remove()
        }

        val impactIter = impacts.iterator()
        while (impactIter.hasNext()) {
            val imp = impactIter.next()
            imp.age += dt
            if (imp.age >= imp.duration) impactIter.remove()
        }

        val ghostIter = afterimages.iterator()
        while (ghostIter.hasNext()) {
            val g = ghostIter.next()
            g.age += dt
            if (g.age >= g.duration) ghostIter.remove()
        }

        val particleIter = particles.iterator()
        while (particleIter.hasNext()) {
            val p = particleIter.next()
            p.age += dt
            p.vz -= p.gravity * dt
            p.wx += p.vx * dt
            p.wy += p.vy * dt
            p.wz += p.vz * dt
            if (p.wz < 0f) {
                p.wz = 0f
                p.vz = -p.vz * 0.42f
                p.vx *= 0.72f
                p.vy *= 0.72f
            }
            if (p.age >= p.duration) particleIter.remove()
        }

        val textIter = floatingTexts.iterator()
        while (textIter.hasNext()) {
            val ft = textIter.next()
            ft.age += dt
            ft.wz += dt * 1.1f
            if (ft.age >= ft.duration) textIter.remove()
        }

        if (pendingRewards.isEmpty()) return emptyList()
        val copy = pendingRewards.toList()
        pendingRewards.clear()
        return copy
    }

    private fun playerAttackPower(): Float {
        val base = heroClass.baseAttack + (heroLevel - 1) * 5 + gearBonusAttack
        val runeMult = if (runeElement == RuneElement.FIRE) 1.15f else 1f
        return base * runeMult
    }

    fun triggerBasicAttack() {
        if (attackCooldown > 0f) return
        swingTimer = 0.26f
        attackCooldown = if (heroClass == HeroClass.SHADOW) 0.28f else 0.38f
        comboStep = (comboStep + 1) % 3

        val target = findNearestMonster(heroClass.attackRange + 1.5f)
        if (target != null) {
            facingAngle = atan2(target.wy - playerY, target.wx - playerX)
            focusedMonsterId = target.id
        }

        val isComboFinisher = comboStep == 2
        val dmg = playerAttackPower() * (if (isComboFinisher) 1.45f else 1.0f)
        val vfxColor = if (runeElement != RuneElement.NONE) runeElement.color else heroClass.accentColor

        val lungeForce = if (heroClass == HeroClass.MAGE || heroClass == HeroClass.PRIEST) 1.6f else if (isComboFinisher) 5.2f else 3.0f
        playerLungeVx = cos(facingAngle) * lungeForce
        playerLungeVy = sin(facingAngle) * lungeForce
        playerSquashY = if (isComboFinisher) 1.18f else 0.87f
        if (isComboFinisher && heroClass != HeroClass.MAGE && heroClass != HeroClass.PRIEST) {
            playerVz = 5.4f
        }

        if (heroClass == HeroClass.MAGE || heroClass == HeroClass.PRIEST) {
            val dirX = cos(facingAngle)
            val dirY = sin(facingAngle)
            slashArcs += SlashArcVfx(
                wx = playerX + dirX * 0.4f,
                wy = playerY + dirY * 0.4f,
                wz = playerZ + 0.7f,
                facingAngle = facingAngle,
                radius = 1.1f,
                style = SlashStyle.THRUST,
                color = vfxColor,
                duration = 0.20f
            )
            projectiles += ProjectileVfx(
                wx = playerX + dirX * 0.5f,
                wy = playerY + dirY * 0.5f,
                wz = 0.8f,
                vx = dirX * 10.5f,
                vy = dirY * 10.5f,
                life = 0.7f,
                maxLife = 0.7f,
                color = heroClass.accentColor,
                radius = 0.45f,
                damage = dmg,
                stagger = if (isComboFinisher) 20f else 10f,
                applyFreeze = runeElement == RuneElement.ICE,
                applyBurn = runeElement == RuneElement.FIRE
            )
            resource = min(maxResource, resource + 8f)
        } else {
            val arcCenterX = playerX + cos(facingAngle) * 1.1f
            val arcCenterY = playerY + sin(facingAngle) * 1.1f
            val slashStyle = when (comboStep) {
                0 -> SlashStyle.ARC_CW
                1 -> SlashStyle.ARC_CCW
                else -> SlashStyle.WHIRLWIND
            }
            slashArcs += SlashArcVfx(
                wx = playerX,
                wy = playerY,
                wz = playerZ + 0.62f,
                facingAngle = facingAngle,
                radius = if (isComboFinisher) 2.1f else 1.7f,
                style = slashStyle,
                color = vfxColor,
                duration = if (isComboFinisher) 0.28f else 0.22f
            )
            rings += GroundRingVfx(arcCenterX, arcCenterY, if (isComboFinisher) 1.95f else 1.55f, 0f, 0.24f, vfxColor)
            val hitList = monsters.filter { hypot(it.wx - arcCenterX, it.wy - arcCenterY) <= 1.95f }
            hitList.forEach { m ->
                if (runeElement == RuneElement.ICE) m.freezeTimer = 2.5f
                if (runeElement == RuneElement.FIRE) m.burnTimer = 3.0f
                applyDamageToMonster(m, dmg, if (isComboFinisher) 26f else 12f, vfxColor, isCrit = isComboFinisher)
            }
            if (hitList.isNotEmpty()) {
                resource = min(maxResource, resource + 14f)
            }
        }
    }

    fun triggerDash() {
        if (dashCooldown > 0f) return
        dashCooldown = 1.6f
        dashTimer = 0.18f
        dashGhostAccum = 0f
        swingTimer = 0f
        playerSquashY = 1.16f
        if (hypot(joyX, joyY) > 0.1f) {
            val wx = joyX + joyY
            val wy = joyY - joyX
            val len = hypot(wx, wy).coerceAtLeast(0.001f)
            dashDirX = wx / len
            dashDirY = wy / len
            facingAngle = atan2(dashDirY, dashDirX)
        } else {
            dashDirX = cos(facingAngle)
            dashDirY = sin(facingAngle)
        }
        afterimages += AfterimageGhost(playerX, playerY, playerZ, playerScaleX, Color(0xFF38D9E8))
        rings += GroundRingVfx(playerX, playerY, 1.3f, 0f, 0.28f, Color(0xFF38D9E8))
        spawnBurstParticles(playerX, playerY, 0.25f, Color(0xFF38D9E8), count = 8, speed = 4.2f)
    }

    fun castSkill(skillIndex: Int) {
        val specs = skillsForClass(heroClass)
        val spec = specs.getOrNull(skillIndex) ?: return
        if (skillCooldowns[skillIndex] > 0f) return
        if (attackCooldown > 0.08f) {
            bufferedSkill = skillIndex
            return
        }
        if (resource < spec.resourceCost) {
            floatingTexts += FloatingText(playerX, playerY, 1.4f, "Yetersiz ${heroClass.resourceNameTr}", Color(0xFFF87171), 0f)
            return
        }

        resource -= spec.resourceCost
        skillCooldowns[skillIndex] = spec.cooldownSec
        swingTimer = 0.32f
        playerSquashY = 1.2f

        val nearest = findNearestMonster(7.0f)
        if (nearest != null) {
            facingAngle = atan2(nearest.wy - playerY, nearest.wx - playerX)
            focusedMonsterId = nearest.id
        }

        val atk = playerAttackPower()
        val fxColor = spec.color

        when (heroClass) {
            HeroClass.KNIGHT -> when (skillIndex) {
                0 -> {
                    val tx = playerX + cos(facingAngle) * 1.4f
                    val ty = playerY + sin(facingAngle) * 1.4f
                    playerLungeVx = cos(facingAngle) * 4.5f
                    playerLungeVy = sin(facingAngle) * 4.5f
                    slashArcs += SlashArcVfx(playerX, playerY, 0.65f, facingAngle, 2.2f, SlashStyle.THRUST, fxColor, duration = 0.26f)
                    impacts += ImpactVfx(tx, ty, 0.4f, fxColor, intensity = 1.35f)
                    rings += GroundRingVfx(tx, ty, 2.3f, 0f, 0.35f, fxColor, filled = true)
                    hitArea(tx, ty, 2.4f, atk * 1.6f, spec.staggerPower, fxColor, crit = true)
                    screenShake = 3f
                }
                1 -> {
                    playerVz = 4.8f
                    slashArcs += SlashArcVfx(playerX, playerY, 0.7f, facingAngle, 2.9f, SlashStyle.WHIRLWIND, fxColor, duration = 0.34f)
                    rings += GroundRingVfx(playerX, playerY, 2.9f, 0f, 0.32f, fxColor)
                    hitArea(playerX, playerY, 3.0f, atk * 1.85f, spec.staggerPower, fxColor, crit = false)
                }
                2 -> {
                    shield = 95f + heroLevel * 14f
                    shieldTimer = 5.0f
                    impacts += ImpactVfx(playerX, playerY, 0.7f, fxColor, intensity = 1.2f)
                    spawnBurstParticles(playerX, playerY, 0.5f, fxColor, count = 10, speed = 3.8f)
                    rings += GroundRingVfx(playerX, playerY, 3.5f, 0f, 0.5f, fxColor)
                    floatingTexts += FloatingText(playerX, playerY, 1.5f, "KALKAN!", fxColor, 0f, 1.0f, true)
                }
                3 -> {
                    afterimages += AfterimageGhost(playerX, playerY, playerZ, playerScaleX, fxColor, duration = 0.35f)
                    val tx = nearest?.wx ?: (playerX + cos(facingAngle) * 2.2f)
                    val ty = nearest?.wy ?: (playerY + sin(facingAngle) * 2.2f)
                    playerX = tx.coerceIn(2.5f, MAP_SIZE - 2.5f)
                    playerY = ty.coerceIn(2.5f, MAP_SIZE - 2.5f)
                    playerZ = 0.85f
                    playerVz = -6.0f
                    slashArcs += SlashArcVfx(playerX, playerY, 0.65f, facingAngle, 3.4f, SlashStyle.WHIRLWIND, fxColor, duration = 0.38f)
                    impacts += ImpactVfx(playerX, playerY, 0.45f, fxColor, intensity = 1.8f)
                    spawnBurstParticles(playerX, playerY, 0.3f, fxColor, count = 16, speed = 5.5f)
                    rings += GroundRingVfx(playerX, playerY, 3.8f, 0f, 0.55f, fxColor, filled = true)
                    hitArea(playerX, playerY, 3.8f, atk * 2.75f, spec.staggerPower, fxColor, crit = true)
                    screenShake = 6f
                }
            }
            HeroClass.SHADOW -> when (skillIndex) {
                0 -> {
                    val tx = playerX + cos(facingAngle) * 1.3f
                    val ty = playerY + sin(facingAngle) * 1.3f
                    playerLungeVx = cos(facingAngle) * 5.2f
                    playerLungeVy = sin(facingAngle) * 5.2f
                    slashArcs += SlashArcVfx(playerX, playerY, 0.6f, facingAngle, 2.0f, SlashStyle.ARC_CW, fxColor, duration = 0.22f)
                    slashArcs += SlashArcVfx(playerX, playerY, 0.65f, facingAngle, 2.1f, SlashStyle.ARC_CCW, Color.White, duration = 0.24f)
                    rings += GroundRingVfx(tx, ty, 2.0f, 0f, 0.25f, fxColor)
                    hitArea(tx, ty, 2.2f, atk * 1.8f, spec.staggerPower, fxColor, crit = true)
                }
                1 -> {
                    if (nearest != null) {
                        afterimages += AfterimageGhost(playerX, playerY, playerZ, playerScaleX, fxColor, duration = 0.36f)
                        playerX = (nearest.wx - cos(facingAngle) * 1.1f).coerceIn(2.5f, MAP_SIZE - 2.5f)
                        playerY = (nearest.wy - sin(facingAngle) * 1.1f).coerceIn(2.5f, MAP_SIZE - 2.5f)
                        playerVz = 4.2f
                        slashArcs += SlashArcVfx(playerX, playerY, 0.65f, facingAngle, 1.9f, SlashStyle.THRUST, fxColor, duration = 0.25f)
                        rings += GroundRingVfx(nearest.wx, nearest.wy, 1.8f, 0f, 0.35f, fxColor, filled = true)
                        applyDamageToMonster(nearest, atk * 2.2f, spec.staggerPower, fxColor, isCrit = true)
                    }
                }
                2 -> {
                    for (offsetDeg in listOf(-0.35f, -0.17f, 0f, 0.17f, 0.35f)) {
                        val ang = facingAngle + offsetDeg
                        projectiles += ProjectileVfx(
                            wx = playerX,
                            wy = playerY,
                            wz = 0.7f,
                            vx = cos(ang) * 11f,
                            vy = sin(ang) * 11f,
                            life = 0.6f,
                            maxLife = 0.6f,
                            color = fxColor,
                            radius = 0.45f,
                            damage = atk * 0.95f,
                            stagger = 8f,
                            applyBurn = true
                        )
                    }
                }
                3 -> {
                    playerVz = 5.6f
                    slashArcs += SlashArcVfx(playerX, playerY, 0.65f, facingAngle, 3.2f, SlashStyle.WHIRLWIND, fxColor, duration = 0.36f)
                    impacts += ImpactVfx(playerX, playerY, 0.6f, fxColor, intensity = 1.6f)
                    spawnBurstParticles(playerX, playerY, 0.5f, fxColor, count = 14, speed = 5.0f)
                    rings += GroundRingVfx(playerX, playerY, 3.6f, 0f, 0.45f, fxColor, filled = true)
                    hitArea(playerX, playerY, 3.6f, atk * 2.85f, spec.staggerPower, fxColor, crit = true)
                    screenShake = 5f
                }
            }
            HeroClass.MAGE -> when (skillIndex) {
                0 -> {
                    slashArcs += SlashArcVfx(playerX, playerY, 0.8f, facingAngle, 1.3f, SlashStyle.THRUST, fxColor, duration = 0.22f)
                    projectiles += ProjectileVfx(
                        wx = playerX,
                        wy = playerY,
                        wz = 0.9f,
                        vx = cos(facingAngle) * 9.5f,
                        vy = sin(facingAngle) * 9.5f,
                        life = 0.85f,
                        maxLife = 0.85f,
                        color = fxColor,
                        radius = 0.85f,
                        damage = atk * 1.75f,
                        stagger = spec.staggerPower,
                        applyBurn = true
                    )
                }
                1 -> {
                    val tx = nearest?.wx ?: (playerX + cos(facingAngle) * 3.0f)
                    val ty = nearest?.wy ?: (playerY + sin(facingAngle) * 3.0f)
                    impacts += ImpactVfx(tx, ty, 0.45f, fxColor, intensity = 1.4f)
                    spawnBurstParticles(tx, ty, 0.35f, fxColor, count = 12, speed = 4.6f)
                    rings += GroundRingVfx(tx, ty, 3.4f, 0f, 0.55f, fxColor, filled = true)
                    monsters.filter { hypot(it.wx - tx, it.wy - ty) <= 3.4f }.forEach { m ->
                        m.freezeTimer = 4.5f
                        applyDamageToMonster(m, atk * 1.35f, spec.staggerPower, fxColor, isCrit = false)
                    }
                }
                2 -> {
                    val tx = nearest?.wx ?: (playerX + cos(facingAngle) * 3.5f)
                    val ty = nearest?.wy ?: (playerY + sin(facingAngle) * 3.5f)
                    impacts += ImpactVfx(tx, ty, 0.7f, fxColor, intensity = 1.5f)
                    spawnBurstParticles(tx, ty, 0.6f, fxColor, count = 14, speed = 5.2f)
                    rings += GroundRingVfx(tx, ty, 3.2f, 0f, 0.35f, fxColor)
                    monsters.filter { hypot(it.wx - tx, it.wy - ty) <= 3.5f }.forEach { m ->
                        val isFrozen = m.freezeTimer > 0f
                        val mult = if (isFrozen) 1.65f else 1.0f
                        applyDamageToMonster(m, atk * 1.6f * mult, spec.staggerPower, fxColor, isCrit = isFrozen)
                        if (isFrozen) {
                            floatingTexts += FloatingText(m.wx, m.wy, 1.8f, "KIRILMA x1.6!", fxColor, 0f, 1.0f, true)
                        }
                    }
                    screenShake = 3f
                }
                3 -> {
                    playerVz = 4.2f
                    val tx = nearest?.wx ?: (playerX + cos(facingAngle) * 3.5f)
                    val ty = nearest?.wy ?: (playerY + sin(facingAngle) * 3.5f)
                    impacts += ImpactVfx(tx, ty, 0.55f, fxColor, intensity = 2.0f)
                    spawnBurstParticles(tx, ty, 0.5f, fxColor, count = 20, speed = 6.2f)
                    rings += GroundRingVfx(tx, ty, 4.2f, 0f, 0.65f, fxColor, filled = true)
                    hitArea(tx, ty, 4.2f, atk * 3.0f, spec.staggerPower, fxColor, crit = true)
                    screenShake = 7f
                }
            }
            HeroClass.PRIEST -> when (skillIndex) {
                0 -> {
                    slashArcs += SlashArcVfx(playerX, playerY, 0.8f, facingAngle, 1.3f, SlashStyle.THRUST, fxColor, duration = 0.22f)
                    projectiles += ProjectileVfx(
                        wx = playerX,
                        wy = playerY,
                        wz = 0.8f,
                        vx = cos(facingAngle) * 11f,
                        vy = sin(facingAngle) * 11f,
                        life = 0.75f,
                        maxLife = 0.75f,
                        color = fxColor,
                        radius = 0.6f,
                        damage = atk * 1.55f,
                        stagger = spec.staggerPower
                    )
                    resource = min(maxResource, resource + 16f)
                }
                1 -> {
                    val heal = maxHp * 0.25f
                    hp = min(maxHp, hp + heal)
                    impacts += ImpactVfx(playerX, playerY, 0.6f, fxColor, intensity = 1.3f)
                    spawnBurstParticles(playerX, playerY, 0.4f, fxColor, count = 12, speed = 4.0f)
                    floatingTexts += FloatingText(playerX, playerY, 1.4f, "+${heal.toInt()} CAN", fxColor, 0f, 1.0f, true)
                    rings += GroundRingVfx(playerX, playerY, 3.4f, 0f, 0.5f, fxColor, filled = true)
                    hitArea(playerX, playerY, 3.4f, atk * 1.4f, spec.staggerPower, fxColor, crit = false)
                }
                2 -> {
                    totems += ActiveTotem(playerX, playerY, life = 6.0f, pulseTimer = 0.2f)
                    spawnBurstParticles(playerX, playerY, 0.3f, fxColor, count = 10, speed = 3.6f)
                    rings += GroundRingVfx(playerX, playerY, 2.2f, 0f, 0.4f, fxColor)
                }
                3 -> {
                    playerVz = 5.0f
                    shield = 110f + heroLevel * 12f
                    shieldTimer = 6.0f
                    impacts += ImpactVfx(playerX, playerY, 0.75f, fxColor, intensity = 1.85f)
                    spawnBurstParticles(playerX, playerY, 0.6f, fxColor, count = 18, speed = 5.6f)
                    rings += GroundRingVfx(playerX, playerY, 4.0f, 0f, 0.6f, fxColor, filled = true)
                    hitArea(playerX, playerY, 4.0f, atk * 2.3f, spec.staggerPower, fxColor, crit = true)
                    screenShake = 4f
                }
            }
        }
    }

    fun drinkPotion(customHeal: Float? = null, consumeEquippedCharge: Boolean = true): Boolean {
        if (hp >= maxHp * 0.99f) return false
        val baseHeal = when {
            customHeal != null -> customHeal
            equippedPotionPower > 0 -> max(maxHp * 0.36f, equippedPotionPower.toFloat())
            else -> maxHp * 0.42f
        }
        hp = min(maxHp, hp + baseHeal)
        resource = min(maxResource, resource + 30f)
        if (consumeEquippedCharge && equippedPotionPower > 0) {
            pendingRewards += CombatRewardEvent(potionsConsumed = 1)
        }
        rings += GroundRingVfx(playerX, playerY, 1.6f, 0f, 0.45f, Color(0xFF2ECC71))
        floatingTexts += FloatingText(playerX, playerY, 1.5f, "+${baseHeal.toInt()}", Color(0xFF2ECC71), 0f, 1.0f, true)
        return true
    }

    private fun hitArea(cx: Float, cy: Float, radius: Float, dmg: Float, staggerAmt: Float, color: Color, crit: Boolean) {
        monsters.filter { hypot(it.wx - cx, it.wy - cy) <= radius }.forEach { m ->
            applyDamageToMonster(m, dmg, staggerAmt, color, isCrit = crit)
        }
    }

    private fun spawnDustPuff(wx: Float, wy: Float) {
        repeat(2) {
            val ang = Random.nextFloat() * 6.28f
            val spd = 0.8f + Random.nextFloat() * 1.0f
            particles += ParticleVfx(
                wx = wx + (Random.nextFloat() - 0.5f) * 0.28f,
                wy = wy + (Random.nextFloat() - 0.5f) * 0.28f,
                wz = 0.06f,
                vx = cos(ang) * spd,
                vy = sin(ang) * spd,
                vz = 1.0f + Random.nextFloat() * 0.9f,
                color = Color(0xFFD6CFC2),
                size = 3.8f + Random.nextFloat() * 2.5f,
                gravity = 4.5f,
                duration = 0.34f
            )
        }
    }

    private fun spawnBurstParticles(
        wx: Float,
        wy: Float,
        wz: Float,
        color: Color,
        count: Int = 8,
        speed: Float = 4.4f
    ) {
        repeat(count) {
            val ang = Random.nextFloat() * 6.28f
            val spd = speed * (0.45f + Random.nextFloat() * 0.75f)
            particles += ParticleVfx(
                wx = wx,
                wy = wy,
                wz = wz,
                vx = cos(ang) * spd,
                vy = sin(ang) * spd,
                vz = 2.4f + Random.nextFloat() * 3.8f,
                color = if (it % 3 == 0) Color.White else color,
                size = 3.5f + Random.nextFloat() * 3.8f,
                gravity = 15f,
                duration = 0.32f + Random.nextFloat() * 0.22f
            )
        }
    }

    private fun applyDamageToMonster(
        m: MonsterEntity,
        rawDamage: Float,
        staggerDmg: Float,
        color: Color,
        isCrit: Boolean
    ) {
        if (m.hp <= 0f) return
        val staggerBonus = if (m.staggerTimer > 0f) 1.5f else 1.0f
        val finalDmg = max(1f, rawDamage * staggerBonus)
        m.hp -= finalDmg
        m.hitFlash = 1.0f
        m.squashY = if (isCrit || staggerBonus > 1f) 0.72f else 0.82f
        focusedMonsterId = m.id

        if (!m.isDummy) {
            val kbAng = atan2(m.wy - playerY, m.wx - playerX)
            val kbForce = if (m.isBoss) 1.4f else if (isCrit) 4.4f else 2.8f
            m.knockVx = cos(kbAng) * kbForce
            m.knockVy = sin(kbAng) * kbForce
            if (isCrit || staggerBonus > 1f) {
                m.vz = max(m.vz, if (m.isBoss) 1.8f else 3.4f)
            }
        }

        impacts += ImpactVfx(
            wx = m.wx,
            wy = m.wy,
            wz = m.wz + 0.65f,
            color = if (staggerBonus > 1f) Color(0xFFFACC15) else color,
            intensity = if (isCrit || staggerBonus > 1f) 1.45f else 1.0f
        )
        spawnBurstParticles(
            wx = m.wx,
            wy = m.wy,
            wz = m.wz + 0.6f,
            color = if (staggerBonus > 1f) Color(0xFFFACC15) else color,
            count = if (isCrit) 10 else 6,
            speed = if (isCrit) 5.2f else 3.8f
        )

        if (runeElement == RuneElement.HOLY) {
            hp = min(maxHp, hp + 6f)
        }

        if (m.staggerTimer <= 0f) {
            m.stagger -= staggerDmg
            if (m.stagger <= 0f) {
                m.stagger = 0f
                m.staggerTimer = 2.6f
                m.vz = max(m.vz, 4.2f)
                screenShake = 4f
                impacts += ImpactVfx(m.wx, m.wy, 0.7f, Color(0xFFFACC15), intensity = 1.8f)
                floatingTexts += FloatingText(m.wx, m.wy, 2.0f, "DENGE KIRILDI!", Color(0xFFFACC15), 0f, 1.15f, true)
            }
        }

        val dmgText = if (isCrit || staggerBonus > 1f) "${finalDmg.toInt()}!" else "${finalDmg.toInt()}"
        floatingTexts += FloatingText(
            wx = m.wx + (Random.nextFloat() - 0.5f) * 0.5f,
            wy = m.wy + (Random.nextFloat() - 0.5f) * 0.5f,
            wz = 1.3f,
            text = dmgText,
            color = if (staggerBonus > 1f) Color(0xFFFACC15) else color,
            age = 0f,
            isCrit = isCrit || staggerBonus > 1f
        )
    }

    private fun damagePlayer(amount: Float) {
        var remaining = amount
        if (shield > 0f) {
            val absorbed = min(shield, remaining)
            shield -= absorbed
            remaining -= absorbed
            impacts += ImpactVfx(playerX, playerY, playerZ + 0.65f, Color(0xFF38D9E8), intensity = 0.95f)
            spawnBurstParticles(playerX, playerY, playerZ + 0.65f, Color(0xFF38D9E8), count = 5, speed = 3.4f)
        }
        if (remaining > 0f) {
            hp -= remaining
            screenShake = 3.5f
            playerSquashY = 0.78f
            impacts += ImpactVfx(playerX, playerY, playerZ + 0.65f, Color(0xFFEF4444), intensity = 1.1f)
            spawnBurstParticles(playerX, playerY, playerZ + 0.65f, Color(0xFFEF4444), count = 7, speed = 4.0f)
            floatingTexts += FloatingText(playerX, playerY, 1.4f, "-${remaining.toInt()}", Color(0xFFD9534F), 0f)
            if (hp <= 0f) {
                // Respawn safely back in Valengrad like classic MMORPG resurrection
                val msg = if (activeDungeon != null) "Zindandan Çekildi • Valengrad" else "Valengrad'a Dönüldü"
                floatingTexts += FloatingText(playerX, playerY, 1.8f, msg, Color(0xFFE4B858), 0f, 1.4f, true)
                loadZone(WorldZone.VALENGRAD)
            }
        }
    }

    private fun handleMonsterDefeated(m: MonsterEntity) {
        pendingRewards += CombatRewardEvent(
            xpGained = m.xpReward,
            goldGained = m.goldReward,
            killsGained = 1L,
            bossKilled = m.isBoss
        )
        rings += GroundRingVfx(m.wx, m.wy, if (m.isBoss) 3.4f else 2.2f, 0f, 0.45f, m.accentColor)
        impacts += ImpactVfx(m.wx, m.wy, 0.7f, m.accentColor, intensity = if (m.isBoss) 2.2f else 1.55f)
        spawnBurstParticles(m.wx, m.wy, 0.65f, m.accentColor, count = if (m.isBoss) 22 else 14, speed = if (m.isBoss) 6.4f else 4.8f)

        // Drop glowing loot orb on chance or guaranteed on Boss
        val shouldDropItem = m.isBoss || Random.nextFloat() < 0.35f
        if (shouldDropItem) {
            val rarity = when {
                m.isBoss && Random.nextFloat() < 0.35f -> ItemRarity.LEGENDARY
                m.isBoss -> ItemRarity.EPIC
                Random.nextFloat() < 0.35f -> ItemRarity.RARE
                else -> ItemRarity.COMMON
            }
            val slot = if (Random.nextFloat() < 0.55f) ItemSlot.WEAPON else ItemSlot.ARMOR
            val prefix = when (rarity) {
                ItemRarity.COMMON -> "Demir"
                ItemRarity.RARE -> "Valengrad"
                ItemRarity.EPIC -> "Kadim"
                ItemRarity.LEGENDARY -> "Efsanevi Mühür"
            }
            val noun = if (slot == ItemSlot.WEAPON) {
                when (heroClass) {
                    HeroClass.KNIGHT -> "Kılıcı"
                    HeroClass.SHADOW -> "Hançeri"
                    HeroClass.MAGE -> "Asası"
                    HeroClass.PRIEST -> "Ruh Asası"
                }
            } else {
                "Zırhı"
            }
            val bonus = (m.level * 3L) + when (rarity) {
                ItemRarity.COMMON -> 8L
                ItemRarity.RARE -> 18L
                ItemRarity.EPIC -> 34L
                ItemRarity.LEGENDARY -> 58L
            }
            lootOrbs += LootOrb(
                id = nextEntityId++,
                wx = m.wx,
                wy = m.wy,
                gold = m.goldReward / 2L + 5L,
                itemName = "$prefix $noun",
                slot = slot,
                rarity = rarity,
                powerBonus = bonus
            )
        } else {
            lootOrbs += LootOrb(
                id = nextEntityId++,
                wx = m.wx,
                wy = m.wy,
                gold = 8L + m.level * 2L,
                itemName = null,
                slot = null,
                rarity = null,
                powerBonus = 0L
            )
        }
    }

    private fun findNearestMonster(maxRange: Float): MonsterEntity? {
        return monsters
            .filter { it.hp > 0f }
            .minByOrNull { hypot(it.wx - playerX, it.wy - playerY) }
            ?.takeIf { hypot(it.wx - playerX, it.wy - playerY) <= maxRange }
    }

    fun computeIsoMetrics(canvasSize: Size): IsoMetrics {
        val minDim = min(canvasSize.width, canvasSize.height).coerceAtLeast(360f)
        val baseTileW = (minDim * 0.165f).coerceIn(130f, 212f)
        val tileW = baseTileW * cameraZoom
        val tileH = tileW * 0.5f
        val zScale = tileW * 0.34f
        return IsoMetrics(tileW = tileW, tileH = tileH, zScale = zScale)
    }

    fun handleMapTap(screenTap: Offset, canvasSize: Size) {
        val metrics = computeIsoMetrics(canvasSize)
        val camCenterX = canvasSize.width * 0.5f
        val camCenterY = canvasSize.height * 0.48f
        val camOffset = worldToIso(playerX, playerY, 0f, metrics)
        val dx = screenTap.x - camCenterX + camOffset.x
        val dy = screenTap.y - camCenterY + camOffset.y

        // Inverse isometric projection
        val halfW = metrics.tileW * 0.5f
        val halfH = metrics.tileH * 0.5f
        val wx = (dx / halfW + dy / halfH) * 0.5f
        val wy = (dy / halfH - dx / halfW) * 0.5f
        moveTarget = wx.coerceIn(2.2f, MAP_SIZE - 2.2f) to wy.coerceIn(2.2f, MAP_SIZE - 2.2f)
        rings += GroundRingVfx(moveTarget!!.first, moveTarget!!.second, 0.75f, 0f, 0.35f, Color(0xFF38D9E8))
    }

    fun toggleAutoHunt() {
        autoHuntEnabled = !autoHuntEnabled
        moveTarget = null
        autoMoving = false
        autoHuntStatus = when {
            !autoHuntEnabled -> "Beklemede"
            zone.isSafeHub -> "Valengrad • Eğitim / Bölge Geçişi"
            else -> "Hedef Aranıyor"
        }
        floatingTexts += FloatingText(
            wx = playerX,
            wy = playerY,
            wz = 1.6f,
            text = if (autoHuntEnabled) "OTO AV AKTİF" else "OTO AV KAPALI",
            color = if (autoHuntEnabled) Color(0xFF38D9E8) else Color(0xFF94A3B8),
            age = 0f,
            duration = 1.1f,
            isCrit = true
        )
    }

    private fun stepAutoHunt(dt: Float) {
        val specs = skillsForClass(heroClass)

        // 1. Survival: Heal or auto-potion when below 45% HP
        if (hp < maxHp * 0.45f) {
            val priestHealReady = heroClass == HeroClass.PRIEST &&
                skillCooldowns[1] <= 0f &&
                attackCooldown <= 0.08f &&
                resource >= specs[1].resourceCost
            if (priestHealReady) {
                castSkill(1)
                autoHuntStatus = "Oto Şifa (Kutsal Alan)"
                return
            }
            if (autoPotionCooldown <= 0f && drinkPotion()) {
                autoPotionCooldown = 5.0f
                autoHuntStatus = "Oto İksir Kullanıldı"
            }
        }

        // 2. Smart Telegraph Dodge: Dash out of imminent Boss AoE
        val hazard = monsters.firstOrNull { m ->
            m.hp > 0f &&
                m.telegraphTimer in 0.05f..0.48f &&
                hypot(playerX - m.telegraphX, playerY - m.telegraphY) <= m.telegraphRadius + 0.35f
        }
        if (hazard != null && dashCooldown <= 0f) {
            val escX = playerX - hazard.telegraphX
            val escY = playerY - hazard.telegraphY
            val escLen = hypot(escX, escY)
            facingAngle = if (escLen > 0.05f) atan2(escY, escX) else facingAngle + 1.57f
            triggerDash()
            autoHuntStatus = "Alan Saldırısından Kaçınıyor!"
            return
        }

        // 3. Priority Loot Orb Pickup
        val nearestOrb = lootOrbs
            .map { it to hypot(it.wx - playerX, it.wy - playerY) }
            .filter { it.second <= 9.5f }
            .minByOrNull { it.second }
            ?.first
        if (nearestOrb != null) {
            val dx = nearestOrb.wx - playerX
            val dy = nearestOrb.wy - playerY
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)
            if (dist > 0.85f) {
                playerX = (playerX + (dx / dist) * heroClass.baseSpeed * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
                playerY = (playerY + (dy / dist) * heroClass.baseSpeed * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
                facingAngle = atan2(dy, dx)
                autoMoving = true
                autoHuntStatus = "Ganimet Toplanıyor"
                return
            }
        }

        // 4. Chase & Combat Nearest Target
        val target = monsters
            .filter { it.hp > 0f && (activeDungeon != null || !zone.isSafeHub || it.isDummy) }
            .minByOrNull { hypot(it.wx - playerX, it.wy - playerY) }

        if (target == null) {
            autoHuntStatus = when {
                activeDungeon != null && dungeonCompleted -> "Zindan Temizlendi!"
                activeDungeon != null -> "Sonraki Dalga Hazırlanıyor..."
                zone.isSafeHub -> "Valengrad • Av Bölgesine Geç"
                else -> "Yeni Hedef Bekleniyor"
            }
            return
        }

        focusedMonsterId = target.id
        val dx = target.wx - playerX
        val dy = target.wy - playerY
        val dist = hypot(dx, dy)
        facingAngle = atan2(dy, dx)

        val desiredRange = (heroClass.attackRange * 0.85f).coerceAtLeast(1.35f)
        if (dist > desiredRange) {
            val len = dist.coerceAtLeast(0.001f)
            playerX = (playerX + (dx / len) * heroClass.baseSpeed * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
            playerY = (playerY + (dy / len) * heroClass.baseSpeed * dt).coerceIn(2.2f, MAP_SIZE - 2.2f)
            autoMoving = true
            autoHuntStatus = "Hedefe İlerliyor: ${target.nameTr}"
            return
        }

        autoHuntStatus = "Oto Savaş: ${target.nameTr}"

        // Smart skill rotation (3 -> 2 -> 1 -> 0) + basic attacks
        if (attackCooldown <= 0.08f) {
            val readySkill = listOf(3, 2, 1, 0).firstOrNull { idx ->
                val spec = specs.getOrNull(idx) ?: return@firstOrNull false
                val skipDefensive = (heroClass == HeroClass.KNIGHT && idx == 2 && shield > 0f) ||
                    (heroClass == HeroClass.PRIEST && idx == 1 && hp > maxHp * 0.85f)
                !skipDefensive && skillCooldowns[idx] <= 0f && resource >= spec.resourceCost
            }
            if (readySkill != null) {
                castSkill(readySkill)
            }
        }
        triggerBasicAttack()
    }

    fun snapshotHud(): HudSnapshot {
        val target = monsters.firstOrNull { it.id == focusedMonsterId && it.hp > 0f }
            ?: monsters.firstOrNull { it.isBoss && it.hp > 0f }
        val nearPortal = props.any { it.type == PropType.PORTAL_RING && hypot(it.wx - playerX, it.wy - playerY) < 2.8f }
        val nearSmith = props.any { it.type == PropType.FORGE_ANVIL && hypot(it.wx - playerX, it.wy - playerY) < 3.0f }

        return HudSnapshot(
            hp = hp.toInt().coerceAtLeast(0),
            maxHp = maxHp.toInt().coerceAtLeast(1),
            resource = resource.toInt().coerceAtLeast(0),
            maxResource = maxResource.toInt().coerceAtLeast(1),
            shield = shield.toInt().coerceAtLeast(0),
            dashCooldown = dashCooldown,
            skillCooldowns = skillCooldowns.toList(),
            targetName = target?.let { "${it.nameTr} (Sv.${it.level})" },
            targetHp = target?.hp?.toInt()?.coerceAtLeast(0) ?: 0,
            targetMaxHp = target?.maxHp?.toInt()?.coerceAtLeast(1) ?: 1,
            targetStagger = target?.stagger ?: 0f,
            targetMaxStagger = target?.maxStagger ?: 1f,
            targetIsBoss = target?.isBoss == true,
            zoneTitle = activeDungeon?.titleTr ?: zone.titleTr,
            nearPortal = nearPortal,
            nearSmith = nearSmith,
            comboStep = comboStep,
            autoHuntEnabled = autoHuntEnabled,
            autoHuntStatus = autoHuntStatus,
            dungeonRun = activeDungeon?.let { d ->
                DungeonRunSnapshot(
                    dungeon = d,
                    currentWave = dungeonWave,
                    totalWaves = d.totalWaves,
                    enemiesRemaining = monsters.count { it.hp > 0f },
                    elapsedSec = dungeonElapsed.toInt(),
                    completed = dungeonCompleted
                )
            },
            cameraZoomLabel = currentZoomLabel()
        )
    }

    fun worldToIso(wx: Float, wy: Float, wz: Float, metrics: IsoMetrics): Offset {
        val sx = (wx - wy) * (metrics.tileW * 0.5f)
        val sy = (wx + wy) * (metrics.tileH * 0.5f) - wz * metrics.zScale
        return Offset(sx, sy)
    }

    fun render(scope: DrawScope, textMeasurer: TextMeasurer, assets: EldoriaWorldAssets) {
        scope.renderEldoriaWorld(this, textMeasurer, assets)
    }
}
