package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BillingType
import com.example.data.model.FavoriteItem
import com.example.data.model.PortfolioItem
import com.example.data.model.ReportCategory
import com.example.data.model.ReportTargetType
import com.example.data.model.ServiceListing
import com.example.data.model.ServiceReview
import com.example.data.model.SkillLevel
import com.example.data.model.SkillUpCategories
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GradientButton
import com.example.ui.components.LoadingPanel
import com.example.ui.components.NeonCard
import com.example.ui.components.ServiceCard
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
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarningAmber
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ServiceDetailScreen(
    serviceId: String,
    currentUserId: String,
    servicesState: UiState<List<ServiceListing>>,
    myServicesState: UiState<List<ServiceListing>>,
    reviewsState: UiState<List<ServiceReview>>,
    favorites: List<FavoriteItem>,
    isActionLoading: Boolean,
    onBack: () -> Unit,
    onViewRecorded: (ServiceListing) -> Unit,
    onToggleFavorite: (ServiceListing, Boolean) -> Unit,
    onProviderClick: (String) -> Unit,
    onChatClick: (ServiceListing) -> Unit,
    onSubmitOrder: (ServiceListing, String, Long) -> Unit,
    onSubmitReport: (ReportTargetType, String, ReportCategory, String) -> Unit,
    onReportReview: (String, String) -> Unit,
    onOtherServiceClick: (String) -> Unit
) {
    val activeList = (servicesState as? UiState.Success)?.data.orEmpty()
    val myList = (myServicesState as? UiState.Success)?.data.orEmpty()
    val service = remember(serviceId, activeList, myList) {
        activeList.firstOrNull { it.id == serviceId } ?: myList.firstOrNull { it.id == serviceId }
    }
    val favIds = remember(favorites) { favorites.map { it.serviceId }.toSet() }
    val reviews = remember(reviewsState, serviceId) {
        (reviewsState as? UiState.Success)?.data.orEmpty().filter { it.serviceId == serviceId }
    }
    val otherServices = remember(activeList, service) {
        if (service == null) emptyList()
        else activeList.filter { it.providerId == service.providerId && it.id != service.id }
    }

    var showHireSheet by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(service?.id) {
        if (service != null) {
            onViewRecorded(service)
        }
    }

    if (service == null) {
        Box(Modifier.fillMaxSize().padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = PureWhite)
                }
                if (servicesState is UiState.Loading) {
                    LoadingPanel("Carregando serviço...")
                } else {
                    EmptyStatePanel(
                        title = "Serviço não encontrado",
                        subtitle = "Este serviço pode ter sido pausado ou removido pelo prestador.",
                        actionText = "Voltar",
                        onAction = onBack
                    )
                }
            }
        }
        return
    }

    val isOwner = service.providerId == currentUserId
    val isFavorite = service.id in favIds
    val category = SkillUpCategories.byId(service.categoryId)
    val billing = BillingType.fromRaw(service.billingType)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = PureWhite)
                    }
                    Row {
                        IconButton(onClick = { onToggleFavorite(service, isFavorite) }) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favoritar",
                                tint = if (isFavorite) NeonPink else PureWhite
                            )
                        }
                        if (!isOwner) {
                            IconButton(onClick = { showReportDialog = true }) {
                                Icon(Icons.Rounded.Flag, contentDescription = "Denunciar serviço", tint = SecondaryGray)
                            }
                        }
                    }
                }
            }

            if (!service.coverImageUri.isNullOrBlank()) {
                item {
                    AsyncImage(
                        model = service.coverImageUri,
                        contentDescription = service.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(18.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            item {
                NeonCard(accentBorder = service.featured) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(color = GraphiteElevated, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (!service.subcategory.isNullOrBlank()) {
                                Surface(color = GraphiteElevated, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = service.subcategory,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryGray,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Text(service.title, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatBrl(service.priceBrl),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Schedule, null, tint = SecondaryGray, modifier = Modifier.size(16.dp))
                                Text("${service.deliveryDays} dias • ${billing.label}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                            }
                        }
                        Text(service.description, style = MaterialTheme.typography.bodyLarge, color = PureWhite)
                        if (!service.additionalInfo.isNullOrBlank()) {
                            Text("Informações adicionais: ${service.additionalInfo}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                        }
                        if (service.tags.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                service.tags.forEach { tag ->
                                    Surface(color = GraphiteElevated, shape = RoundedCornerShape(8.dp)) {
                                        Text("#$tag", style = MaterialTheme.typography.labelSmall, color = NeonPurple, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Provider Info Card
            item {
                NeonCard(onClick = { onProviderClick(service.providerId) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UserAvatar(photoUrl = service.providerPhotoUrl, name = service.providerName, size = 48.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Prestador responsável", style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
                            Text(service.providerName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("@${service.providerUsername} • Toque para ver perfil e portfólio", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                        }
                    }
                }
            }

            // Primary Action Buttons
            if (!isOwner) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onChatClick(service) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("service_chat_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ElectricCyan)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Chat, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Conversar", color = ElectricCyan)
                        }
                        GradientButton(
                            text = "Solicitar serviço",
                            onClick = { showHireSheet = true },
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("request_service_button")
                        )
                    }
                }
            }

            // Real Reviews
            item {
                Text(
                    text = "Avaliações verificadas (${reviews.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite
                )
            }
            if (reviews.isEmpty()) {
                item {
                    NeonCard {
                        Text(
                            "Ainda não há avaliações reais para este serviço.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryGray,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(reviews, key = { it.id }) { rev ->
                    NeonCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(rev.clientName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Star, null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                    Text(" ${rev.overallRating}.0", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                                }
                            }
                            Text(rev.comment, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                            Text(
                                "Qualidade: ${rev.qualityRating}★ • Comunicação: ${rev.communicationRating}★ • Pontualidade: ${rev.punctualityRating}★",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryGray
                            )
                            TextButton(onClick = { onReportReview(rev.id, "Denúncia de avaliação abusiva") }) {
                                Text("Denunciar avaliação", color = ErrorRose, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Other services by provider
            if (otherServices.isNotEmpty()) {
                item {
                    Text("Outros serviços de ${service.providerName}", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                }
                items(otherServices, key = { "other_${it.id}" }) { other ->
                    ServiceCard(
                        service = other,
                        isFavorite = other.id in favIds,
                        onFavoriteClick = { onToggleFavorite(other, other.id in favIds) },
                        onClick = { onOtherServiceClick(other.id) }
                    )
                }
            }
        }
    }

    if (showHireSheet) {
        var requirements by remember { mutableStateOf("") }
        var deadlineDaysText by remember { mutableStateOf(service.deliveryDays.toString()) }
        ModalBottomSheet(
            onDismissRequest = { showHireSheet = false },
            containerColor = Graphite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Solicitar serviço", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                Text("${service.title} • ${formatBrl(service.priceBrl)}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                OutlinedTextField(
                    value = requirements,
                    onValueChange = { requirements = it },
                    label = { Text("Descreva os detalhes do trabalho") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("order_requirements_input")
                )
                OutlinedTextField(
                    value = deadlineDaysText,
                    onValueChange = { deadlineDaysText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Prazo desejado (em dias)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("order_deadline_input")
                )
                GradientButton(
                    text = "Enviar solicitação",
                    isLoading = isActionLoading,
                    onClick = {
                        val days = deadlineDaysText.toLongOrNull()?.coerceIn(1L, 365L) ?: service.deliveryDays
                        onSubmitOrder(service, requirements, days)
                        showHireSheet = false
                    },
                    modifier = Modifier.fillMaxWidth().testTag("confirm_order_button")
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showReportDialog) {
        ReportDialog(
            title = "Denunciar serviço",
            onDismiss = { showReportDialog = false },
            onSubmit = { cat, desc ->
                onSubmitReport(ReportTargetType.SERVICE, service.id, cat, desc)
                showReportDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicProfileScreen(
    targetUserId: String,
    currentUserId: String,
    profilesState: UiState<List<UserProfile>>,
    servicesState: UiState<List<ServiceListing>>,
    reviewsState: UiState<List<ServiceReview>>,
    portfolioState: UiState<List<PortfolioItem>>,
    favorites: List<FavoriteItem>,
    onBack: () -> Unit,
    onChatUser: (UserProfile) -> Unit,
    onServiceClick: (String) -> Unit,
    onToggleFavorite: (ServiceListing, Boolean) -> Unit,
    onReportUser: (String, ReportCategory, String) -> Unit
) {
    val profile = (profilesState as? UiState.Success)?.data?.firstOrNull { it.userId == targetUserId }
    val providerServices = (servicesState as? UiState.Success)?.data.orEmpty().filter { it.providerId == targetUserId }
    val providerReviews = (reviewsState as? UiState.Success)?.data.orEmpty().filter { it.providerId == targetUserId }
    val portfolio = (portfolioState as? UiState.Success)?.data.orEmpty()
    val favIds = remember(favorites) { favorites.map { it.serviceId }.toSet() }
    var showReport by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = PureWhite)
                    }
                    if (profile != null && profile.userId != currentUserId) {
                        IconButton(onClick = { showReport = true }) {
                            Icon(Icons.Rounded.Flag, contentDescription = "Denunciar perfil", tint = SecondaryGray)
                        }
                    }
                }
            }

            if (profile == null) {
                item { LoadingPanel("Carregando perfil profissional...") }
            } else {
                val level = SkillLevel.fromRaw(profile.skillLevel)
                item {
                    NeonCard(accentBorder = true) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                UserAvatar(profile.photoUrl, profile.fullName, size = 64.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(profile.fullName, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                                        if (profile.verified) {
                                            Icon(Icons.Rounded.Verified, contentDescription = "Verificado", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text("@${profile.username} • ${level.label} (${profile.skillScore} pts)", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                                    if (!profile.location.isNullOrBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.LocationOn, null, tint = SecondaryGray, modifier = Modifier.size(14.dp))
                                            Text(" ${profile.location}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                                        }
                                    }
                                }
                            }
                            if (!profile.bio.isNullOrBlank()) {
                                Text(profile.bio, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                            }
                            if (profile.skills.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    profile.skills.forEach { sk ->
                                        Surface(color = GraphiteElevated, shape = RoundedCornerShape(8.dp)) {
                                            Text(sk, style = MaterialTheme.typography.labelSmall, color = NeonPurple, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                    }
                                }
                            }
                            val avg = if (providerReviews.isEmpty()) 0.0 else providerReviews.map { it.overallRating }.average()
                            Text(
                                text = String.format(Locale("pt", "BR"), "Avaliação média: %.1f★ (%d avaliações)", avg, providerReviews.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = WarningAmber
                            )
                            if (profile.userId != currentUserId) {
                                GradientButton(
                                    text = "Enviar mensagem",
                                    onClick = { onChatUser(profile) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                if (portfolio.isNotEmpty()) {
                    item {
                        Text("Portfólio (${portfolio.size})", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    }
                    items(portfolio, key = { it.id }) { item ->
                        NeonCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!item.imageUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = item.imageUri,
                                        contentDescription = item.title,
                                        modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                if (!item.description.isNullOrBlank()) {
                                    Text(item.description, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Serviços publicados (${providerServices.size})", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                }
                items(providerServices, key = { it.id }) { srv ->
                    ServiceCard(
                        service = srv,
                        isFavorite = srv.id in favIds,
                        onFavoriteClick = { onToggleFavorite(srv, srv.id in favIds) },
                        onClick = { onServiceClick(srv.id) }
                    )
                }
            }
        }
    }

    if (showReport && profile != null) {
        ReportDialog(
            title = "Denunciar usuário",
            onDismiss = { showReport = false },
            onSubmit = { cat, desc ->
                onReportUser(profile.userId, cat, desc)
                showReport = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportDialog(
    title: String,
    onDismiss: () -> Unit,
    onSubmit: (ReportCategory, String) -> Unit
) {
    var category by remember { mutableStateOf(ReportCategory.INAPPROPRIATE) }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Graphite,
        title = { Text(title, color = PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Categoria da denúncia", style = MaterialTheme.typography.labelMedium, color = SecondaryGray)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descreva o ocorrido") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(category, description) },
                enabled = description.trim().length >= 5
            ) {
                Text("Enviar denúncia", color = ErrorRose)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = SecondaryGray)
            }
        }
    )
}
