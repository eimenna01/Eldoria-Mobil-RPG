package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.CombatRewardEvent
import com.example.data.EldoriaRepository
import com.example.data.HeroCharacter
import com.example.data.HeroClass
import com.example.data.InventoryItem
import com.example.data.ItemRarity
import com.example.data.ItemSlot
import com.example.data.PlayerAccount
import com.example.data.RuneElement
import com.example.data.SoloDungeon
import com.example.data.UiState
import com.example.data.WorldZone
import com.example.game.EldoriaWorldEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EldoriaViewModel(
    private val repository: EldoriaRepository,
    private val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    val engine = EldoriaWorldEngine()

    val accountState: StateFlow<UiState<PlayerAccount?>> = repository.observeAccount(currentUserId)
        .map<PlayerAccount?, UiState<PlayerAccount?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Account stream error", root)
            emit(UiState.Error(root.message ?: "Hesap yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val heroesState: StateFlow<UiState<List<HeroCharacter>>> = repository.observeHeroes(currentUserId)
        .map<List<HeroCharacter>, UiState<List<HeroCharacter>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Heroes stream error", root)
            emit(UiState.Error(root.message ?: "Kahramanlar yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val inventoryState: StateFlow<UiState<List<InventoryItem>>> = repository.observeInventory(currentUserId)
        .map<List<InventoryItem>, UiState<List<InventoryItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Inventory stream error", root)
            emit(UiState.Error(root.message ?: "Çanta yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _inArena = MutableStateFlow(false)
    val inArena: StateFlow<Boolean> = _inArena.asStateFlow()

    // Local pending reward buffer to batch Firestore writes smoothly without lagging 60fps
    private var pendingXp = 0L
    private var pendingGold = 0L
    private var pendingKills = 0L
    private var pendingBossKills = 0L
    private var lastSyncedHeroId: String? = null

    init {
        viewModelScope.launch {
            repository.ensureAccountExists(initialDisplayName)
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun enterWorldWithHero(hero: HeroCharacter, items: List<InventoryItem>) {
        val heroItems = items.filter { it.heroId == hero.id && it.equipped }
        val wPower = heroItems.filter { it.slotEnum() == ItemSlot.WEAPON }.sumOf { it.powerBonus.toInt() }
        val aPower = heroItems.filter { it.slotEnum() == ItemSlot.ARMOR }.sumOf { it.powerBonus.toInt() }
        val pPower = heroItems.firstOrNull { it.slotEnum() == ItemSlot.POTION }?.powerBonus?.toInt() ?: 0
        engine.configureHero(hero, wPower, aPower, pPower)
        if (lastSyncedHeroId != hero.id) {
            lastSyncedHeroId = hero.id
            engine.loadZone(hero.zoneEnum())
        }
        viewModelScope.launch {
            repository.selectActiveHero(hero.id)
        }
        _inArena.value = true
    }

    fun exitToHeroHall(hero: HeroCharacter) {
        flushProgress(hero)
        _inArena.value = false
    }

    fun createHero(name: String, heroClass: HeroClass, subclass: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createHero(name, heroClass, subclass)
            _isBusy.value = false
            res.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Kahraman oluşturulamadı."
            }.onSuccess {
                _statusBanner.value = "$name (${heroClass.titleTr}) Valengrad'a katıldı!"
            }
        }
    }

    fun travelToZone(hero: HeroCharacter, targetZone: WorldZone) {
        engine.loadZone(targetZone)
        viewModelScope.launch {
            repository.syncHeroProgress(
                heroId = hero.id,
                level = hero.level,
                xp = hero.xp,
                gold = hero.gold,
                weaponTier = hero.weaponTier,
                armorTier = hero.armorTier,
                runeSlot = hero.runeEnum(),
                currentZone = targetZone,
                kills = hero.kills
            ).onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    fun enterSoloDungeon(dungeon: SoloDungeon) {
        engine.startSoloDungeon(dungeon)
        _statusBanner.value = "${dungeon.titleTr} Zindanına girildi! (3 Dalga + Boss)"
    }

    fun exitSoloDungeon() {
        engine.exitSoloDungeon()
        _statusBanner.value = "${engine.zone.titleTr} bölgesine dönüldü."
    }

    fun handleCombatRewards(hero: HeroCharacter, events: List<com.example.game.CombatRewardEvent>) {
        if (events.isEmpty()) return
        var droppedAny = false
        var consumedPotions = 0
        for (ev in events) {
            pendingXp += ev.xpGained
            pendingGold += ev.goldGained
            pendingKills += ev.killsGained
            if (ev.bossKilled) pendingBossKills++
            consumedPotions += ev.potionsConsumed

            ev.dungeonCleared?.let { d ->
                _statusBanner.value = "${d.titleTr} Tamamlandı! +${d.rewardXp} XP • +${d.rewardGold} Altın"
            }

            if (ev.droppedItemName != null && ev.droppedSlot != null && ev.droppedRarity != null) {
                droppedAny = true
                viewModelScope.launch {
                    repository.addLootItem(
                        heroId = hero.id,
                        name = ev.droppedItemName,
                        slot = ev.droppedSlot,
                        rarity = ev.droppedRarity,
                        classRestriction = hero.heroClass,
                        powerBonus = ev.droppedPower
                    )
                }
            }
        }

        if (consumedPotions > 0) {
            val allItems = (inventoryState.value as? UiState.Success)?.data.orEmpty()
            val equippedPotion = allItems.firstOrNull {
                it.heroId == hero.id && it.equipped && it.slotEnum() == ItemSlot.POTION
            }
            if (equippedPotion != null) {
                val nextQty = (equippedPotion.quantity - consumedPotions.toLong()).coerceAtLeast(0L)
                viewModelScope.launch {
                    repository.updateItemQuantity(equippedPotion.id, nextQty)
                }
            }
        }

        if (droppedAny || pendingKills >= 1L || pendingBossKills > 0L || events.any { it.dungeonCleared != null }) {
            flushProgress(hero)
        }
    }

    fun flushProgress(hero: HeroCharacter) {
        if (pendingXp == 0L && pendingGold == 0L && pendingKills == 0L && pendingBossKills == 0L) return
        var level = hero.level
        var xp = hero.xp + pendingXp
        while (xp >= level * 120L && level < 100L) {
            xp -= level * 120L
            level++
            _statusBanner.value = "SEVİYE ATLADIN! Artık Sv.$level!"
        }
        val newGold = hero.gold + pendingGold
        val newKills = hero.kills + pendingKills
        val bossInc = pendingBossKills

        pendingXp = 0L
        pendingGold = 0L
        pendingKills = 0L
        pendingBossKills = 0L

        viewModelScope.launch {
            repository.syncHeroProgress(
                heroId = hero.id,
                level = level,
                xp = xp,
                gold = newGold,
                weaponTier = hero.weaponTier,
                armorTier = hero.armorTier,
                runeSlot = hero.runeEnum(),
                currentZone = engine.zone,
                kills = newKills,
                bossKillIncrement = bossInc
            )
        }
    }

    fun upgradeWeaponOrArmor(hero: HeroCharacter, item: InventoryItem) {
        val nextPlus = item.plusLevel + 1L
        if (nextPlus > 12L) {
            _statusBanner.value = "Bu ekipman maksimum +12 seviyesinde!"
            return
        }
        val cost = (nextPlus * 45L)
        if (hero.gold < cost) {
            _statusBanner.value = "Yükseltme için $cost Altın gerekiyor."
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            val newPower = item.powerBonus + 8L + nextPlus * 2L
            val itemRes = repository.upgradeInventoryItem(item.id, nextPlus, newPower)
            if (itemRes.isSuccess) {
                val wTier = if (item.slotEnum() == ItemSlot.WEAPON && item.equipped) nextPlus else hero.weaponTier
                val aTier = if (item.slotEnum() == ItemSlot.ARMOR && item.equipped) nextPlus else hero.armorTier
                repository.syncHeroProgress(
                    heroId = hero.id,
                    level = hero.level,
                    xp = hero.xp,
                    gold = hero.gold - cost,
                    weaponTier = wTier,
                    armorTier = aTier,
                    runeSlot = hero.runeEnum(),
                    currentZone = engine.zone,
                    kills = hero.kills
                )
                _statusBanner.value = "${item.name} +$nextPlus seviyesine yükseltildi!"
            } else {
                _statusBanner.value = "Yükseltme başarısız oldu."
            }
            _isBusy.value = false
        }
    }

    fun toggleEquipItem(hero: HeroCharacter, item: InventoryItem, allHeroItems: List<InventoryItem>) {
        viewModelScope.launch {
            val targetEquipped = !item.equipped
            if (targetEquipped) {
                allHeroItems
                    .filter { it.slot == item.slot && it.equipped && it.id != item.id }
                    .forEach { old -> repository.setItemEquipped(old.id, false) }
            }
            repository.setItemEquipped(item.id, targetEquipped)
            if (targetEquipped) {
                _statusBanner.value = "${item.name} kuşandı!"
            }
        }
    }

    fun drinkPotionItem(item: InventoryItem) {
        if (item.slotEnum() != ItemSlot.POTION) return
        if (engine.drinkPotion(customHeal = item.powerBonus.toFloat().coerceAtLeast(60f), consumeEquippedCharge = false)) {
            val nextQty = (item.quantity - 1L).coerceAtLeast(0L)
            viewModelScope.launch {
                repository.updateItemQuantity(item.id, nextQty)
            }
            _statusBanner.value = "${item.name} içildi (+${item.powerBonus} Can)!"
        } else {
            _statusBanner.value = "Canın zaten dolu."
        }
    }

    fun brewPotion(hero: HeroCharacter, heroItems: List<InventoryItem>) {
        val cost = 40L
        if (hero.gold < cost) {
            _statusBanner.value = "İksir üretmek için $cost Altın gerekiyor."
            return
        }
        viewModelScope.launch {
            val existing = heroItems.firstOrNull { it.slotEnum() == ItemSlot.POTION }
            val res = if (existing != null) {
                repository.updateItemQuantity(existing.id, existing.quantity + 3L)
            } else {
                repository.addLootItem(
                    heroId = hero.id,
                    name = "Valengrad Yaşam İksiri",
                    slot = ItemSlot.POTION,
                    rarity = ItemRarity.COMMON,
                    classRestriction = "ALL",
                    powerBonus = 95L,
                    quantity = 3L,
                    equipped = true
                )
            }
            if (res.isSuccess) {
                repository.syncHeroProgress(
                    heroId = hero.id,
                    level = hero.level,
                    xp = hero.xp,
                    gold = hero.gold - cost,
                    weaponTier = hero.weaponTier,
                    armorTier = hero.armorTier,
                    runeSlot = hero.runeEnum(),
                    currentZone = engine.zone,
                    kills = hero.kills
                )
                _statusBanner.value = "+3 Valengrad Yaşam İksiri çantana eklendi!"
            }
        }
    }

    fun sellItem(hero: HeroCharacter, item: InventoryItem) {
        val sellGold = 20L + item.powerBonus + item.plusLevel * 15L
        viewModelScope.launch {
            val delRes = repository.deleteInventoryItem(item.id)
            if (delRes.isSuccess) {
                repository.syncHeroProgress(
                    heroId = hero.id,
                    level = hero.level,
                    xp = hero.xp,
                    gold = hero.gold + sellGold,
                    weaponTier = hero.weaponTier,
                    armorTier = hero.armorTier,
                    runeSlot = hero.runeEnum(),
                    currentZone = engine.zone,
                    kills = hero.kills
                )
                _statusBanner.value = "${item.name} satıldı (+$sellGold Altın)."
            }
        }
    }

    fun socketRune(hero: HeroCharacter, rune: RuneElement) {
        val cost = if (rune == RuneElement.NONE) 0L else 60L
        if (hero.gold < cost) {
            _statusBanner.value = "Rün işlemek için $cost Altın gerekiyor."
            return
        }
        viewModelScope.launch {
            repository.syncHeroProgress(
                heroId = hero.id,
                level = hero.level,
                xp = hero.xp,
                gold = hero.gold - cost,
                weaponTier = hero.weaponTier,
                armorTier = hero.armorTier,
                runeSlot = rune,
                currentZone = engine.zone,
                kills = hero.kills
            ).onSuccess {
                _statusBanner.value = "${rune.titleTr} silahına işlendi!"
            }
        }
    }

    fun updateGuild(guildName: String) {
        viewModelScope.launch {
            repository.updateGuildName(guildName).onSuccess {
                _statusBanner.value = "Lonca güncellendi: $guildName"
            }
        }
    }

    private companion object {
        const val TAG = "EldoriaVM"
    }
}
