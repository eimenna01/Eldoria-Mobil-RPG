package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOutEldoria
import com.example.data.EldoriaRepository
import com.example.data.UiState
import com.example.ui.EldoriaViewModel
import com.example.ui.GameArenaScreen
import com.example.ui.HeroLobbyScreen
import com.example.ui.theme.CitadelSurface
import com.example.ui.theme.EldoriaTheme
import com.example.ui.theme.EmberCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextIvory
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EldoriaTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
private fun AppNavigation() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "Maceracı"
        key(uid) {
            EldoriaAuthenticatedRoot(
                currentUserId = uid,
                initialDisplayName = displayName
            )
        }
    }
}

@Composable
private fun EldoriaAuthenticatedRoot(
    currentUserId: String,
    initialDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: EldoriaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                EldoriaViewModel(
                    repository = EldoriaRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val heroesState by viewModel.heroesState.collectAsStateWithLifecycle()
    val inventoryState by viewModel.inventoryState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val inArena by viewModel.inArena.collectAsStateWithLifecycle()

    val account = (accountState as? UiState.Success)?.data
    val inventory = (inventoryState as? UiState.Success)?.data.orEmpty()

    when (val hState = heroesState) {
        UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = RoyalGold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Valengrad'a bağlanılıyor...", color = TextIvory)
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CitadelSurface,
                    border = BorderStroke(1.dp, EmberCrimson)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Bağlantı Hatası", style = MaterialTheme.typography.titleLarge, color = EmberCrimson)
                        Text(hState.message, style = MaterialTheme.typography.bodyMedium, color = TextIvory)
                        Button(
                            onClick = { signOutEldoria(credentialManager, scope) },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBg)
                        ) {
                            Text("Oturumu Kapat")
                        }
                    }
                }
            }
        }
        is UiState.Success -> {
            val heroes = hState.data
            val activeHero = heroes.firstOrNull { it.id == account?.activeHeroId } ?: heroes.firstOrNull()

            if (inArena && activeHero != null) {
                GameArenaScreen(
                    account = account,
                    hero = activeHero,
                    inventory = inventory,
                    engine = viewModel.engine,
                    statusBanner = statusBanner,
                    onDismissBanner = viewModel::clearBanner,
                    onCombatRewards = { events -> viewModel.handleCombatRewards(activeHero, events) },
                    onTravelZone = { zone -> viewModel.travelToZone(activeHero, zone) },
                    onEnterDungeon = { dungeon -> viewModel.enterSoloDungeon(dungeon) },
                    onExitDungeon = viewModel::exitSoloDungeon,
                    onUpgradeItem = { item -> viewModel.upgradeWeaponOrArmor(activeHero, item) },
                    onToggleEquip = { item ->
                        viewModel.toggleEquipItem(activeHero, item, inventory.filter { it.heroId == activeHero.id })
                    },
                    onDrinkPotionItem = viewModel::drinkPotionItem,
                    onBrewPotion = { viewModel.brewPotion(activeHero, inventory.filter { it.heroId == activeHero.id }) },
                    onSellItem = { item -> viewModel.sellItem(activeHero, item) },
                    onSocketRune = { rune -> viewModel.socketRune(activeHero, rune) },
                    onUpdateGuild = viewModel::updateGuild,
                    onExitToHall = { viewModel.exitToHeroHall(activeHero) }
                )
            } else {
                HeroLobbyScreen(
                    account = account,
                    heroes = heroes,
                    isBusy = isBusy,
                    statusBanner = statusBanner,
                    onDismissBanner = viewModel::clearBanner,
                    onCreateHero = viewModel::createHero,
                    onEnterWorld = { hero -> viewModel.enterWorldWithHero(hero, inventory) },
                    onSignOut = { signOutEldoria(credentialManager, scope) }
                )
            }
        }
    }
}
