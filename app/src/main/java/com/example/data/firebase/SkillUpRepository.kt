package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AdminAuditLog
import com.example.data.model.AppNotification
import com.example.data.model.BillingType
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.FavoriteItem
import com.example.data.model.ModerationReport
import com.example.data.model.NotificationType
import com.example.data.model.OrderHistoryEntry
import com.example.data.model.OrderStatus
import com.example.data.model.PlanTier
import com.example.data.model.PlatformConfig
import com.example.data.model.PortfolioItem
import com.example.data.model.ReportCategory
import com.example.data.model.ReportStatus
import com.example.data.model.ReportTargetType
import com.example.data.model.RoleMode
import com.example.data.model.ServiceListing
import com.example.data.model.ServiceOrder
import com.example.data.model.ServiceReview
import com.example.data.model.ServiceStatus
import com.example.data.model.SkillLevel
import com.example.data.model.SubscriptionRecord
import com.example.data.model.SubscriptionStatus
import com.example.data.model.UserPrivateAccount
import com.example.data.model.UserProfile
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
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SkillUpRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa estar autenticado com Google.")

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == BOOTSTRAPPED_ADMIN_EMAIL
    }

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, expectedUid: String? = null): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    // =====================================================
    // PROFILES & PRIVATE ACCOUNT
    // =====================================================

    fun observeMyProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logAndRethrow(OperationType.GET, path, uid)
        )
    }

    fun observePrivateAccount(uid: String): Flow<UserPrivateAccount?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid/private/account"
        emitAll(
            db.collection("users").document(uid).collection("private").document("account")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserPrivateAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logAndRethrow(OperationType.GET, path, uid)
        )
    }

    fun observeActiveProfiles(uid: String): Flow<List<UserProfile>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users"
        emitAll(
            db.collection("users")
                .whereEqualTo("suspended", false)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeAllUsersAdmin(uid: String): Flow<List<UserProfile>> = flow {
        if (uid.isBlank() || !isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(OperationType.LIST, "users", uid)
        )
    }

    suspend fun getProfile(userId: String): Result<UserProfile?> = try {
        requireUserId()
        require(userId.isNotBlank())
        val snap = db.collection("users").document(userId).get().await()
        val profile = if (snap.exists()) {
            snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else null
        Result.success(profile)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "users/$userId")
        Result.failure(e)
    }

    suspend fun createOrCompleteProfile(
        fullName: String,
        username: String,
        roleMode: RoleMode,
        bio: String,
        location: String,
        skills: List<String>,
        categories: List<String>,
        photoUrl: String?
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser ?: error("Usuário não autenticado")
            val cleanName = fullName.trim().take(80)
            require(cleanName.length >= 2) { "Informe seu nome completo (mínimo 2 caracteres)." }
            val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
            require(cleanUsername.length >= 3) { "Nome de usuário deve ter ao menos 3 caracteres válidos." }

            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val existing = userRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "username" to cleanUsername,
                    "bio" to bio.trim().take(500),
                    "location" to location.trim().take(100),
                    "photoUrl" to (photoUrl ?: user.photoUrl?.toString()).orEmpty().take(1000),
                    "roleMode" to roleMode.name,
                    "skills" to skills.map { it.trim() }.filter { it.isNotBlank() }.take(15),
                    "categories" to categories.take(15),
                    "verified" to false,
                    "suspended" to false,
                    "planTier" to PlanTier.FREE.name,
                    "skillScore" to 100L,
                    "skillLevel" to SkillLevel.INICIANTE.name,
                    "ratingAvg" to 0.0,
                    "ratingCount" to 0L,
                    "completedOrdersCount" to 0L,
                    "onTimeRate" to 100.0,
                    "completionRate" to 100.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()

                val privatePayload = mapOf(
                    "userId" to uid,
                    "email" to (user.email ?: "").take(150),
                    "notifyOrders" to true,
                    "notifyMessages" to true,
                    "notifyReviews" to true,
                    "acceptedLgpd" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.collection("private").document("account").set(privatePayload).await()

                val subPayload = mapOf(
                    "userId" to uid,
                    "planTier" to PlanTier.FREE.name,
                    "status" to SubscriptionStatus.ACTIVE.name,
                    "priceBrl" to 0.0,
                    "paymentProvider" to "Plano Gratuito",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.collection("subscriptions").document("sub_initial").set(subPayload).await()
            } else {
                updateProfile(cleanName, cleanUsername, roleMode, bio, location, skills, categories, photoUrl).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        fullName: String,
        username: String,
        roleMode: RoleMode,
        bio: String,
        location: String,
        skills: List<String>,
        categories: List<String>,
        photoUrl: String?
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val cleanName = fullName.trim().take(80)
            require(cleanName.length >= 2) { "Nome deve ter pelo menos 2 caracteres." }
            val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
            require(cleanUsername.length >= 3) { "Usuário deve ter pelo menos 3 caracteres." }

            val updates = mutableMapOf<String, Any>(
                "fullName" to cleanName,
                "username" to cleanUsername,
                "bio" to bio.trim().take(500),
                "location" to location.trim().take(100),
                "roleMode" to roleMode.name,
                "skills" to skills.map { it.trim() }.filter { it.isNotBlank() }.take(15),
                "categories" to categories.take(15),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoUrl != null) {
                updates["photoUrl"] = photoUrl.take(1000)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationPreferences(
        notifyOrders: Boolean,
        notifyMessages: Boolean,
        notifyReviews: Boolean
    ): Result<Unit> {
        var docPath = "users/private"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email ?: ""
            docPath = "users/$uid/private/account"
            val docRef = db.collection("users").document(uid).collection("private").document("account")
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "notifyOrders" to notifyOrders,
                        "notifyMessages" to notifyMessages,
                        "notifyReviews" to notifyReviews,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to email.take(150),
                        "notifyOrders" to notifyOrders,
                        "notifyMessages" to notifyMessages,
                        "notifyReviews" to notifyReviews,
                        "acceptedLgpd" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // =====================================================
    // PORTFOLIO
    // =====================================================

    fun observePortfolio(targetUserId: String): Flow<List<PortfolioItem>> = flow {
        if (targetUserId.isBlank() || auth.currentUser == null) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$targetUserId/portfolio"
        emitAll(
            db.collection("users").document(targetUserId).collection("portfolio")
                .whereEqualTo("userId", targetUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PortfolioItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path)
        )
    }

    suspend fun addPortfolioItem(
        title: String,
        description: String,
        categoryId: String,
        imageUri: String?,
        externalUrl: String?
    ): Result<Unit> {
        var docPath = "users/portfolio"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.length >= 2) { "Título do projeto muito curto." }
            val docRef = db.collection("users").document(uid).collection("portfolio").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "description" to description.trim().take(600),
                "categoryId" to categoryId.take(50),
                "imageUri" to imageUri?.take(1000),
                "externalUrl" to externalUrl?.trim()?.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePortfolioItem(itemId: String): Result<Unit> {
        var docPath = "users/portfolio/$itemId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/portfolio/$itemId"
            db.collection("users").document(uid).collection("portfolio").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // =====================================================
    // MARKETPLACE SERVICES
    // =====================================================

    fun observeActiveServices(uid: String): Flow<List<ServiceListing>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("services")
                .whereEqualTo("status", ServiceStatus.ACTIVE.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "services", uid)
        )
    }

    fun observeMyServices(uid: String): Flow<List<ServiceListing>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("services")
                .whereEqualTo("providerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "services", uid)
        )
    }

    fun observeAllServicesAdmin(uid: String): Flow<List<ServiceListing>> = flow {
        if (uid.isBlank() || !isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("services")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "services", uid)
        )
    }

    suspend fun publishService(
        profile: UserProfile,
        existingServiceCount: Int,
        title: String,
        description: String,
        categoryId: String,
        subcategory: String,
        coverImageUri: String?,
        priceBrl: Double,
        billingType: BillingType,
        deliveryDays: Long,
        additionalInfo: String,
        tags: List<String>
    ): Result<String> {
        var docPath = "services"
        return try {
            val uid = requireUserId()
            val plan = PlanTier.fromRaw(profile.planTier)
            require(existingServiceCount < plan.maxActiveServices) {
                "Seu ${plan.title} permite até ${plan.maxActiveServices} serviços. Faça upgrade para publicar mais."
            }
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.length >= 5) { "Título do serviço deve ter pelo menos 5 caracteres." }
            val cleanDesc = description.trim().take(2000)
            require(cleanDesc.length >= 10) { "Descrição deve ter pelo menos 10 caracteres." }
            require(priceBrl >= 1.0 && priceBrl <= 1000000.0) { "Informe um preço válido a partir de R$ 1,00." }
            require(deliveryDays in 1L..365L) { "Prazo deve ser entre 1 e 365 dias." }

            val docRef = db.collection("services").document()
            docPath = docRef.path
            val payload = mapOf(
                "providerId" to uid,
                "providerName" to profile.fullName.ifBlank { "Profissional SKILLUP" }.take(80),
                "providerUsername" to profile.username.ifBlank { "usuario_${uid.take(6)}" }.take(30),
                "providerPhotoUrl" to profile.photoUrl?.take(1000),
                "title" to cleanTitle,
                "description" to cleanDesc,
                "categoryId" to categoryId.take(50),
                "subcategory" to subcategory.trim().take(80).ifBlank { null },
                "coverImageUri" to coverImageUri?.take(1000),
                "galleryUris" to emptyList<String>(),
                "priceBrl" to priceBrl,
                "billingType" to billingType.name,
                "deliveryDays" to deliveryDays,
                "additionalInfo" to additionalInfo.trim().take(1000).ifBlank { null },
                "tags" to tags.map { it.trim() }.filter { it.isNotBlank() }.take(10),
                "status" to ServiceStatus.ACTIVE.name,
                "featured" to false,
                "viewCount" to 0L,
                "orderCount" to 0L,
                "ratingAvg" to 0.0,
                "ratingCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateService(
        serviceId: String,
        title: String,
        description: String,
        categoryId: String,
        subcategory: String,
        coverImageUri: String?,
        priceBrl: Double,
        billingType: BillingType,
        deliveryDays: Long,
        additionalInfo: String,
        tags: List<String>,
        status: ServiceStatus
    ): Result<Unit> {
        var docPath = "services/$serviceId"
        return try {
            requireUserId()
            require(serviceId.isNotBlank())
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.length >= 5) { "Título do serviço deve ter pelo menos 5 caracteres." }
            val cleanDesc = description.trim().take(2000)
            require(cleanDesc.length >= 10) { "Descrição deve ter pelo menos 10 caracteres." }
            require(priceBrl >= 1.0 && priceBrl <= 1000000.0) { "Preço inválido." }
            require(deliveryDays in 1L..365L) { "Prazo inválido." }

            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "description" to cleanDesc,
                "categoryId" to categoryId.take(50),
                "subcategory" to subcategory.trim().take(80),
                "priceBrl" to priceBrl,
                "billingType" to billingType.name,
                "deliveryDays" to deliveryDays,
                "additionalInfo" to additionalInfo.trim().take(1000),
                "tags" to tags.map { it.trim() }.filter { it.isNotBlank() }.take(10),
                "status" to if (status == ServiceStatus.PAUSED) ServiceStatus.PAUSED.name else ServiceStatus.ACTIVE.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (coverImageUri != null) {
                updates["coverImageUri"] = coverImageUri.take(1000)
            }
            db.collection("services").document(serviceId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleServicePause(serviceId: String, currentlyPaused: Boolean): Result<Unit> {
        val docPath = "services/$serviceId"
        return try {
            requireUserId()
            val nextStatus = if (currentlyPaused) ServiceStatus.ACTIVE.name else ServiceStatus.PAUSED.name
            db.collection("services").document(serviceId).update(
                mapOf(
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteService(serviceId: String): Result<Unit> {
        val docPath = "services/$serviceId"
        return try {
            requireUserId()
            db.collection("services").document(serviceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordServiceView(serviceId: String, providerId: String): Result<Unit> {
        val docPath = "services/$serviceId"
        return try {
            val uid = requireUserId()
            if (uid == providerId) return Result.success(Unit)
            db.collection("services").document(serviceId)
                .update("viewCount", FieldValue.increment(1L))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // =====================================================
    // FAVORITES
    // =====================================================

    fun observeFavorites(uid: String): Flow<List<FavoriteItem>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FavoriteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    suspend fun toggleFavorite(service: ServiceListing, isCurrentlyFavorite: Boolean): Result<Unit> {
        var docPath = "users/favorites"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("favorites").document(service.id)
            docPath = ref.path
            if (isCurrentlyFavorite) {
                ref.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "serviceId" to service.id,
                    "serviceTitle" to service.title.take(120),
                    "categoryId" to service.categoryId.take(50),
                    "priceBrl" to service.priceBrl,
                    "providerName" to service.providerName.take(80),
                    "coverImageUri" to service.coverImageUri?.take(1000),
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // =====================================================
    // ORDERS & HISTORY
    // =====================================================

    fun observeMyOrders(uid: String): Flow<List<ServiceOrder>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("orders")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "orders", uid)
        )
    }

    fun observeAllOrdersAdmin(uid: String): Flow<List<ServiceOrder>> = flow {
        if (uid.isBlank() || !isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "orders", uid)
        )
    }

    fun observeOrderHistory(orderId: String, uid: String): Flow<List<OrderHistoryEntry>> = flow {
        if (orderId.isBlank() || uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "orders/$orderId/history"
        emitAll(
            db.collection("orders").document(orderId).collection("history")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrderHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    suspend fun createOrder(
        service: ServiceListing,
        clientProfile: UserProfile,
        requirements: String,
        desiredDeadlineDays: Long
    ): Result<String> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            require(service.providerId != uid) { "Você não pode contratar seu próprio serviço." }
            val cleanReq = requirements.trim().take(2000)
            require(cleanReq.length >= 5) { "Descreva os detalhes do pedido (mínimo 5 caracteres)." }
            require(desiredDeadlineDays in 1L..365L) { "Prazo desejado inválido." }

            val orderRef = db.collection("orders").document()
            docPath = orderRef.path
            val participants = listOf(uid, service.providerId)
            val payload = mapOf(
                "serviceId" to service.id,
                "serviceTitle" to service.title.take(120),
                "categoryId" to service.categoryId.take(50),
                "clientId" to uid,
                "clientName" to clientProfile.fullName.ifBlank { "Contratante" }.take(80),
                "providerId" to service.providerId,
                "providerName" to service.providerName.take(80),
                "participantIds" to participants,
                "requirements" to cleanReq,
                "desiredDeadlineDays" to desiredDeadlineDays,
                "agreedPriceBrl" to service.priceBrl,
                "status" to OrderStatus.PENDING.name,
                "reviewed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            orderRef.set(payload).await()

            val historyPayload = mapOf(
                "orderId" to orderRef.id,
                "actorId" to uid,
                "actorName" to clientProfile.fullName.ifBlank { "Contratante" }.take(80),
                "participantIds" to participants,
                "fromStatus" to "",
                "toStatus" to OrderStatus.PENDING.name,
                "note" to "Solicitação enviada para ${service.providerName}.",
                "createdAt" to FieldValue.serverTimestamp()
            )
            orderRef.collection("history").document().set(historyPayload).await()

            sendNotificationInternal(
                targetUserId = service.providerId,
                type = NotificationType.NEW_ORDER,
                title = "Nova solicitação recebida",
                body = "${clientProfile.fullName} solicitou \"${service.title}\".",
                targetId = orderRef.id
            )

            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun transitionOrderStatus(
        order: ServiceOrder,
        actorName: String,
        targetStatus: OrderStatus,
        note: String = ""
    ): Result<Unit> {
        val docPath = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to targetStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (targetStatus == OrderStatus.AWAITING_APPROVAL) {
                updates["deliveryNote"] = note.trim().ifBlank { "Entrega concluída pelo prestador." }.take(1500)
            }
            db.collection("orders").document(order.id).update(updates).await()

            val historyNote = note.trim().ifBlank { "Status atualizado para ${targetStatus.label}." }.take(500)
            db.collection("orders").document(order.id).collection("history").document().set(
                mapOf(
                    "orderId" to order.id,
                    "actorId" to uid,
                    "actorName" to actorName.ifBlank { "Usuário" }.take(80),
                    "participantIds" to order.participantIds,
                    "fromStatus" to order.status,
                    "toStatus" to targetStatus.name,
                    "note" to historyNote,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val counterpartyId = if (uid == order.providerId) order.clientId else order.providerId
            val notifType = when (targetStatus) {
                OrderStatus.ACCEPTED -> NotificationType.ORDER_ACCEPTED
                OrderStatus.REJECTED -> NotificationType.ORDER_REJECTED
                OrderStatus.COMPLETED -> NotificationType.ORDER_COMPLETED
                else -> NotificationType.SYSTEM
            }
            sendNotificationInternal(
                targetUserId = counterpartyId,
                type = notifType,
                title = "Pedido: ${targetStatus.label}",
                body = "${order.serviceTitle} — atualizado por $actorName.",
                targetId = order.id
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // =====================================================
    // CONVERSATIONS & CHAT MESSAGES
    // =====================================================

    fun conversationIdFor(uidA: String, uidB: String): String =
        listOf(uidA, uidB).sorted().joinToString("_")

    fun observeConversations(uid: String): Flow<List<Conversation>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "conversations", uid)
        )
    }

    fun observeMessages(conversationId: String, uid: String): Flow<List<ChatMessage>> = flow {
        if (conversationId.isBlank() || uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    suspend fun openOrCreateConversation(
        myProfile: UserProfile,
        otherUserId: String,
        otherUserName: String,
        serviceId: String? = null,
        serviceTitle: String? = null
    ): Result<String> {
        var docPath = "conversations"
        return try {
            val uid = requireUserId()
            require(otherUserId.isNotBlank() && otherUserId != uid) { "Destinatário inválido." }
            val convId = conversationIdFor(uid, otherUserId)
            docPath = "conversations/$convId"
            val convRef = db.collection("conversations").document(convId)
            val snap = convRef.get().await()
            if (!snap.exists()) {
                val participants = listOf(uid, otherUserId).sorted()
                val payload = mapOf(
                    "participantIds" to participants,
                    "participantNames" to mapOf(
                        uid to myProfile.fullName.ifBlank { "Você" }.take(80),
                        otherUserId to otherUserName.ifBlank { "Profissional" }.take(80)
                    ),
                    "lastMessage" to "Conversa iniciada",
                    "lastSenderId" to uid,
                    "unreadBy" to emptyList<String>(),
                    "serviceId" to serviceId?.take(128),
                    "serviceTitle" to serviceTitle?.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                convRef.set(payload).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        attachmentUri: String? = null
    ): Result<Unit> {
        val convId = conversation.id
        var docPath = "conversations/$convId/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(2000)
            require(cleanText.isNotEmpty()) { "Digite uma mensagem." }

            val msgRef = db.collection("conversations").document(convId).collection("messages").document()
            docPath = msgRef.path
            val msgPayload = mapOf(
                "conversationId" to convId,
                "senderId" to uid,
                "senderName" to senderName.ifBlank { "Usuário" }.take(80),
                "participantIds" to conversation.participantIds,
                "text" to cleanText,
                "attachmentUri" to attachmentUri?.take(1000),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            msgRef.set(msgPayload).await()

            val otherIds = conversation.participantIds.filter { it != uid }
            db.collection("conversations").document(convId).update(
                mapOf(
                    "lastMessage" to cleanText.take(1000),
                    "lastSenderId" to uid,
                    "unreadBy" to otherIds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            otherIds.firstOrNull()?.let { recipientId ->
                sendNotificationInternal(
                    targetUserId = recipientId,
                    type = NotificationType.NEW_MESSAGE,
                    title = "Nova mensagem de $senderName",
                    body = cleanText.take(140),
                    targetId = convId
                )
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markConversationRead(conversation: Conversation): Result<Unit> {
        val docPath = "conversations/${conversation.id}"
        return try {
            val uid = requireUserId()
            if (uid !in conversation.unreadBy) return Result.success(Unit)
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "unreadBy" to conversation.unreadBy.filter { it != uid },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // =====================================================
    // REVIEWS
    // =====================================================

    fun observePublicReviews(uid: String): Flow<List<ServiceReview>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("reviews")
                .whereEqualTo("reported", false)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "reviews", uid)
        )
    }

    fun observeAllReviewsAdmin(uid: String): Flow<List<ServiceReview>> = flow {
        if (uid.isBlank() || !isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("reviews")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "reviews", uid)
        )
    }

    suspend fun submitReview(
        order: ServiceOrder,
        clientName: String,
        qualityRating: Int,
        communicationRating: Int,
        punctualityRating: Int,
        overallRating: Int,
        comment: String
    ): Result<Unit> {
        val docPath = "reviews/${order.id}"
        return try {
            val uid = requireUserId()
            require(order.clientId == uid) { "Somente o contratante do pedido pode avaliar." }
            require(order.status == OrderStatus.COMPLETED.name) { "Só é possível avaliar após a conclusão do pedido." }
            require(!order.reviewed) { "Este pedido já foi avaliado." }
            val cleanComment = comment.trim().take(1000)
            require(cleanComment.length >= 3) { "Escreva um comentário de avaliação (mínimo 3 caracteres)." }

            val payload = mapOf(
                "orderId" to order.id,
                "serviceId" to order.serviceId,
                "providerId" to order.providerId,
                "clientId" to uid,
                "clientName" to clientName.ifBlank { "Contratante" }.take(80),
                "qualityRating" to qualityRating.coerceIn(1, 5).toLong(),
                "communicationRating" to communicationRating.coerceIn(1, 5).toLong(),
                "punctualityRating" to punctualityRating.coerceIn(1, 5).toLong(),
                "overallRating" to overallRating.coerceIn(1, 5).toLong(),
                "comment" to cleanComment,
                "reported" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("reviews").document(order.id).set(payload).await()
            db.collection("orders").document(order.id).update(
                mapOf(
                    "reviewed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            sendNotificationInternal(
                targetUserId = order.providerId,
                type = NotificationType.NEW_REVIEW,
                title = "Nova avaliação recebida (${overallRating}★)",
                body = "$clientName avaliou \"${order.serviceTitle}\".",
                targetId = order.serviceId
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reportAbusiveReview(reviewId: String, reason: String): Result<Unit> {
        val docPath = "reviews/$reviewId"
        return try {
            requireUserId()
            db.collection("reviews").document(reviewId).update("reported", true).await()
            createReport(ReportTargetType.REVIEW, reviewId, ReportCategory.INAPPROPRIATE, reason).getOrThrow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // =====================================================
    // NOTIFICATIONS
    // =====================================================

    fun observeNotifications(uid: String): Flow<List<AppNotification>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var docPath = "users/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/notifications/$notificationId"
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun sendNotificationInternal(
        targetUserId: String,
        type: NotificationType,
        title: String,
        body: String,
        targetId: String? = null
    ) {
        if (targetUserId.isBlank()) return
        try {
            val ref = db.collection("users").document(targetUserId).collection("notifications").document()
            val payload = mapOf(
                "userId" to targetUserId,
                "type" to type.name,
                "title" to title.take(120),
                "body" to body.take(400),
                "targetId" to targetId?.take(128),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$targetUserId/notifications")
        }
    }

    // =====================================================
    // REPORTS & MODERATION
    // =====================================================

    fun observeMyReports(uid: String): Flow<List<ModerationReport>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("reports")
                .whereEqualTo("reporterId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "reports", uid)
        )
    }

    fun observeAllReportsAdmin(uid: String): Flow<List<ModerationReport>> = flow {
        if (uid.isBlank() || !isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "reports", uid)
        )
    }

    suspend fun createReport(
        targetType: ReportTargetType,
        targetId: String,
        category: ReportCategory,
        description: String
    ): Result<Unit> {
        var docPath = "reports"
        return try {
            val uid = requireUserId()
            val cleanDesc = description.trim().take(1000)
            require(cleanDesc.length >= 5) { "Descreva o motivo da denúncia (mínimo 5 caracteres)." }
            val ref = db.collection("reports").document()
            docPath = ref.path
            val payload = mapOf(
                "reporterId" to uid,
                "targetType" to targetType.name,
                "targetId" to targetId.take(128),
                "category" to category.name,
                "description" to cleanDesc,
                "status" to ReportStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // =====================================================
    // SUBSCRIPTIONS & PLATFORM CONFIG
    // =====================================================

    fun observeSubscriptions(uid: String): Flow<List<SubscriptionRecord>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/subscriptions"
        emitAll(
            db.collection("users").document(uid).collection("subscriptions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SubscriptionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    suspend fun requestPlanSelection(plan: PlanTier): Result<SubscriptionRecord> {
        var docPath = "users/subscriptions"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("subscriptions").document()
            docPath = ref.path
            val status = if (plan == PlanTier.FREE) SubscriptionStatus.ACTIVE else SubscriptionStatus.PENDING_PAYMENT_CONFIG
            val providerLabel = if (plan == PlanTier.FREE) "Plano Gratuito" else "Provedor de pagamento (Pendente)"
            val payload = mapOf(
                "userId" to uid,
                "planTier" to plan.name,
                "status" to status.name,
                "priceBrl" to plan.priceBrl,
                "paymentProvider" to providerLabel,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                SubscriptionRecord(
                    id = ref.id,
                    userId = uid,
                    planTier = plan.name,
                    status = status.name,
                    priceBrl = plan.priceBrl,
                    paymentProvider = providerLabel
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observePlatformConfig(uid: String): Flow<PlatformConfig> = flow {
        if (uid.isBlank()) {
            emit(PlatformConfig())
            return@flow
        }
        emitAll(
            db.collection("platform_config")
                .whereEqualTo("publicConfig", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .firstOrNull() ?: PlatformConfig()
                }
                .logAndRethrow(OperationType.LIST, "platform_config", uid)
        )
    }

    // =====================================================
    // ADMIN PANEL OPERATIONS
    // =====================================================

    fun observeAdminLogs(uid: String): Flow<List<AdminAuditLog>> = flow {
        if (uid.isBlank() || !isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("admin_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "admin_logs", uid)
        )
    }

    suspend fun adminToggleUserVerification(targetUserId: String, verify: Boolean): Result<Unit> =
        performAdminAction("VERIFY_USER", "USER", targetUserId, if (verify) "Selo verificado concedido." else "Selo verificado removido.") {
            db.collection("users").document(targetUserId).update(
                mapOf("verified" to verify, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun adminToggleUserSuspension(targetUserId: String, suspend: Boolean): Result<Unit> =
        performAdminAction("SUSPEND_USER", "USER", targetUserId, if (suspend) "Conta suspensa após análise." else "Suspensão removida.") {
            db.collection("users").document(targetUserId).update(
                mapOf("suspended" to suspend, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun adminSetServiceStatus(serviceId: String, status: ServiceStatus, featured: Boolean): Result<Unit> =
        performAdminAction("MODERATE_SERVICE", "SERVICE", serviceId, "Status=${status.name}, Destaque=$featured") {
            db.collection("services").document(serviceId).update(
                mapOf(
                    "status" to status.name,
                    "featured" to featured,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun adminResolveReport(reportId: String, status: ReportStatus, resolutionNote: String): Result<Unit> =
        performAdminAction("RESOLVE_REPORT", "REPORT", reportId, "Status=${status.name}: $resolutionNote") {
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to status.name,
                    "resolutionNote" to resolutionNote.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    private suspend fun performAdminAction(
        action: String,
        targetType: String,
        targetId: String,
        details: String,
        block: suspend () -> Unit
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email ?: ""
            require(isCurrentUserAdmin()) { "Acesso restrito a administradores autorizados." }
            block()
            db.collection("admin_logs").document(UUID.randomUUID().toString()).set(
                mapOf(
                    "adminId" to uid,
                    "adminEmail" to email.take(150),
                    "action" to action.take(80),
                    "targetType" to targetType.take(50),
                    "targetId" to targetId.take(128),
                    "details" to details.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admin_logs")
            Result.failure(e)
        }
    }

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "contatojoaovc06@gmail.com"
    }
}
