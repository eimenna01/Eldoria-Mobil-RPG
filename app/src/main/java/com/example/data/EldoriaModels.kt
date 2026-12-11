package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.KnightGold
import com.example.ui.theme.MageCyan
import com.example.ui.theme.PriestEmerald
import com.example.ui.theme.RarityCommon
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.RarityRare
import com.example.ui.theme.ShadowAmethyst
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class HeroClass(
    val titleTr: String,
    val roleTr: String,
    val resourceNameTr: String,
    val subclasses: List<String>,
    val accentColor: Color,
    val baseHp: Int,
    val baseAttack: Int,
    val baseSpeed: Float,
    val attackRange: Float,
    val loreTr: String,
    val attackRating: Int,
    val defenseRating: Int,
    val speedRating: Int,
    val critRating: Int,
    val controlRating: Int,
    val baseDefense: Int,
    val critChancePct: Int
) {
    KNIGHT(
        titleTr = "Savaşçı",
        roleTr = "Tank / Öncü",
        resourceNameTr = "Azim",
        subclasses = listOf("Kutsal Muhafız", "İntikamcı"),
        accentColor = KnightGold,
        baseHp = 320,
        baseAttack = 26,
        baseSpeed = 3.6f,
        attackRange = 2.0f,
        loreTr = "Ağır zırhı ve kalkanıyla darbeleri kırar, Azim biriktirip düşman dengesini parçalar.",
        attackRating = 68,
        defenseRating = 96,
        speedRating = 58,
        critRating = 55,
        controlRating = 90,
        baseDefense = 42,
        critChancePct = 12
    ),
    MAGE(
        titleTr = "Büyücü",
        roleTr = "Menzilli Alan DPS",
        resourceNameTr = "Mana",
        subclasses = listOf("Alev Üstadı", "Zaman Büyücüsü"),
        accentColor = MageCyan,
        baseHp = 190,
        baseAttack = 38,
        baseSpeed = 3.85f,
        attackRange = 5.4f,
        loreTr = "Ateş, Buz ve Yıldırım rezonanslarıyla kalabalık sürüleri uzak mesafeden yok eder.",
        attackRating = 95,
        defenseRating = 42,
        speedRating = 66,
        critRating = 80,
        controlRating = 88,
        baseDefense = 18,
        critChancePct = 18
    ),
    SHADOW(
        titleTr = "Hırsız",
        roleTr = "Yakın Menzil Suikast",
        resourceNameTr = "Enerji",
        subclasses = listOf("Gölge Bıçağı", "Fırtına Kılıcı"),
        accentColor = ShadowAmethyst,
        baseHp = 210,
        baseAttack = 34,
        baseSpeed = 4.5f,
        attackRange = 1.85f,
        loreTr = "Yüksek çeviklik, animasyon iptalli çift hançer komboları ve ölümcül kritik darbeler.",
        attackRating = 89,
        defenseRating = 52,
        speedRating = 98,
        critRating = 96,
        controlRating = 60,
        baseDefense = 24,
        critChancePct = 28
    ),
    PRIEST(
        titleTr = "Şifacı",
        roleTr = "Destek / Savaş Şamanı",
        resourceNameTr = "Ruh",
        subclasses = listOf("Işık Rahibi", "Savaş Şamanı"),
        accentColor = PriestEmerald,
        baseHp = 250,
        baseAttack = 28,
        baseSpeed = 3.9f,
        attackRange = 4.4f,
        loreTr = "Ruh Totemi diker, kutsal ışıkla yaraları sarar ve lanet dalgalarıyla alanı kontrol eder.",
        attackRating = 64,
        defenseRating = 74,
        speedRating = 70,
        critRating = 62,
        controlRating = 82,
        baseDefense = 30,
        critChancePct = 15
    );

    companion object {
        fun fromRaw(raw: String?): HeroClass =
            entries.firstOrNull { it.name == raw } ?: KNIGHT
    }
}

