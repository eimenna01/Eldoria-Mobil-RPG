package com.example.data

import android.content.Context
import com.example.R
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exc ->
        if (cont.isActive) cont.resumeWithException(exc)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}

class EldoriaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Önce Google hesabınızla giriş yapmalısınız.")
    }

    fun observeAccount(userId: String): Flow<PlayerAccount?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı oturumu uyuşmuyor." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PlayerAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeHeroes(userId: String): Flow<List<HeroCharacter>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı oturumu uyuşmuyor." }
        val path = "users/$uid/heroes"
        emitAll(
            db.collection("users").document(uid).collection("heroes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HeroCharacter::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.level }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeInventory(userId: String): Flow<List<InventoryItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı oturumu uyuşmuyor." }
        val path = "users/$uid/inventory"
        emitAll(
            db.collection("users").document(uid).collection("inventory")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        InventoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.powerBonus }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureAccountExists(displayName: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().awaitTask()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifEmpty { "Maceracı" }.take(32)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "guildName" to "Gümüş Mühür",
                    "totalGold" to 200L,
                    "bossesSlain" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createHero(
        name: String,
        heroClass: HeroClass,
        subclass: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/heroes"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(24)
            require(cleanName.length >= 2) { "Karakter adı en az 2 karakter olmalı." }
            val safeSubclass = subclass.trim().take(32).ifEmpty { heroClass.subclasses.first() }

            val heroRef = db.collection("users").document(uid).collection("heroes").document()
            docPath = heroRef.path

            val heroPayload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "heroClass" to heroClass.name,
                "subclass" to safeSubclass,
                "level" to 1L,
                "xp" to 0L,
                "gold" to 150L,
                "weaponTier" to 0L,
                "armorTier" to 0L,
                "runeSlot" to RuneElement.NONE.name,
                "currentZone" to WorldZone.VALENGRAD.name,
                "kills" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            heroRef.set(heroPayload).awaitTask()

            // Create starter gear in inventory
            val starterWeaponName = when (heroClass) {
                HeroClass.KNIGHT -> "Valengrad Uzun Kılıcı"
                HeroClass.SHADOW -> "Gümüş Çift Hançer"
                HeroClass.MAGE -> "Kadim Meşe Asası"
                HeroClass.PRIEST -> "Şafak Ruh Asası"
            }
            val invCollection = db.collection("users").document(uid).collection("inventory")
            invCollection.document().set(
                mapOf(
                    "userId" to uid,
                    "heroId" to heroRef.id,
                    "name" to starterWeaponName,
                    "slot" to ItemSlot.WEAPON.name,
                    "rarity" to ItemRarity.RARE.name,
                    "classRestriction" to heroClass.name,
                    "plusLevel" to 1L,
                    "powerBonus" to 18L,
                    "quantity" to 1L,
                    "equipped" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()

            invCollection.document().set(
                mapOf(
                    "userId" to uid,
                    "heroId" to heroRef.id,
                    "name" to "Valengrad Deri Zırhı",
                    "slot" to ItemSlot.ARMOR.name,
                    "rarity" to ItemRarity.COMMON.name,
                    "classRestriction" to heroClass.name,
                    "plusLevel" to 0L,
                    "powerBonus" to 24L,
                    "quantity" to 1L,
                    "equipped" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()

            invCollection.document().set(
                mapOf(
                    "userId" to uid,
                    "heroId" to heroRef.id,
                    "name" to "Valengrad Yaşam İksiri",
                    "slot" to ItemSlot.POTION.name,
                    "rarity" to ItemRarity.COMMON.name,
                    "classRestriction" to "ALL",
                    "plusLevel" to 0L,
                    "powerBonus" to 90L,
                    "quantity" to 5L,
                    "equipped" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()

            db.collection("users").document(uid).update(
                mapOf(
                    "activeHeroId" to heroRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()

            Result.success(heroRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun selectActiveHero(heroId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(heroId.isNotBlank()) { "Geçersiz kahraman ID." }
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "activeHeroId" to heroId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncHeroProgress(
        heroId: String,
        level: Long,
        xp: Long,
        gold: Long,
        weaponTier: Long,
        armorTier: Long,
        runeSlot: RuneElement,
        currentZone: WorldZone,
        kills: Long,
        bossKillIncrement: Long = 0L
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/heroes/$heroId"
        return try {
            val uid = requireUserId()
            require(heroId.isNotBlank()) { "Kahraman ID boş olamaz." }
            val heroRef = db.collection("users").document(uid).collection("heroes").document(heroId)
            docPath = heroRef.path
            heroRef.update(
                mapOf(
                    "level" to level.coerceIn(1L, 100L),
                    "xp" to xp.coerceAtLeast(0L),
                    "gold" to gold.coerceAtLeast(0L),
                    "weaponTier" to weaponTier.coerceIn(0L, 12L),
                    "armorTier" to armorTier.coerceIn(0L, 12L),
                    "runeSlot" to runeSlot.name,
                    "currentZone" to currentZone.name,
                    "kills" to kills.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()

            if (bossKillIncrement > 0L) {
                db.collection("users").document(uid).update(
                    mapOf(
                        "bossesSlain" to FieldValue.increment(bossKillIncrement),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addLootItem(
        heroId: String,
        name: String,
        slot: ItemSlot,
        rarity: ItemRarity,
        classRestriction: String,
        powerBonus: Long,
        quantity: Long = 1L,
        equipped: Boolean = false
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory"
        return try {
            val uid = requireUserId()
            require(heroId.isNotBlank())
            val itemRef = db.collection("users").document(uid).collection("inventory").document()
            docPath = itemRef.path
            itemRef.set(
                mapOf(
                    "userId" to uid,
                    "heroId" to heroId,
                    "name" to name.take(48),
                    "slot" to slot.name,
                    "rarity" to rarity.name,
                    "classRestriction" to classRestriction,
                    "plusLevel" to 0L,
                    "powerBonus" to powerBonus.coerceIn(0L, 5000L),
                    "quantity" to quantity.coerceIn(1L, 999L),
                    "equipped" to equipped,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upgradeInventoryItem(
        itemId: String,
        newPlusLevel: Long,
        newPowerBonus: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("inventory").document(itemId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "plusLevel" to newPlusLevel.coerceIn(0L, 12L),
                    "powerBonus" to newPowerBonus.coerceIn(0L, 5000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setItemEquipped(itemId: String, equipped: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("inventory").document(itemId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "equipped" to equipped,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateItemQuantity(itemId: String, newQuantity: Long): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("inventory").document(itemId)
            docPath = ref.path
            if (newQuantity <= 0L) {
                ref.delete().awaitTask()
            } else {
                ref.update(
                    mapOf(
                        "quantity" to newQuantity.coerceIn(1L, 999L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteInventoryItem(itemId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inventory/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("inventory").document(itemId)
            docPath = ref.path
            ref.delete().awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateGuildName(guildName: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val clean = guildName.trim().take(32)
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "guildName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
