package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.SkillUpRepository
import com.example.data.firebase.friendlyFirestoreMessage
import com.example.data.model.AdminAuditLog
import com.example.data.model.AppNotification
import com.example.data.model.BillingType
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.FavoriteItem
import com.example.data.model.ModerationReport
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
import com.example.data.model.SkillScoreBreakdown
import com.example.data.model.SkillScoreCalculator
import com.example.data.model.SubscriptionRecord
import com.example.data.model.UserPrivateAccount
import com.example.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ServiceSortOption(val label: String) {
    RECENT("Mais recentes"),
    LOWEST_PRICE("Menor preço"),
    HIGHEST_PRICE("Maior preço"),
    BEST_RATING("Melhor avaliação"),
    MOST_POPULAR("Mais populares"),
    FASTEST_DELIVERY("Menor prazo")
}

data class MarketplaceFilters(
    val query: String = "",
    val categoryId: String? = null,
    val maxDeliveryDays: Int? = null,
    val sortOption: ServiceSortOption = ServiceSortOption.RECENT
)

sealed interface SnackbarMessage {
    data class Success(val text: String) : SnackbarMessage
    data class Error(val text: String) : SnackbarMessage
}

@OptIn(ExperimentalCoroutinesApi::class)
class SkillUpViewModel(
    private val repository: SkillUpRepository,
    val currentUserId: String
) : ViewModel() {

    val isAdmin: Boolean = repository.isCurrentUserAdmin()

    private val _events = MutableSharedFlow<SnackbarMessage>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _isActionLoading = MutableStateFlow(false)
    val isActionLoading: StateFlow<Boolean> = _isActionLoading.asStateFlow()

    private val _filters = MutableStateFlow(MarketplaceFilters())
    val filters: StateFlow<MarketplaceFilters> = _filters.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    private val _activeOrderId = MutableStateFlow<String?>(null)
    private val _inspectedUserId = MutableStateFlow(currentUserId)

    private fun <T> Flow<T>.toUiState(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "$tag stream error", root)
                emit(UiState.Error(friendlyFirestoreMessage(root, fallbackError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val myProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeMyProfile(currentUserId)
            .toUiState("MyProfile", "Erro ao carregar perfil.")

    val privateAccountState: StateFlow<UiState<UserPrivateAccount?>> =
        repository.observePrivateAccount(currentUserId)
            .toUiState("PrivateAccount", "Erro ao carregar preferências privadas.")

    val activeServicesState: StateFlow<UiState<List<ServiceListing>>> =
        repository.observeActiveServices(currentUserId)
            .toUiState("ActiveServices", "Erro ao carregar serviços.")

    val myServicesState: StateFlow<UiState<List<ServiceListing>>> =
        repository.observeMyServices(currentUserId)
            .toUiState("MyServices", "Erro ao carregar seus serviços.")

    val activeProfilesState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeActiveProfiles(currentUserId)
            .toUiState("ActiveProfiles", "Erro ao carregar profissionais.")

    val favoritesState: StateFlow<UiState<List<FavoriteItem>>> =
        repository.observeFavorites(currentUserId)
            .toUiState("Favorites", "Erro ao carregar favoritos.")

    val ordersState: StateFlow<UiState<List<ServiceOrder>>> =
        repository.observeMyOrders(currentUserId)
            .toUiState("Orders", "Erro ao carregar pedidos.")

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId)
            .toUiState("Conversations", "Erro ao carregar conversas.")

    val publicReviewsState: StateFlow<UiState<List<ServiceReview>>> =
        repository.observePublicReviews(currentUserId)
            .toUiState("Reviews", "Erro ao carregar avaliações.")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId)
            .toUiState("Notifications", "Erro ao carregar notificações.")

    val subscriptionsState: StateFlow<UiState<List<SubscriptionRecord>>> =
        repository.observeSubscriptions(currentUserId)
            .toUiState("Subscriptions", "Erro ao carregar assinaturas.")

    val platformConfigState: StateFlow<UiState<PlatformConfig>> =
        repository.observePlatformConfig(currentUserId)
            .toUiState("PlatformConfig", "Erro ao carregar configurações.")

    val myPortfolioState: StateFlow<UiState<List<PortfolioItem>>> =
        repository.observePortfolio(currentUserId)
            .toUiState("MyPortfolio", "Erro ao carregar portfólio.")

    val inspectedPortfolioState: StateFlow<UiState<List<PortfolioItem>>> =
        _inspectedUserId.flatMapLatest { targetId ->
            if (targetId.isBlank()) flowOf(emptyList()) else repository.observePortfolio(targetId)
        }.toUiState("InspectedPortfolio", "Erro ao carregar portfólio.")

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(convId, currentUserId)
        }.toUiState("ChatMessages", "Erro ao carregar mensagens.")

    val activeOrderHistoryState: StateFlow<UiState<List<OrderHistoryEntry>>> =
        _activeOrderId.flatMapLatest { orderId ->
            if (orderId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeOrderHistory(orderId, currentUserId)
        }.toUiState("OrderHistory", "Erro ao carregar histórico do pedido.")

    // Admin streams (active only when isAdmin == true)
    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeAllUsersAdmin(currentUserId)
            .toUiState("AdminUsers", "Erro ao carregar usuários.")

    val adminServicesState: StateFlow<UiState<List<ServiceListing>>> =
        repository.observeAllServicesAdmin(currentUserId)
            .toUiState("AdminServices", "Erro ao carregar serviços.")

    val adminOrdersState: StateFlow<UiState<List<ServiceOrder>>> =
        repository.observeAllOrdersAdmin(currentUserId)
            .toUiState("AdminOrders", "Erro ao carregar pedidos.")

    val adminReportsState: StateFlow<UiState<List<ModerationReport>>> =
        repository.observeAllReportsAdmin(currentUserId)
            .toUiState("AdminReports", "Erro ao carregar denúncias.")

    val adminLogsState: StateFlow<UiState<List<AdminAuditLog>>> =
        repository.observeAdminLogs(currentUserId)
            .toUiState("AdminLogs", "Erro ao carregar logs de auditoria.")

    val filteredServicesState: StateFlow<UiState<List<ServiceListing>>> = combine(
        activeServicesState,
        publicReviewsState,
        _filters
    ) { servicesUi, reviewsUi, filter ->
        when (servicesUi) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> servicesUi
            is UiState.Success -> {
                val reviewsByService = (reviewsUi as? UiState.Success)?.data.orEmpty().groupBy { it.serviceId }
                val enriched = servicesUi.data.map { srv ->
                    val srvReviews = reviewsByService[srv.id].orEmpty()
                    if (srvReviews.isNotEmpty()) {
                        srv.copy(
                            ratingAvg = srvReviews.map { it.overallRating }.average(),
                            ratingCount = srvReviews.size.toLong()
                        )
                    } else srv
                }
                val q = filter.query.trim().lowercase()
                val filtered = enriched.filter { srv ->
                    val matchesQuery = q.isEmpty() ||
                        srv.title.lowercase().contains(q) ||
                        srv.description.lowercase().contains(q) ||
                        srv.providerName.lowercase().contains(q) ||
                        srv.providerUsername.lowercase().contains(q) ||
                        srv.tags.any { it.lowercase().contains(q) } ||
                        (srv.subcategory?.lowercase()?.contains(q) == true)
                    val matchesCategory = filter.categoryId == null || srv.categoryId == filter.categoryId
                    val matchesDeadline = filter.maxDeliveryDays == null || srv.deliveryDays <= filter.maxDeliveryDays
                    matchesQuery && matchesCategory && matchesDeadline
                }
                val sorted = when (filter.sortOption) {
                    ServiceSortOption.RECENT -> filtered.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    ServiceSortOption.LOWEST_PRICE -> filtered.sortedBy { it.priceBrl }
                    ServiceSortOption.HIGHEST_PRICE -> filtered.sortedByDescending { it.priceBrl }
                    ServiceSortOption.BEST_RATING -> filtered.sortedByDescending { it.ratingAvg }
                    ServiceSortOption.MOST_POPULAR -> filtered.sortedByDescending { it.viewCount + it.orderCount * 5 }
                    ServiceSortOption.FASTEST_DELIVERY -> filtered.sortedBy { it.deliveryDays }
                }
                UiState.Success(sorted)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val mySkillScoreState: StateFlow<SkillScoreBreakdown?> = combine(
        myProfileState,
        ordersState,
        publicReviewsState,
        myPortfolioState
    ) { profUi, ordersUi, reviewsUi, portfolioUi ->
        val profile = (profUi as? UiState.Success)?.data ?: return@combine null
        val orders = (ordersUi as? UiState.Success)?.data.orEmpty().filter { it.providerId == currentUserId }
        val reviews = (reviewsUi as? UiState.Success)?.data.orEmpty().filter { it.providerId == currentUserId }
        val portfolio = (portfolioUi as? UiState.Success)?.data.orEmpty()
        SkillScoreCalculator.calculate(profile, orders, reviews, portfolio.size)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null
    )

    fun setSearchQuery(query: String) {
        _filters.value = _filters.value.copy(query = query)
    }

    fun setCategoryFilter(categoryId: String?) {
        _filters.value = _filters.value.copy(categoryId = categoryId)
    }

    fun setMaxDeliveryDays(days: Int?) {
        _filters.value = _filters.value.copy(maxDeliveryDays = days)
    }

    fun setSortOption(option: ServiceSortOption) {
        _filters.value = _filters.value.copy(sortOption = option)
    }

    fun clearFilters() {
        _filters.value = MarketplaceFilters()
    }

    fun selectConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
    }

    fun selectOrderForHistory(orderId: String?) {
        _activeOrderId.value = orderId
    }

    fun inspectUserPortfolio(userId: String) {
        _inspectedUserId.value = userId
    }

    private fun launchAction(successMessage: String? = null, onSuccess: () -> Unit = {}, block: suspend () -> Result<Any?>) {
        viewModelScope.launch {
            _isActionLoading.value = true
            val result = block()
            _isActionLoading.value = false
            result.onSuccess {
                if (!successMessage.isNullOrBlank()) {
                    _events.tryEmit(SnackbarMessage.Success(successMessage))
                }
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(SnackbarMessage.Error(friendlyFirestoreMessage(err)))
            }
        }
    }

    fun saveProfile(
        fullName: String,
        username: String,
        roleMode: RoleMode,
        bio: String,
        location: String,
        skills: List<String>,
        categories: List<String>,
        photoUrl: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        launchAction("Perfil salvo com sucesso!", onSuccess) {
            repository.createOrCompleteProfile(fullName, username, roleMode, bio, location, skills, categories, photoUrl)
        }
    }

    fun updateNotificationPrefs(notifyOrders: Boolean, notifyMessages: Boolean, notifyReviews: Boolean) {
        launchAction("Preferências atualizadas.") {
            repository.updateNotificationPreferences(notifyOrders, notifyMessages, notifyReviews)
        }
    }

    fun addPortfolioItem(title: String, description: String, categoryId: String, imageUri: String?, externalUrl: String?, onSuccess: () -> Unit = {}) {
        launchAction("Projeto adicionado ao portfólio!", onSuccess) {
            repository.addPortfolioItem(title, description, categoryId, imageUri, externalUrl)
        }
    }

    fun deletePortfolioItem(itemId: String) {
        launchAction("Item removido do portfólio.") {
            repository.deletePortfolioItem(itemId)
        }
    }

    fun publishService(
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
        onSuccess: () -> Unit = {}
    ) {
        val profile = (myProfileState.value as? UiState.Success)?.data
        if (profile == null) {
            _events.tryEmit(SnackbarMessage.Error("Complete seu perfil antes de publicar."))
            return
        }
        val currentCount = (myServicesState.value as? UiState.Success)?.data.orEmpty().size
        launchAction("Serviço publicado com sucesso!", onSuccess) {
            repository.publishService(
                profile, currentCount, title, description, categoryId,
                subcategory, coverImageUri, priceBrl, billingType, deliveryDays, additionalInfo, tags
            )
        }
    }

    fun updateService(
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
        status: ServiceStatus,
        onSuccess: () -> Unit = {}
    ) {
        launchAction("Serviço atualizado!", onSuccess) {
            repository.updateService(
                serviceId, title, description, categoryId, subcategory,
                coverImageUri, priceBrl, billingType, deliveryDays, additionalInfo, tags, status
            )
        }
    }

    fun toggleServicePause(service: ServiceListing) {
        val isPaused = service.status == ServiceStatus.PAUSED.name
        launchAction(if (isPaused) "Serviço reativado!" else "Serviço pausado.") {
            repository.toggleServicePause(service.id, isPaused)
        }
    }

    fun deleteService(serviceId: String, onSuccess: () -> Unit = {}) {
        launchAction("Serviço excluído.", onSuccess) {
            repository.deleteService(serviceId)
        }
    }

    fun recordServiceView(service: ServiceListing) {
        viewModelScope.launch {
            repository.recordServiceView(service.id, service.providerId)
        }
    }

    fun toggleFavorite(service: ServiceListing, isFav: Boolean) {
        launchAction(if (isFav) "Removido dos favoritos." else "Salvo nos favoritos!") {
            repository.toggleFavorite(service, isFav)
        }
    }

    fun createOrder(
        service: ServiceListing,
        requirements: String,
        desiredDeadlineDays: Long,
        onSuccess: (String) -> Unit = {}
    ) {
        val profile = (myProfileState.value as? UiState.Success)?.data
        if (profile == null) {
            _events.tryEmit(SnackbarMessage.Error("Complete seu perfil antes de solicitar serviços."))
            return
        }
        viewModelScope.launch {
            _isActionLoading.value = true
            val res = repository.createOrder(service, profile, requirements, desiredDeadlineDays)
            _isActionLoading.value = false
            res.onSuccess { orderId ->
                _events.tryEmit(SnackbarMessage.Success("Solicitação enviada para ${service.providerName}!"))
                onSuccess(orderId)
            }.onFailure { err ->
                _events.tryEmit(SnackbarMessage.Error(friendlyFirestoreMessage(err)))
            }
        }
    }

    fun transitionOrderStatus(order: ServiceOrder, nextStatus: OrderStatus, note: String = "") {
        val profile = (myProfileState.value as? UiState.Success)?.data
        val actorName = profile?.fullName?.ifBlank { "Usuário" } ?: "Usuário"
        launchAction("Pedido atualizado: ${nextStatus.label}") {
            repository.transitionOrderStatus(order, actorName, nextStatus, note)
        }
    }

    fun openConversationWith(
        otherUserId: String,
        otherUserName: String,
        service: ServiceListing? = null,
        onOpened: (String) -> Unit
    ) {
        val profile = (myProfileState.value as? UiState.Success)?.data
        if (profile == null) {
            _events.tryEmit(SnackbarMessage.Error("Complete seu perfil para enviar mensagens."))
            return
        }
        viewModelScope.launch {
            _isActionLoading.value = true
            val res = repository.openOrCreateConversation(
                profile, otherUserId, otherUserName, service?.id, service?.title
            )
            _isActionLoading.value = false
            res.onSuccess { convId ->
                _activeConversationId.value = convId
                onOpened(convId)
            }.onFailure { err ->
                _events.tryEmit(SnackbarMessage.Error(friendlyFirestoreMessage(err)))
            }
        }
    }

    fun sendMessage(conversation: Conversation, text: String) {
        val profile = (myProfileState.value as? UiState.Success)?.data
        val senderName = profile?.fullName?.ifBlank { "Você" } ?: "Você"
        launchAction {
            repository.sendMessage(conversation, senderName, text)
        }
    }

    fun markConversationRead(conversation: Conversation) {
        viewModelScope.launch {
            repository.markConversationRead(conversation)
        }
    }

    fun submitReview(
        order: ServiceOrder,
        quality: Int,
        communication: Int,
        punctuality: Int,
        overall: Int,
        comment: String,
        onSuccess: () -> Unit = {}
    ) {
        val profile = (myProfileState.value as? UiState.Success)?.data
        val clientName = profile?.fullName?.ifBlank { order.clientName } ?: order.clientName
        launchAction("Avaliação publicada! Obrigado pelo feedback.", onSuccess) {
            repository.submitReview(order, clientName, quality, communication, punctuality, overall, comment)
        }
    }

    fun reportReview(reviewId: String, reason: String) {
        launchAction("Avaliação denunciada para análise.") {
            repository.reportAbusiveReview(reviewId, reason)
        }
    }

    fun createReport(targetType: ReportTargetType, targetId: String, category: ReportCategory, description: String, onSuccess: () -> Unit = {}) {
        launchAction("Denúncia registrada para moderação.", onSuccess) {
            repository.createReport(targetType, targetId, category, description)
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun requestPlan(plan: PlanTier) {
        val msg = if (plan == PlanTier.FREE) {
            "Plano Free ativo!"
        } else {
            "Solicitação registrada como pendente: provedor de pagamento ainda não configurado."
        }
        launchAction(msg) {
            repository.requestPlanSelection(plan)
        }
    }

    fun adminToggleVerify(userId: String, verify: Boolean) {
        launchAction(if (verify) "Usuário verificado." else "Verificação removida.") {
            repository.adminToggleUserVerification(userId, verify)
        }
    }

    fun adminToggleSuspend(userId: String, suspend: Boolean) {
        launchAction(if (suspend) "Conta suspensa." else "Suspensão revertida.") {
            repository.adminToggleUserSuspension(userId, suspend)
        }
    }

    fun adminModerateService(serviceId: String, status: ServiceStatus, featured: Boolean) {
        launchAction("Serviço atualizado pelo administrador.") {
            repository.adminSetServiceStatus(serviceId, status, featured)
        }
    }

    fun adminResolveReport(reportId: String, status: ReportStatus, note: String) {
        launchAction("Denúncia atualizada para ${status.label}.") {
            repository.adminResolveReport(reportId, status, note)
        }
    }

    private companion object {
        const val TAG = "SkillUpVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