enum class RuneElement(val titleTr: String, val color: Color, val bonusDescTr: String) {
    NONE("Rün Yok", Color(0xFF64748B), "Silah soketi boş"),
    FIRE("Ateş Rünü", Color(0xFFF97316), "+%15 Yakıcı Hasar"),
    ICE("Buz Rünü", Color(0xFF38BDF8), "Saldırılarda %25 Yavaşlatma"),
    LIGHTNING("Yıldırım Rünü", Color(0xFFFACC15), "Donmuş hedefe x1.5 Şok"),
    HOLY("Işık Rünü", Color(0xFF34D399), "Her vuruşta +6 Can Yenileme");

    companion object {
        fun fromRaw(raw: String?): RuneElement =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class WorldZone(
    val titleTr: String,
    val subtitleTr: String,
    val recommendedLevel: Int,
    val isSafeHub: Boolean
) {
    VALENGRAD("Valengrad", "Başkent • Güvenli Alan", 1, true),
    WHISPER_WOODS("Fısıltı Ormanı", "Sv. 1-10 • Av & Boss", 1, false),
    FROST_PEAK("Buzul Zirve", "Sv. 10-25 • Elit Bölge", 10, false),
    ASH_CITADEL("Kül Vadisi", "Sv. 20+ • Dünya Bossu", 20, false);

    companion object {
        fun fromRaw(raw: String?): WorldZone =
            entries.firstOrNull { it.name == raw } ?: VALENGRAD
    }
}

enum class SoloDungeon(
    val titleTr: String,
    val subtitleTr: String,
    val recommendedLevel: Int,
    val rewardXp: Long,
    val rewardGold: Long,
    val accentColor: Color,
    val floorColor: Color,
    val wallColor: Color,
    val bossName: String,
    val totalWaves: Int = 3
) {
    SHADOW_VAULT(
        titleTr = "Gölge Mahzeni",
        subtitleTr = "Sv. 1+ • 3 Dalga + Mahzen Boss",
        recommendedLevel = 1,
        rewardXp = 240L,
        rewardGold = 180L,
        accentColor = Color(0xFFA855F7),
        floorColor = Color(0xFF211C3A),
        wallColor = Color(0xFF332B56),
        bossName = "Mahzen Gardiyanı Vex"
    ),
    FROST_SANCTUM(
        titleTr = "Buzul Tapınağı",
        subtitleTr = "Sv. 8+ • 3 Dalga + Ayaz Boss",
        recommendedLevel = 8,
        rewardXp = 520L,
        rewardGold = 380L,
        accentColor = Color(0xFF38BDF8),
        floorColor = Color(0xFF142B3E),
        wallColor = Color(0xFF1F425E),
        bossName = "Ayaz Kraliçesi Lyra"
    ),
    ANCIENT_SEALS(
        titleTr = "Kadim Mühür Zindanı",
        subtitleTr = "Sv. 16+ • 3 Dalga + Ejderha Boss",
        recommendedLevel = 16,
        rewardXp = 980L,
        rewardGold = 720L,
        accentColor = Color(0xFFF59E0B),
        floorColor = Color(0xFF2D1418),
        wallColor = Color(0xFF4B1E24),
        bossName = "Kızıl Ejder Lordu Ignis"
    )
}

data class DungeonRunSnapshot(
    val dungeon: SoloDungeon,
    val currentWave: Int,
    val totalWaves: Int,
    val enemiesRemaining: Int,
    val elapsedSec: Int,
    val completed: Boolean
)

enum class ItemSlot(val titleTr: String) {
    WEAPON("Silah"),
    ARMOR("Zırh"),
    RUNE("Rün"),
    POTION("İksir");

    companion object {
        fun fromRaw(raw: String?): ItemSlot =
            entries.firstOrNull { it.name == raw } ?: WEAPON
    }
}

enum class ItemRarity(val titleTr: String, val color: Color) {
    COMMON("Sıradan", RarityCommon),
    RARE("Nadir", RarityRare),
    EPIC("Destansı", RarityEpic),
    LEGENDARY("Efsanevi", RarityLegendary);

    companion object {
        fun fromRaw(raw: String?): ItemRarity =
            entries.firstOrNull { it.name == raw } ?: COMMON
    }
}

data class SkillSpec(
    val index: Int,
    val nameTr: String,
    val descTr: String,
    val cooldownSec: Float,
    val resourceCost: Int,
    val staggerPower: Float,
    val color: Color
)

data class SkillTreeNode(
    val id: String,
    val tier: Int, // 0 = Kök, 1 = Dal 1-2, 2 = Uzmanlık 1-2, 3 = Nihai
    val branch: Int, // 0 = Merkez, -1 = Sol Dal, 1 = Sağ Dal
    val titleTr: String,
    val tagTr: String,
    val descTr: String,
    val unlockLevel: Int,
    val cooldownText: String,
    val color: Color
)

fun skillTreeForClass(heroClass: HeroClass): List<SkillTreeNode> = when (heroClass) {
    HeroClass.KNIGHT -> listOf(
        SkillTreeNode("k_root", 0, 0, "Demir Duruş", "Kök • Sv.1", "3'lü kılıç kombosu ve kalkan savunması ile Azim üretir.", 1, "Temel", KnightGold),
        SkillTreeNode("k_b1", 1, -1, "Kalkan Darbesi", "Aktif 1 • Sv.1", "Öndeki düşmanları sersemletir ve 45 denge kırar.", 1, "3.5 sn • 15 Azim", KnightGold),
        SkillTreeNode("k_b2", 1, 1, "Kutsal Kesiş", "Aktif 2 • Sv.3", "Geniş yay çizerek ağır fiziksel alan hasarı verir.", 3, "5.0 sn • 20 Azim", Color(0xFFFDE047)),
        SkillTreeNode("k_s1", 2, -1, "Cesaret Kükremesi", "Muhafız Dalı • Sv.6", "5 sn kalkan açar ve çevredeki düşman agro'sunu çeker.", 6, "8.0 sn • 25 Azim", Color(0xFF38D9E8)),
        SkillTreeNode("k_s2", 2, 1, "İntikam Çeliği", "İntikamcı Dalı • Sv.6", "Zırh delici pasif: Düşük canda +25% saldırı gücü.", 6, "Pasif", Color(0xFFF97316)),
        SkillTreeNode("k_ult", 3, 0, "Gök Mührü", "Nihai • Sv.10", "Zıplayıp yere iner; devasa alan hasarı ve 70 denge kırımı.", 10, "11.0 sn • 35 Azim", Color(0xFFF59E0B))
    )
    HeroClass.MAGE -> listOf(
        SkillTreeNode("m_root", 0, 0, "Eter Kıvılcımı", "Kök • Sv.1", "Uzak menzilli büyü atışları ile her isabette Mana toplar.", 1, "Temel", MageCyan),
        SkillTreeNode("m_b1", 1, -1, "Alev Küresi", "Aktif 1 • Sv.1", "Patlayan ateş topu fırlatır ve hedefi yakar.", 1, "2.8 sn • 18 Mana", Color(0xFFF97316)),
        SkillTreeNode("m_b2", 1, 1, "Buzul Çemberi", "Aktif 2 • Sv.3", "Alan içini dondurur ve hareket hızını %50 düşürür.", 3, "6.0 sn • 24 Mana", MageCyan),
        SkillTreeNode("m_s1", 2, -1, "Yıldırım Zinciri", "Rezonans • Sv.6", "Donmuş hedeflere çarptığında x1.65 Kırılma hasarı vurur.", 6, "5.5 sn • 26 Mana", Color(0xFFFACC15)),
        SkillTreeNode("m_s2", 2, 1, "Zaman Bükümü", "Zaman Dalı • Sv.6", "Büyü bekleme sürelerini %15 azaltır, menzil artırır.", 6, "Pasif", Color(0xFFA855F7)),
        SkillTreeNode("m_ult", 3, 0, "Eter Meteoru", "Nihai • Sv.10", "Gökyüzünden dev mühür meteoru indirerek 75 denge kırar.", 10, "11.5 sn • 45 Mana", Color(0xFF818CF8))
    )
    HeroClass.SHADOW -> listOf(
        SkillTreeNode("s_root", 0, 0, "İkiz Hançer", "Kök • Sv.1", "Ultra hızlı 3 vuruşluk kritik kombo ile Enerji doldurur.", 1, "Temel", ShadowAmethyst),
        SkillTreeNode("s_b1", 1, -1, "Çift Hançer", "Aktif 1 • Sv.1", "Hedefe art arda iki yüksek kritik darbe indirir.", 1, "2.5 sn • 15 Enerji", ShadowAmethyst),
        SkillTreeNode("s_b2", 1, 1, "Gölge Adımı", "Aktif 2 • Sv.3", "En yakın düşmanın arkasına ışınlanıp kritik vurur.", 3, "5.5 sn • 20 Enerji", Color(0xFFC084FC)),
        SkillTreeNode("s_s1", 2, -1, "Zehir Yelpazesi", "Gölge Dalı • Sv.6", "Koni şeklinde 5 bıçak fırlatır ve zehir/yanma uygular.", 6, "6.5 sn • 25 Enerji", Color(0xFF4ADE80)),
        SkillTreeNode("s_s2", 2, 1, "Fırtına Refleksi", "Fırtına Dalı • Sv.6", "Kaçınma (Dash) bekleme süresini azaltır, kritik artırır.", 6, "Pasif", Color(0xFF38D9E8)),
        SkillTreeNode("s_ult", 3, 0, "Ölüm Dansı", "Nihai • Sv.10", "Çevredeki tüm düşmanlara 6 hızlı gölge kesişi yapar.", 10, "10.0 sn • 40 Enerji", Color(0xFFE879F9))
    )
    HeroClass.PRIEST -> listOf(
        SkillTreeNode("p_root", 0, 0, "Şafak Işını", "Kök • Sv.1", "Kutsal ışık mermisi fırlatır ve Ruh enerjisi toplar.", 1, "Temel", PriestEmerald),
        SkillTreeNode("p_b1", 1, -1, "Işık Mızrağı", "Aktif 1 • Sv.1", "Yüksek delici kutsal ışın fırlatır ve Ruh yeniler.", 1, "2.6 sn • 12 Ruh", PriestEmerald),
        SkillTreeNode("p_b2", 1, 1, "Kutsal Alan", "Aktif 2 • Sv.3", "Canın %25'ini yeniler ve çevredeki karanlığı yakar.", 3, "6.0 sn • 25 Ruh", Color(0xFF6EE7B7)),
        SkillTreeNode("p_s1", 2, -1, "Ruh Totemi", "Şaman Dalı • Sv.6", "6 sn boyunca düşmana vuran ve şifa veren totem diker.", 6, "9.0 sn • 30 Ruh", Color(0xFF38D9E8)),
        SkillTreeNode("p_s2", 2, 1, "Işık Kutsaması", "Rahip Dalı • Sv.6", "Şifa etkisini ve kalkan gücünü %20 artırır.", 6, "Pasif", Color(0xFFFDE68A)),
        SkillTreeNode("p_ult", 3, 0, "Şafak Mührü", "Nihai • Sv.10", "Güçlü kalkan verir ve tüm düşmanları 65 denge ile sarsar.", 10, "11.0 sn • 40 Ruh", Color(0xFFFDE68A))
    )
}

fun skillsForClass(heroClass: HeroClass): List<SkillSpec> = when (heroClass) {
    HeroClass.KNIGHT -> listOf(
        SkillSpec(0, "Kalkan Darbesi", "Öndeki düşmanları sersemletir, yüksek denge kırar.", 3.5f, 15, 45f, KnightGold),
        SkillSpec(1, "Kutsal Kesiş", "Geniş yay çizerek ağır fiziksel hasar verir.", 5.0f, 20, 25f, Color(0xFFFDE047)),
        SkillSpec(2, "Cesaret Kükremesi", "5 sn kalkan açar ve çevredeki agro’yu çeker.", 8.0f, 25, 15f, Color(0xFF38D9E8)),
        SkillSpec(3, "Gök Mührü", "Zıplayıp yere iner; devasa alan hasarı ve kırılma.", 11.0f, 35, 70f, Color(0xFFF59E0B))
    )
    HeroClass.SHADOW -> listOf(
        SkillSpec(0, "Çift Hançer", "İki hızlı kritik darbe indirir.", 2.5f, 15, 20f, ShadowAmethyst),
        SkillSpec(1, "Gölge Adımı", "En yakın düşmanın arkasına ışınlanıp vurur.", 5.5f, 20, 35f, Color(0xFFC084FC)),
        SkillSpec(2, "Zehir Yelpazesi", "Koni şeklinde 5 bıçak fırlatır ve zehirler.", 6.5f, 25, 25f, Color(0xFF4ADE80)),
        SkillSpec(3, "Ölüm Dansı", "Çevredeki tüm düşmanlara 6 hızlı gölge kesişi.", 10.0f, 40, 55f, Color(0xFFE879F9))
    )
    HeroClass.MAGE -> listOf(
        SkillSpec(0, "Alev Küresi", "Patlayan ateş topu fırlatır.", 2.8f, 18, 25f, Color(0xFFF97316)),
        SkillSpec(1, "Buzul Çemberi", "Alan içini dondurur ve yavaşlatır.", 6.0f, 24, 35f, MageCyan),
        SkillSpec(2, "Yıldırım Zinciri", "Donmuş hedefe x1.5 Kırılma hasarı vurur.", 5.5f, 26, 45f, Color(0xFFFACC15)),
        SkillSpec(3, "Eter Meteoru", "Gökyüzünden dev mühür meteoru indirir.", 11.5f, 45, 75f, Color(0xFF818CF8))
    )
    HeroClass.PRIEST -> listOf(
        SkillSpec(0, "Işık Mızrağı", "Kutsal ışın fırlatır, Ruh yeniler.", 2.6f, 12, 22f, PriestEmerald),
        SkillSpec(1, "Kutsal Alan", "Can yeniler ve çevredeki karanlığı yakar.", 6.0f, 25, 30f, Color(0xFF6EE7B7)),
        SkillSpec(2, "Ruh Totemi", "6 sn boyunca düşmana vuran/şifa veren totem diker.", 9.0f, 30, 40f, Color(0xFF38D9E8)),
        SkillSpec(3, "Şafak Mührü", "Kalkan verir ve çevredeki tüm düşmanları sarsar.", 11.0f, 40, 65f, Color(0xFFFDE68A))
    )
}

@Keep
@IgnoreExtraProperties
data class PlayerAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Maceracı",
    val activeHeroId: String? = null,
    val guildName: String = "Gümüş Mühür",
    val totalGold: Long = 0L,
    val bossesSlain: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HeroCharacter(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val heroClass: String = HeroClass.KNIGHT.name,
    val subclass: String = HeroClass.KNIGHT.subclasses.first(),
    val level: Long = 1L,
    val xp: Long = 0L,
    val gold: Long = 150L,
    val weaponTier: Long = 0L,
    val armorTier: Long = 0L,
    val runeSlot: String = RuneElement.NONE.name,
    val currentZone: String = WorldZone.VALENGRAD.name,
    val kills: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun classEnum(): HeroClass = HeroClass.fromRaw(heroClass)
    fun runeEnum(): RuneElement = RuneElement.fromRaw(runeSlot)
    fun zoneEnum(): WorldZone = WorldZone.fromRaw(currentZone)
    fun xpToNextLevel(): Long = level * 120L
}

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val heroId: String = "",
    val name: String = "",
    val slot: String = ItemSlot.WEAPON.name,
    val rarity: String = ItemRarity.COMMON.name,
    val classRestriction: String = "ALL",
    val plusLevel: Long = 0L,
    val powerBonus: Long = 10L,
    val quantity: Long = 1L,
    val equipped: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun slotEnum(): ItemSlot = ItemSlot.fromRaw(slot)
    fun rarityEnum(): ItemRarity = ItemRarity.fromRaw(rarity)
}
