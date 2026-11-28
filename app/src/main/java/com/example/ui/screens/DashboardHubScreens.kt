package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppNotification
import com.example.data.model.BillingType
import com.example.data.model.FavoriteItem
import com.example.data.model.OrderStatus
import com.example.data.model.PlanTier
import com.example.data.model.PortfolioItem
import com.example.data.model.RoleMode
import com.example.data.model.ServiceListing
import com.example.data.model.ServiceOrder
import com.example.data.model.ServiceReview
import com.example.data.model.ServiceStatus
import com.example.data.model.SkillScoreBreakdown
import com.example.data.model.SkillUpCategories
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GradientButton
import com.example.ui.components.LoadingPanel
import com.example.ui.components.NeonCard
import com.example.ui.components.SkillScoreMeter
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatBrl
import com.example.ui.state.UiState
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.Graphite
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun DashboardScreen(
    currentUserId: String,
    isAdmin: Boolean,
    profileState: UiState<UserProfile?>,
    myServicesState: UiState<List<ServiceListing>>,
    ordersState: UiState<List<ServiceOrder>>,
    favorites: List<FavoriteItem>,
    reviewsState: UiState<List<ServiceReview>>,
    notifications: List<AppNotification>,
    skillScore: SkillScoreBreakdown?,
    onNavigate: (String) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val myServices = (myServicesState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val myReviews = (reviewsState as? UiState.Success)?.data.orEmpty().filter { it.providerId == currentUserId }

    val totalViews = myServices.sumOf { it.viewCount }
    val providerPending = orders.count { it.providerId == currentUserId && it.status == OrderStatus.PENDING.name }
    val providerInProgress = orders.count { it.providerId == currentUserId && it.status in listOf(OrderStatus.ACCEPTED.name, OrderStatus.IN_PROGRESS.name, OrderStatus.AWAITING_APPROVAL.name) }
    val providerCompleted = orders.count { it.providerId == currentUserId && it.status == OrderStatus.COMPLETED.name }

    val clientPlaced = orders.count { it.clientId == currentUserId }
    val clientInProgress = orders.count { it.clientId == currentUserId && it.status in listOf(OrderStatus.PENDING.name, OrderStatus.ACCEPTED.name, OrderStatus.IN_PROGRESS.name, OrderStatus.AWAITING_APPROVAL.name) }
    val clientCompleted = orders.count { it.clientId == currentUserId && it.status == OrderStatus.COMPLETED.name }
    val unreadNotifs = notifications.count { !it.read }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                NeonCard(accentBorder = true) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UserAvatar(profile?.photoUrl, profile?.fullName ?: "SKILLUP", size = 56.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(profile?.fullName ?: "Meu Painel", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                                if (profile?.verified == true) {
                                    Icon(Icons.Rounded.Verified, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                text = "@${profile?.username ?: ""} • ${PlanTier.fromRaw(profile?.planTier).title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricCyan
                            )
                        }
                        IconButton(onClick = { onNavigate("dashboard/perfil") }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar perfil", tint = PureWhite)
                        }
                    }
                }
            }

            if (skillScore != null) {
                item {
                    SkillScoreMeter(
                        score = skillScore.score,
                        level = skillScore.level,
                        progress = skillScore.progressToNextLevel
                    )
                }
            }

            // Provider Metrics
            item {
                Text("Visão do Prestador", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniCard("Serviços", "${myServices.size}", Modifier.weight(1f))
                    StatMiniCard("Visualizações", "$totalViews", Modifier.weight(1f))
                    StatMiniCard("Solicitações", "$providerPending", Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniCard("Em andamento", "$providerInProgress", Modifier.weight(1f))
                    StatMiniCard("Concluídos", "$providerCompleted", Modifier.weight(1f))
                    val avgStr = if (myReviews.isEmpty()) "—" else String.format(Locale("pt", "BR"), "%.1f★", myReviews.map { it.overallRating }.average())
                    StatMiniCard("Avaliação", avgStr, Modifier.weight(1f))
                }
            }

            // Client Metrics
            item {
                Text("Visão do Contratante", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniCard("Solicitados", "$clientPlaced", Modifier.weight(1f))
                    StatMiniCard("Ativos", "$clientInProgress", Modifier.weight(1f))
                    StatMiniCard("Concluídos", "$clientCompleted", Modifier.weight(1f))
                    StatMiniCard("Favoritos", "${favorites.size}", Modifier.weight(1f))
                }
            }

            item {
                Text("Atalhos do Painel", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardNavItem(Icons.Rounded.Person, "Meu perfil e portfólio", "Edite bio, habilidades e projetos") { onNavigate("dashboard/perfil") }
                    DashboardNavItem(Icons.Rounded.DesignServices, "Meus serviços (${myServices.size})", "Gerenciar, pausar ou editar ofertas") { onNavigate("dashboard/servicos") }
                    DashboardNavItem(Icons.Rounded.Add, "Publicar novo serviço", "Crie uma nova oferta no marketplace") { onNavigate("dashboard/servicos/novo") }
                    DashboardNavItem(Icons.Rounded.Favorite, "Favoritos (${favorites.size})", "Serviços salvos para contratar") { onNavigate("dashboard/favoritos") }
                    DashboardNavItem(Icons.Rounded.Star, "Avaliações (${myReviews.size})", "Reputação e feedbacks recebidos") { onNavigate("dashboard/avaliacoes") }
                    DashboardNavItem(Icons.Rounded.AutoAwesome, "SkillScore", "Critérios transparentes de evolução") { onNavigate("dashboard/skillscore") }
                    DashboardNavItem(Icons.Rounded.Notifications, "Notificações ($unreadNotifs novas)", "Alertas de pedidos e mensagens") { onNavigate("dashboard/notificacoes") }
                    DashboardNavItem(Icons.Rounded.WorkspacePremium, "Planos e assinatura", "Free, Pro R$19,90 e Premium R$39,90") { onNavigate("planos") }
                    DashboardNavItem(Icons.Rounded.Settings, "Configurações e LGPD", "Modo de uso, notificações e sair") { onNavigate("dashboard/configuracoes") }
                    DashboardNavItem(Icons.Rounded.HelpOutline, "Sobre, Ajuda, Termos e Privacidade", "Documentação institucional") { onNavigate("sobre") }
                    if (isAdmin) {
                        DashboardNavItem(Icons.Rounded.AdminPanelSettings, "Painel Administrativo", "Moderação, usuários, denúncias e auditoria") { onNavigate("admin") }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    NeonCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
            Text(label, style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
        }
    }
}

@Composable
private fun DashboardNavItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    NeonCard(onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = title, tint = ElectricCyan, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyProfileAndPortfolioScreen(
    profileState: UiState<UserProfile?>,
    portfolioState: UiState<List<PortfolioItem>>,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSaveProfile: (String, String, RoleMode, String, String, List<String>, List<String>, String?) -> Unit,
    onAddPortfolioItem: (String, String, String, String?, String?) -> Unit,
    onDeletePortfolioItem: (String) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val portfolio = (portfolioState as? UiState.Success)?.data.orEmpty()

    var fullName by remember(profile?.userId) { mutableStateOf(profile?.fullName.orEmpty()) }
    var username by remember(profile?.userId) { mutableStateOf(profile?.username.orEmpty()) }
    var bio by remember(profile?.userId) { mutableStateOf(profile?.bio.orEmpty()) }
    var location by remember(profile?.userId) { mutableStateOf(profile?.location.orEmpty()) }
    var skillsText by remember(profile?.userId) { mutableStateOf(profile?.skills?.joinToString(", ").orEmpty()) }
    var roleMode by remember(profile?.userId) { mutableStateOf(RoleMode.fromRaw(profile?.roleMode)) }
    var selectedCategories by remember(profile?.userId) { mutableStateOf(profile?.categories?.toSet().orEmpty()) }
    var photoUri by remember(profile?.userId) { mutableStateOf(profile?.photoUrl) }

    var showAddPortfolio by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker for profile photo
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { photoUri = it.toString() }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = PureWhite)
                    }
                    Text("Meu Perfil e Portfólio", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                }
            }

            item {
                NeonCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            UserAvatar(photoUri, fullName, size = 64.dp)
                            OutlinedButton(
                                onClick = {
                                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            ) {
                                Icon(Icons.Rounded.Image, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Alterar foto", color = ElectricCyan)
                            }
                        }

                        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Nome completo") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it.lowercase().replace(Regex("[^a-z0-9_.]"), "") },
                            label = { Text("Usuário (@)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Localização (opcional)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Biografia") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = skillsText, onValueChange = { skillsText = it }, label = { Text("Habilidades (vírgula)") }, modifier = Modifier.fillMaxWidth())

                        Text("Categorias de atuação", style = MaterialTheme.typography.labelMedium, color = SecondaryGray)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SkillUpCategories.all.forEach { cat ->
                                val sel = cat.id in selectedCategories
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        selectedCategories = if (sel) selectedCategories - cat.id else (selectedCategories + cat.id).take(10).toSet()
                                    },
                                    label = { Text(cat.name) }
                                )
                            }
                        }

                        GradientButton(
                            text = "Salvar perfil",
                            isLoading = isSaving,
                            onClick = {
                                val skills = skillsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                onSaveProfile(fullName, username, roleMode, bio, location, skills, selectedCategories.toList(), photoUri)
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Portfólio (${portfolio.size})", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    OutlinedButton(onClick = { showAddPortfolio = true }) {
                        Icon(Icons.Rounded.Add, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Adicionar", color = ElectricCyan)
                    }
                }
            }

            if (portfolio.isEmpty()) {
                item {
                    NeonCard {
                        Text(
                            "Adicione projetos reais ao seu portfólio para aumentar sua credibilidade e seu SkillScore.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryGray,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(portfolio, key = { it.id }) { item ->
                    NeonCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!item.imageUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = item.imageUri,
                                    contentDescription = item.title,
                                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                if (!item.description.isNullOrBlank()) {
                                    Text(item.description, style = MaterialTheme.typography.bodySmall, color = SecondaryGray, maxLines = 2)
                                }
                            }
                            IconButton(onClick = { onDeletePortfolioItem(item.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remover item", tint = ErrorRose)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPortfolio) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var link by remember { mutableStateOf("") }
        var imgUri by remember { mutableStateOf<String?>(null) }
        val portfolioPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let { imgUri = it.toString() }
        }

        AlertDialog(
            onDismissRequest = { showAddPortfolio = false },
            containerColor = Graphite,
            title = { Text("Novo item de portfólio", color = PureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título do projeto") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Descrição") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = link, onValueChange = { link = it }, label = { Text("Link externo (opcional)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = {
                        portfolioPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Text(if (imgUri == null) "Selecionar imagem" else "Imagem selecionada ✓", color = ElectricCyan)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddPortfolioItem(title, desc, selectedCategories.firstOrNull() ?: "outros_servicos", imgUri, link.ifBlank { null })
                        showAddPortfolio = false
                    },
                    enabled = title.trim().length >= 2
                ) {
                    Text("Adicionar", color = ElectricCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPortfolio = false }) { Text("Cancelar", color = SecondaryGray) }
            }
        )
    }
}

@Composable
fun MyServicesScreen(
    myServicesState: UiState<List<ServiceListing>>,
    onBack: () -> Unit,
    onCreateService: () -> Unit,
    onEditService: (String) -> Unit,
    onTogglePause: (ServiceListing) -> Unit,
    onDeleteService: (String) -> Unit,
    onViewService: (String) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = PureWhite)
                        }
                        Text("Meus Serviços", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                    }
                    OutlinedButton(onClick = onCreateService) {
                        Icon(Icons.Rounded.Add, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Novo", color = ElectricCyan)
                    }
                }
            }

            when (myServicesState) {
                is UiState.Loading -> item { LoadingPanel() }
                is UiState.Error -> item { Text(myServicesState.message, color = ErrorRose) }
                is UiState.Success -> {
                    val list = myServicesState.data
                    if (list.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                title = "Você ainda não publicou serviços",
                                subtitle = "Transforme suas habilidades em ofertas profissionais agora mesmo.",
                                actionText = "Publicar primeiro serviço",
                                onAction = onCreateService
                            )
                        }
                    } else {
                        items(list, key = { it.id }) { srv ->
                            val isPaused = srv.status == ServiceStatus.PAUSED.name
                            NeonCard(onClick = { onViewService(srv.id) }) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = if (isPaused) WarningAmber.copy(alpha = 0.2f) else SuccessGreen.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = ServiceStatus.fromRaw(srv.status).label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isPaused) WarningAmber else SuccessGreen,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        Text(formatBrl(srv.priceBrl), style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                                    }
                                    Text(srv.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    Text(
                                        "Visualizações: ${srv.viewCount} • Pedidos: ${srv.orderCount} • Prazo: ${srv.deliveryDays} dias",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryGray
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(onClick = { onEditService(srv.id) }, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Rounded.Edit, null, tint = PureWhite, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Editar", color = PureWhite)
                                        }
                                        OutlinedButton(onClick = { onTogglePause(srv) }, modifier = Modifier.weight(1f)) {
                                            Icon(if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text(if (isPaused) "Reativar" else "Pausar", color = ElectricCyan)
                                        }
                                        IconButton(onClick = { onDeleteService(srv.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Excluir serviço", tint = ErrorRose)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateEditServiceScreen(
    editingService: ServiceListing?,
    isSaving: Boolean,
    onBack: () -> Unit,
    onPublish: (String, String, String, String, String?, Double, BillingType, Long, String, List<String>) -> Unit,
    onUpdate: (String, String, String, String, String, String?, Double, BillingType, Long, String, List<String>, ServiceStatus) -> Unit
) {
    var title by remember(editingService?.id) { mutableStateOf(editingService?.title.orEmpty()) }
    var description by remember(editingService?.id) { mutableStateOf(editingService?.description.orEmpty()) }
    var categoryId by remember(editingService?.id) { mutableStateOf(editingService?.categoryId ?: SkillUpCategories.all.first().id) }
    var subcategory by remember(editingService?.id) { mutableStateOf(editingService?.subcategory.orEmpty()) }
    var priceText by remember(editingService?.id) { mutableStateOf(editingService?.priceBrl?.toString().orEmpty()) }
    var billingType by remember(editingService?.id) { mutableStateOf(BillingType.fromRaw(editingService?.billingType)) }
    var deliveryDaysText by remember(editingService?.id) { mutableStateOf(editingService?.deliveryDays?.toString() ?: "5") }
    var additionalInfo by remember(editingService?.id) { mutableStateOf(editingService?.additionalInfo.orEmpty()) }
    var tagsText by remember(editingService?.id) { mutableStateOf(editingService?.tags?.joinToString(", ").orEmpty()) }
    var coverImageUri by remember(editingService?.id) { mutableStateOf(editingService?.coverImageUri) }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { coverImageUri = it.toString() }
    }

    val selectedCat = remember(categoryId) { SkillUpCategories.byId(categoryId) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = PureWhite)
                    }
                    Text(
                        text = if (editingService == null) "Publicar Serviço" else "Editar Serviço",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite
                    )
                }
            }

            item {
                NeonCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Título do serviço") },
                            modifier = Modifier.fillMaxWidth().testTag("service_title_input")
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Descrição completa") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("service_description_input")
                        )

                        Text("Categoria", style = MaterialTheme.typography.labelMedium, color = SecondaryGray)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SkillUpCategories.all.forEach { cat ->
                                FilterChip(
                                    selected = categoryId == cat.id,
                                    onClick = {
                                        categoryId = cat.id
                                        subcategory = cat.subcategories.firstOrNull().orEmpty()
                                    },
                                    label = { Text(cat.name) }
                                )
                            }
                        }

                        Text("Subcategoria", style = MaterialTheme.typography.labelMedium, color = SecondaryGray)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            selectedCat.subcategories.forEach { sub ->
                                FilterChip(
                                    selected = subcategory == sub,
                                    onClick = { subcategory = sub },
                                    label = { Text(sub) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = priceText,
                                onValueChange = { priceText = it.replace(",", ".") },
                                label = { Text("Preço inicial (R$)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("service_price_input")
                            )
                            OutlinedTextField(
                                value = deliveryDaysText,
                                onValueChange = { deliveryDaysText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Prazo (dias)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("service_delivery_input")
                            )
                        }

                        Text("Tipo de cobrança", style = MaterialTheme.typography.labelMedium, color = SecondaryGray)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BillingType.entries.forEach { bt ->
                                FilterChip(
                                    selected = billingType == bt,
                                    onClick = { billingType = bt },
                                    label = { Text(bt.label) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = tagsText,
                            onValueChange = { tagsText = it },
                            label = { Text("Tags (separadas por vírgula)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = additionalInfo,
                            onValueChange = { additionalInfo = it },
                            label = { Text("Informações adicionais (opcional)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedButton(
                            onClick = {
                                coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Image, null, tint = ElectricCyan)
                            Spacer(Modifier.size(6.dp))
                            Text(if (coverImageUri == null) "Selecionar imagem de capa" else "Capa selecionada ✓", color = ElectricCyan)
                        }

                        GradientButton(
                            text = if (editingService == null) "Publicar serviço" else "Salvar alterações",
                            isLoading = isSaving,
                            onClick = {
                                val price = priceText.toDoubleOrNull() ?: 0.0
                                val days = deliveryDaysText.toLongOrNull() ?: 5L
                                val tags = tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                if (editingService == null) {
                                    onPublish(title, description, categoryId, subcategory, coverImageUri, price, billingType, days, additionalInfo, tags)
                                } else {
                                    onUpdate(
                                        editingService.id, title, description, categoryId, subcategory,
                                        coverImageUri, price, billingType, days, additionalInfo, tags,
                                        ServiceStatus.fromRaw(editingService.status)
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("submit_service_button")
                        )
                    }
                }
            }
        }
    }
}
