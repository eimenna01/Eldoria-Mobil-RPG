package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HeroCharacter
import com.example.data.HeroClass
import com.example.data.InventoryItem
import com.example.data.ItemSlot
import com.example.data.RuneElement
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
import kotlin.math.cos
import kotlin.math.sin

private enum class InventoryFilter(val labelTr: String) {
    ALL("Tümü"),
    WEAPON("Silahlar"),
    ARMOR("Zırhlar"),
    POTION("İksirler")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InventoryEquipmentModalContent(
    hero: HeroCharacter,
    items: List<InventoryItem>,
    onUpgrade: (InventoryItem) -> Unit,
    onToggleEquip: (InventoryItem) -> Unit,
    onDrinkPotion: (InventoryItem) -> Unit,
    onBrewPotion: () -> Unit,
    onSell: (InventoryItem) -> Unit,
    onSocketRune: (RuneElement) -> Unit,
    onClose: () -> Unit
) {
    val heroClass = hero.classEnum()
    val equippedWeapon = remember(items) {
        items.firstOrNull { it.equipped && it.slotEnum() == ItemSlot.WEAPON }
    }
    val equippedArmor = remember(items) {
        items.firstOrNull { it.equipped && it.slotEnum() == ItemSlot.ARMOR }
    }
    val equippedPotion = remember(items) {
        items.firstOrNull { it.equipped && it.slotEnum() == ItemSlot.POTION }
    }

    var activeFilter by remember { mutableStateOf(InventoryFilter.ALL) }

    val filteredItems = remember(items, activeFilter) {
        when (activeFilter) {
            InventoryFilter.ALL -> items
            InventoryFilter.WEAPON -> items.filter { it.slotEnum() == ItemSlot.WEAPON }
            InventoryFilter.ARMOR -> items.filter { it.slotEnum() == ItemSlot.ARMOR }
            InventoryFilter.POTION -> items.filter { it.slotEnum() == ItemSlot.POTION }
        }
    }

    val totalHp = heroClass.baseHp + (hero.level.toInt() - 1) * 28 +
        (equippedArmor?.powerBonus?.toInt() ?: 0) + (hero.armorTier.toInt() * 18)
    val totalAtk = heroClass.baseAttack + (hero.level.toInt() - 1) * 5 +
        (equippedWeapon?.powerBonus?.toInt() ?: 0) + (hero.weaponTier.toInt() * 5)
    val totalDef = heroClass.baseDefense + (equippedArmor?.plusLevel?.toInt() ?: 0) * 4
    val totalPower = totalAtk * 3 + totalHp / 2 + totalDef * 2

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 680.dp)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Envanter ve Ekipman Yönetimi",
                    style = MaterialTheme.typography.titleLarge,
                    color = RoyalGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${hero.name} (${heroClass.titleTr}) • Altın: ${hero.gold}G • Savaş Gücü: $totalPower",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_inventory_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = TextMuted)
            }
        }

        // 3D Preview Stage + 3 Equipment Slots (Silah, Zırh, İksir)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 500.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    EquipmentHero3DStage(
                        heroClass = heroClass,
                        rune = hero.runeEnum(),
                        equippedWeapon = equippedWeapon,
                        equippedArmor = equippedArmor,
                        equippedPotion = equippedPotion,
                        modifier = Modifier
                            .weight(1f)
                            .height(236.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EquipmentSlotsColumn(
                            equippedWeapon = equippedWeapon,
                            equippedArmor = equippedArmor,
                            equippedPotion = equippedPotion,
                            onUnequip = onToggleEquip,
                            onDrinkPotion = onDrinkPotion
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EquipmentHero3DStage(
                        heroClass = heroClass,
                        rune = hero.runeEnum(),
                        equippedWeapon = equippedWeapon,
                        equippedArmor = equippedArmor,
                        equippedPotion = equippedPotion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(198.dp)
                    )
                    EquipmentSlotsColumn(
                        equippedWeapon = equippedWeapon,
                        equippedArmor = equippedArmor,
                        equippedPotion = equippedPotion,
                        onUnequip = onToggleEquip,
                        onDrinkPotion = onDrinkPotion
                    )
                }
            }
        }

        // Live Combat Stat Summary Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EquipStatChip("Can", "$totalHp", EmeraldLife, Modifier.weight(1f))
            EquipStatChip("Saldırı", "$totalAtk", Color(0xFFF97316), Modifier.weight(1f))
            EquipStatChip("Zırh", "$totalDef", SealCyan, Modifier.weight(1f))
            EquipStatChip(
                "İksir",
                if (equippedPotion != null) "x${equippedPotion.quantity}" else "Yok",
                if (equippedPotion != null) EmeraldLife else TextMuted,
                Modifier.weight(1f)
            )
        }

        // Rune Socket Section
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = RunicStone,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Silah Rün Soketi (60 Altın)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextIvory
                    )
                    Text(
                        text = hero.runeEnum().titleTr,
                        style = MaterialTheme.typography.labelSmall,
                        color = hero.runeEnum().color
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RuneElement.entries.filter { it != RuneElement.NONE }.forEach { rune ->
                        val active = hero.runeEnum() == rune
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) rune.color.copy(alpha = 0.22f) else CitadelSurface,
                            border = BorderStroke(1.dp, if (active) rune.color else SlateBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSocketRune(rune) }
                                .testTag("rune_chip_${rune.name}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(rune.titleTr, style = MaterialTheme.typography.labelLarge, color = rune.color)
                                Text(rune.bonusDescTr, fontSize = 10.sp, color = TextMuted)
                            }
                        }
                    }
                }
            }
        }

        // Bag Header + Quick Potion Brew + Filter Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Çanta (${filteredItems.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextIvory
            )
            OutlinedButton(
                onClick = onBrewPotion,
                border = BorderStroke(1.dp, EmeraldLife.copy(alpha = 0.65f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(40.dp)
                    .testTag("brew_potion_button")
            ) {
                Icon(Icons.Rounded.LocalDrink, contentDescription = null, tint = EmeraldLife, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("+3 İksir (40G)", style = MaterialTheme.typography.labelSmall, color = EmeraldLife)
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InventoryFilter.entries.forEach { filter ->
                val selected = activeFilter == filter
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (selected) RoyalGold.copy(alpha = 0.22f) else RunicStone,
                    border = BorderStroke(1.dp, if (selected) RoyalGold else SlateBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .clickable { activeFilter = filter }
                        .testTag("inv_filter_${filter.name}")
                ) {
                    Text(
                        text = filter.labelTr,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) RoyalGold else TextMuted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        if (filteredItems.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RunicStone,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Bu kategoride ekipman yok. Av bölgeleri veya Solo Zindanlardan ganimet kazanabilirsin!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filteredItems.forEach { item ->
                    key(item.id) {
                        val rarity = item.rarityEnum()
                        val slot = item.slotEnum()
                        val upgradeCost = (item.plusLevel + 1L) * 45L
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RunicStone,
                            border = BorderStroke(
                                width = if (item.equipped) 1.5.dp else 1.dp,
                                color = if (item.equipped) RoyalGold else rarity.color.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.testTag("inventory_item_${item.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = item.name + if (item.plusLevel > 0) " +${item.plusLevel}" else "",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = rarity.color,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.equipped) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = RoyalGold.copy(alpha = 0.22f)
                                                ) {
                                                    Text(
                                                        text = "KUŞANILDI",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = RoyalGold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = when (slot) {
                                                ItemSlot.POTION -> "${rarity.titleTr} İksir • +${item.powerBonus} Can • Adet: x${item.quantity}"
                                                else -> "${rarity.titleTr} ${slot.titleTr} • +${item.powerBonus} Güç"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextIvory
                                        )
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onToggleEquip(item) },
                                        modifier = Modifier.height(40.dp)
                                    ) {
                                        Text(
                                            text = when {
                                                slot == ItemSlot.POTION && item.equipped -> "Slottan Çıkar"
                                                slot == ItemSlot.POTION -> "İksir Slotuna Koy"
                                                item.equipped -> "Çıkar"
                                                else -> "Kuşan"
                                            },
                                            color = SealCyan
                                        )
                                    }

                                    if (slot == ItemSlot.POTION) {
                                        Button(
                                            onClick = { onDrinkPotion(item) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldLife,
                                                contentColor = ObsidianBg
                                            ),
                                            modifier = Modifier.height(40.dp)
                                        ) {
                                            Icon(Icons.Rounded.LocalDrink, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("İç (+${item.powerBonus})")
                                        }
                                    }

                                    if (slot == ItemSlot.WEAPON || slot == ItemSlot.ARMOR) {
                                        Button(
                                            onClick = { onUpgrade(item) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = RoyalGold,
                                                contentColor = ObsidianBg
                                            ),
                                            enabled = item.plusLevel < 12L,
                                            modifier = Modifier.height(40.dp)
                                        ) {
                                            Icon(Icons.Rounded.Upgrade, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (item.plusLevel >= 12L) "MAX +12" else "Bas (${upgradeCost}G)")
                                        }
                                    }

                                    if (!item.equipped) {
                                        OutlinedButton(
                                            onClick = { onSell(item) },
                                            modifier = Modifier.height(40.dp)
                                        ) {
                                            Text("Sat", color = EmberCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EquipmentSlotsColumn(
    equippedWeapon: InventoryItem?,
    equippedArmor: InventoryItem?,
    equippedPotion: InventoryItem?,
    onUnequip: (InventoryItem) -> Unit,
    onDrinkPotion: (InventoryItem) -> Unit
) {
    ActiveEquipmentSlotCard(
        slot = ItemSlot.WEAPON,
        slotTitleTr = "Silah Slotu",
        icon = Icons.Rounded.Bolt,
        defaultAccent = RoyalGold,
        item = equippedWeapon,
        actionLabel = if (equippedWeapon != null) "Çıkar" else null,
        onAction = { equippedWeapon?.let(onUnequip) }
    )
    ActiveEquipmentSlotCard(
        slot = ItemSlot.ARMOR,
        slotTitleTr = "Zırh Slotu",
        icon = Icons.Rounded.Shield,
        defaultAccent = SealCyan,
        item = equippedArmor,
        actionLabel = if (equippedArmor != null) "Çıkar" else null,
        onAction = { equippedArmor?.let(onUnequip) }
    )
    ActiveEquipmentSlotCard(
        slot = ItemSlot.POTION,
        slotTitleTr = "İksir Slotu",
        icon = Icons.Rounded.LocalDrink,
        defaultAccent = EmeraldLife,
        item = equippedPotion,
        actionLabel = if (equippedPotion != null) "İç (x${equippedPotion.quantity})" else null,
        onAction = { equippedPotion?.let(onDrinkPotion) }
    )
}

@Composable
private fun ActiveEquipmentSlotCard(
    slot: ItemSlot,
    slotTitleTr: String,
    icon: ImageVector,
    defaultAccent: Color,
    item: InventoryItem?,
    actionLabel: String?,
    onAction: () -> Unit
) {
    val accent = item?.rarityEnum()?.color ?: defaultAccent
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (item != null) CitadelSurface else RunicStone.copy(alpha = 0.7f),
        border = BorderStroke(
            width = if (item != null) 1.5.dp else 1.dp,
            color = if (item != null) accent.copy(alpha = 0.75f) else SlateBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("equipment_slot_${slot.name}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = slotTitleTr, tint = accent, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = slotTitleTr,
                    fontSize = 10.sp,
                    color = TextMuted
                )
                if (item != null) {
                    Text(
                        text = item.name + if (item.plusLevel > 0) " +${item.plusLevel}" else "",
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (slot == ItemSlot.POTION) {
                            "+${item.powerBonus} Can Yenileme • Kalan: ${item.quantity}"
                        } else {
                            "+${item.powerBonus} Güç"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextIvory
                    )
                } else {
                    Text(
                        text = "Boş Slot (Çantadan Kuşan)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }
            if (actionLabel != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onAction() }
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EquipStatChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = RunicStone,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = color)
            Text(label, fontSize = 10.sp, color = TextMuted)
        }
    }
}

@Composable
fun EquipmentHero3DStage(
    heroClass: HeroClass,
    rune: RuneElement,
    equippedWeapon: InventoryItem?,
    equippedArmor: InventoryItem?,
    equippedPotion: InventoryItem?,
    modifier: Modifier = Modifier
) {
    var yawAngle by remember(heroClass) { mutableFloatStateOf(0.5f) }
    var animTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(heroClass) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                last = now
                animTime += dt
                yawAngle += dt * 0.65f
            }
        }
    }

    val classColor = heroClass.accentColor
    val armorColor = equippedArmor?.rarityEnum()?.color ?: classColor
    val weaponColor = when {
        rune != RuneElement.NONE -> rune.color
        equippedWeapon != null -> equippedWeapon.rarityEnum().color
        else -> Color(0xFF64748B)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianBg,
        border = BorderStroke(1.5.dp, armorColor.copy(alpha = 0.65f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(heroClass) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    yawAngle += dragAmount * 0.015f
                }
            }
            .testTag("equipment_3d_preview")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            armorColor.copy(alpha = 0.24f),
                            ObsidianBg
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val baseY = size.height * 0.77f
                val bob = sin(animTime * 3.0f) * 3.5f

                // 3D Isometric Pedestal
                val pedTop = Path().apply {
                    moveTo(cx, baseY - 26f)
                    lineTo(cx + 66f, baseY)
                    lineTo(cx, baseY + 26f)
                    lineTo(cx - 66f, baseY)
                    close()
                }
                drawPath(pedTop, Color(0xFF28344B))
                drawPath(pedTop, armorColor.copy(alpha = 0.65f), style = Stroke(width = 2f))

                val pedLeft = Path().apply {
                    moveTo(cx - 66f, baseY)
                    lineTo(cx, baseY + 26f)
                    lineTo(cx, baseY + 40f)
                    lineTo(cx - 66f, baseY + 14f)
                    close()
                }
                drawPath(pedLeft, Color(0xFF1A2334))

                val pedRight = Path().apply {
                    moveTo(cx, baseY + 26f)
                    lineTo(cx + 66f, baseY)
                    lineTo(cx + 66f, baseY + 14f)
                    lineTo(cx, baseY + 40f)
                    close()
                }
                drawPath(pedRight, Color(0xFF131A28))

                // Rotating Rune Seal Ring
                drawOval(
                    color = weaponColor.copy(alpha = 0.6f),
                    topLeft = Offset(cx - 52f, baseY - 20f),
                    size = Size(104f, 40f),
                    style = Stroke(width = 2.2f)
                )
                for (i in 0 until 6) {
                    val a = yawAngle + i * 1.047f
                    val rx = cx + cos(a) * 50f
                    val ry = baseY + sin(a) * 19f
                    drawCircle(weaponColor, 3.2f, Offset(rx, ry))
                }

                // Potion Belt Aura if potion equipped
                if (equippedPotion != null) {
                    val orbAngle = yawAngle * 1.6f
                    val px = cx + cos(orbAngle) * 34f
                    val py = baseY - 34f - bob + sin(orbAngle) * 8f
                    drawCircle(EmeraldLife.copy(alpha = 0.3f), 11f, Offset(px, py))
                    drawCircle(EmeraldLife, 5.5f, Offset(px, py))
                    drawCircle(Color.White.copy(alpha = 0.85f), 2f, Offset(px - 1.5f, py - 1.5f))
                }

                val facingCos = cos(yawAngle)
                val facingSin = sin(yawAngle)

                // Shadow & Greaves
                drawOval(Color.Black.copy(alpha = 0.45f), Offset(cx - 22f, baseY - 9f), Size(44f, 18f))
                drawRect(Color(0xFF1E293B), Offset(cx - 12f, baseY - 24f), Size(9f, 22f))
                drawRect(Color(0xFF1E293B), Offset(cx + 3f, baseY - 24f), Size(9f, 22f))

                // Cloak
                val cloakOffset = -facingCos * 6f
                drawRect(
                    color = classColor.copy(alpha = 0.45f),
                    topLeft = Offset(cx - 18f + cloakOffset, baseY - 64f - bob),
                    size = Size(36f, 42f)
                )

                // Equipped Armor Plating (upgraded look if armor equipped!)
                val armorAlpha = if (equippedArmor != null) 0.96f else 0.55f
                drawRect(
                    color = armorColor.copy(alpha = armorAlpha),
                    topLeft = Offset(cx - 16f, baseY - 66f - bob),
                    size = Size(16f, 42f)
                )
                drawRect(
                    color = armorColor.copy(alpha = armorAlpha * 0.72f),
                    topLeft = Offset(cx, baseY - 66f - bob),
                    size = Size(16f, 42f)
                )
                if (equippedArmor != null) {
                    // Chest crest & heavy shoulder pauldrons
                    drawRect(RoyalGold, Offset(cx - 10f, baseY - 56f - bob), Size(20f, 5f))
                    drawCircle(armorColor, 9f, Offset(cx - 18f, baseY - 61f - bob))
                    drawCircle(RoyalGold, 4f, Offset(cx - 18f, baseY - 61f - bob))
                    drawCircle(armorColor.copy(alpha = 0.8f), 9f, Offset(cx + 18f, baseY - 61f - bob))
                    drawCircle(RoyalGold, 4f, Offset(cx + 18f, baseY - 61f - bob))
                } else {
                    drawCircle(classColor, 6f, Offset(cx - 15f, baseY - 61f - bob))
                    drawCircle(classColor.copy(alpha = 0.7f), 6f, Offset(cx + 15f, baseY - 61f - bob))
                }

                // Head & Class Helm
                drawCircle(Color(0xFFF3D2B3), 11f, Offset(cx, baseY - 80f - bob))
                when (heroClass) {
                    HeroClass.KNIGHT -> {
                        drawArc(
                            color = Color(0xFFE2E8F0),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = Offset(cx - 13f, baseY - 94f - bob),
                            size = Size(26f, 20f)
                        )
                        drawRect(RoyalGold, Offset(cx - 2.5f, baseY - 98f - bob), Size(5f, 12f))
                    }
                    HeroClass.MAGE -> {
                        val hat = Path().apply {
                            moveTo(cx, baseY - 110f - bob)
                            lineTo(cx + 18f, baseY - 84f - bob)
                            lineTo(cx - 18f, baseY - 84f - bob)
                            close()
                        }
                        drawPath(hat, classColor)
                    }
                    HeroClass.SHADOW -> {
                        drawArc(
                            color = Color(0xFF3B0764),
                            startAngle = 170f,
                            sweepAngle = 200f,
                            useCenter = true,
                            topLeft = Offset(cx - 14f, baseY - 94f - bob),
                            size = Size(28f, 22f)
                        )
                    }
                    HeroClass.PRIEST -> {
                        drawCircle(
                            color = Color(0xFFFDE68A),
                            radius = 16f,
                            center = Offset(cx, baseY - 95f - bob),
                            style = Stroke(width = 2.8f)
                        )
                    }
                }

                // Equipped Weapon + Enchantment Glow
                if (equippedWeapon != null) {
                    val handX = cx + facingCos * 22f
                    val handY = baseY - 46f - bob + facingSin * 7f
                    val plusGlow = (equippedWeapon.plusLevel.toFloat() / 12f).coerceIn(0.2f, 1f)
                    when (heroClass) {
                        HeroClass.KNIGHT -> {
                            drawLine(
                                color = weaponColor.copy(alpha = 0.35f * plusGlow),
                                start = Offset(handX, handY),
                                end = Offset(handX + facingCos * 16f, handY - 42f),
                                strokeWidth = 12f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = Color(0xFFF8FAFC),
                                start = Offset(handX, handY),
                                end = Offset(handX + facingCos * 16f, handY - 42f),
                                strokeWidth = 5.5f,
                                cap = StrokeCap.Round
                            )
                            val shX = cx - facingCos * 18f
                            val shY = baseY - 46f - bob
                            drawCircle(armorColor, 13f, Offset(shX, shY))
                            drawCircle(RoyalGold, 8f, Offset(shX, shY), style = Stroke(width = 2f))
                        }
                        HeroClass.MAGE -> {
                            drawLine(
                                color = Color(0xFF854D0E),
                                start = Offset(handX, handY + 20f),
                                end = Offset(handX + facingCos * 8f, handY - 42f),
                                strokeWidth = 4.5f,
                                cap = StrokeCap.Round
                            )
                            drawCircle(weaponColor.copy(alpha = 0.45f), 14f, Offset(handX + facingCos * 8f, handY - 48f))
                            drawCircle(Color.White, 6f, Offset(handX + facingCos * 8f, handY - 48f))
                        }
                        HeroClass.SHADOW -> {
                            drawLine(
                                color = weaponColor,
                                start = Offset(cx + 18f, baseY - 44f - bob),
                                end = Offset(cx + 35f, baseY - 62f - bob),
                                strokeWidth = 4.8f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = weaponColor,
                                start = Offset(cx - 18f, baseY - 44f - bob),
                                end = Offset(cx - 35f, baseY - 62f - bob),
                                strokeWidth = 4.8f,
                                cap = StrokeCap.Round
                            )
                        }
                        HeroClass.PRIEST -> {
                            drawLine(
                                color = Color(0xFFD97706),
                                start = Offset(handX, handY + 18f),
                                end = Offset(handX, handY - 42f),
                                strokeWidth = 4.5f,
                                cap = StrokeCap.Round
                            )
                            drawCircle(weaponColor, 10f, Offset(handX, handY - 48f))
                            drawCircle(Color(0xFFFDE68A), 5f, Offset(handX, handY - 48f))
                        }
                    }
                }
            }

            // 3D Stage Overlay Tags
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CitadelSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SealCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SealCyan, modifier = Modifier.size(12.dp))
                    Text("3D • Çevir", fontSize = 10.sp, color = SealCyan)
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CitadelSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                val weaponBadge = equippedWeapon?.let { "+${it.plusLevel}" } ?: "Silahsız"
                val armorBadge = equippedArmor?.let { "Zırh +${it.plusLevel}" } ?: "Zırhsız"
                Text(
                    text = "$weaponBadge • $armorBadge",
                    fontSize = 10.sp,
                    color = TextIvory,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
