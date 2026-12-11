package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HeroCharacter
import com.example.data.HeroClass
import com.example.data.PlayerAccount
import com.example.data.skillsForClass
import com.example.ui.theme.CitadelSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RunicStone
import com.example.ui.theme.SealCyan
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted

@Composable
fun HeroLobbyScreen(
    account: PlayerAccount?,
    heroes: List<HeroCharacter>,
    isBusy: Boolean,
    statusBanner: String?,
    onDismissBanner: () -> Unit,
    onCreateHero: (String, HeroClass, String) -> Unit,
    onEnterWorld: (HeroCharacter) -> Unit,
    onSignOut: () -> Unit
) {
    var showCreateForm by remember(heroes.isEmpty()) { mutableStateOf(heroes.isEmpty()) }
    var selectedClass by remember { mutableStateOf(HeroClass.KNIGHT) }
    var selectedSubclass by remember(selectedClass) { mutableStateOf(selectedClass.subclasses.first()) }
    var heroName by remember { mutableStateOf("") }

    if (showCreateForm && heroes.isNotEmpty()) {
        BackHandler { showCreateForm = false }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_eldoria_banner_1796998376993),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.22f
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBg.copy(alpha = 0.72f),
                            ObsidianBg.copy(alpha = 0.94f),
                            ObsidianBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 780.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ELDORIA: KADİM MÜHÜR",
                            style = MaterialTheme.typography.headlineMedium,
                            color = RoyalGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${account?.displayName ?: "Maceracı"} • Lonca: ${account?.guildName?.ifBlank { "Yok" } ?: "Gümüş Mühür"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Çıkış Yap",
                            tint = TextMuted
                        )
                    }
                }

                if (statusBanner != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SealCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SealCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = statusBanner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextIvory,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissBanner, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = TextMuted)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Existing heroes row
                if (heroes.isNotEmpty() && !showCreateForm) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Kahramanların (${heroes.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextIvory
                        )
                        OutlinedButton(
                            onClick = { showCreateForm = true },
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("open_create_hero_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sınıflar & Yeni", color = RoyalGold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        items(heroes, key = { it.id }) { hero ->
                            val cls = hero.classEnum()
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CitadelSurface,
                                border = BorderStroke(1.5.dp, cls.accentColor.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .width(248.dp)
                                    .testTag("hero_card_${hero.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = cls.accentColor.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, cls.accentColor)
                                        ) {
                                            Text(
                                                text = "Sv.${hero.level}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cls.accentColor,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = hero.zoneEnum().titleTr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SealCyan
                                        )
                                    }

                                    Text(
                                        text = hero.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextIvory,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${cls.titleTr} • ${hero.subclass}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cls.accentColor
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Silah +${hero.weaponTier}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoyalGold
                                        )
                                        Text(
                                            text = "${hero.gold} Altın",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }

                                    Button(
                                        onClick = { onEnterWorld(hero) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = cls.accentColor,
                                            contentColor = ObsidianBg
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("enter_world_button_${hero.id}")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Dünyaya Gir", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Class Forge / Character Selection View
                if (showCreateForm) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Karakter Seçim Ekranı",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextIvory
                            )
                            Text(
                                text = "3D ön izlemeyi sürükleyip çevir, istatistik ve yetenek ağacını incele",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        if (heroes.isNotEmpty()) {
                            OutlinedButton(onClick = { showCreateForm = false }) {
                                Text("Geri", color = TextMuted)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4 Class 3D Preview Cards (responsive 2x2 on phones, 4-across on wide screens)
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val classes = HeroClass.entries
                        if (maxWidth >= 600.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                classes.forEach { cls ->
                                    Hero3DPreviewCard(
                                        heroClass = cls,
                                        isSelected = cls == selectedClass,
                                        onSelect = { selectedClass = cls },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    classes.take(2).forEach { cls ->
                                        Hero3DPreviewCard(
                                            heroClass = cls,
                                            isSelected = cls == selectedClass,
                                            onSelect = { selectedClass = cls },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    classes.drop(2).forEach { cls ->
                                        Hero3DPreviewCard(
                                            heroClass = cls,
                                            isSelected = cls == selectedClass,
                                            onSelect = { selectedClass = cls },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Detailed Stats Panel
                    ClassStatsPanel(heroClass = selectedClass)

                    Spacer(modifier = Modifier.height(16.dp))

                    // Interactive Skill Tree
                    InteractiveSkillTree(heroClass = selectedClass)

                    Spacer(modifier = Modifier.height(16.dp))

                    // Subclass + Active Skills + Hero Creation
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CitadelSurface,
                        border = BorderStroke(1.dp, selectedClass.accentColor.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Uzmanlık Dalı Seç",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextIvory
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                selectedClass.subclasses.forEach { sub ->
                                    FilterChip(
                                        selected = selectedSubclass == sub,
                                        onClick = { selectedSubclass = sub },
                                        label = { Text(sub) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = selectedClass.accentColor.copy(alpha = 0.25f),
                                            selectedLabelColor = selectedClass.accentColor
                                        )
                                    )
                                }
                            }

                            Text(
                                text = "4 Aktif Savaş Yeteneği",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextIvory
                            )
                            skillsForClass(selectedClass).forEach { sk ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(RunicStone, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = sk.color.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, sk.color)
                                    ) {
                                        Text(
                                            text = "${sk.index + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = sk.color,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sk.nameTr, style = MaterialTheme.typography.titleMedium, color = TextIvory)
                                        Text(sk.descTr, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                                    }
                                    Text(
                                        text = "${sk.cooldownSec.toInt()}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SealCyan
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = heroName,
                                onValueChange = { if (it.length <= 24) heroName = it },
                                label = { Text("Kahraman Adı") },
                                placeholder = { Text("Örn: Kaelen") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = RoyalGold,
                                    unfocusedBorderColor = SlateBorder,
                                    focusedTextColor = TextIvory,
                                    unfocusedTextColor = TextIvory
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hero_name_input")
                            )

                            Button(
                                onClick = {
                                    val finalName = heroName.trim().ifEmpty { "${selectedClass.titleTr}Kael" }
                                    onCreateHero(finalName, selectedClass, selectedSubclass)
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalGold,
                                    contentColor = ObsidianBg
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("create_hero_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = ObsidianBg)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Kahramanı Yarat ve Valengrad'a İn", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
