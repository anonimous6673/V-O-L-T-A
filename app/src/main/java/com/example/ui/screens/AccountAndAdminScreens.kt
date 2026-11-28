package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AdminAuditLog
import com.example.data.model.AppNotification
import com.example.data.model.FavoriteItem
import com.example.data.model.ModerationReport
import com.example.data.model.NotificationType
import com.example.data.model.PlanTier
import com.example.data.model.PlatformConfig
import com.example.data.model.ReportStatus
import com.example.data.model.RoleMode
import com.example.data.model.ServiceListing
import com.example.data.model.ServiceOrder
import com.example.data.model.ServiceReview
import com.example.data.model.ServiceStatus
import com.example.data.model.SkillLevel
import com.example.data.model.SkillScoreBreakdown
import com.example.data.model.SubscriptionRecord
import com.example.data.model.SubscriptionStatus
import com.example.data.model.UserPrivateAccount
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GradientButton
import com.example.ui.components.NeonCard
import com.example.ui.components.SkillScoreMeter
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

@Composable
fun FavoritesScreen(
    favorites: List<FavoriteItem>,
    onBack: () -> Unit,
    onServiceClick: (String) -> Unit,
    onRemoveFavorite: (FavoriteItem) -> Unit,
    onExplore: () -> Unit
) {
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
                    Text("Favoritos", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                }
            }
            if (favorites.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = "Nenhum serviço favoritado",
                        subtitle = "Toque no ícone de coração em qualquer serviço para salvá-lo aqui.",
                        actionText = "Explorar serviços",
                        onAction = onExplore
                    )
                }
            } else {
                items(favorites, key = { it.id }) { fav ->
                    NeonCard(onClick = { onServiceClick(fav.serviceId) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fav.serviceTitle, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text("por ${fav.providerName} • ${formatBrl(fav.priceBrl)}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                            }
                            IconButton(onClick = { onRemoveFavorite(fav) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remover favorito", tint = ErrorRose)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReviewsScreen(
    currentUserId: String,
    reviewsState: UiState<List<ServiceReview>>,
    onBack: () -> Unit
) {
    val allReviews = (reviewsState as? UiState.Success)?.data.orEmpty()
    var tab by remember { mutableIntStateOf(0) }
    val shown = remember(allReviews, tab, currentUserId) {
        if (tab == 0) allReviews.filter { it.providerId == currentUserId }
        else allReviews.filter { it.clientId == currentUserId }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = PureWhite)
                }
                Text("Avaliações", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
            }
            TabRow(selectedTabIndex = tab, containerColor = Graphite, contentColor = ElectricCyan) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Recebidas") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Enviadas") })
            }
            if (shown.isEmpty()) {
                Box(Modifier.padding(16.dp)) {
                    EmptyStatePanel(
                        title = "Sem avaliações ainda",
                        subtitle = "As avaliações aparecem somente após pedidos reais concluídos na plataforma."
                    )
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(shown, key = { it.id }) { rev ->
                        NeonCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(rev.clientName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Star, null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                        Text(" ${rev.overallRating}.0", color = PureWhite, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                                Text(rev.comment, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                                Text(
                                    "Qualidade ${rev.qualityRating}★ • Comunicação ${rev.communicationRating}★ • Pontualidade ${rev.punctualityRating}★",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryGray
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SkillScoreScreen(
    skillScore: SkillScoreBreakdown?,
    onBack: () -> Unit
) {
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
                    Text("Sistema SkillScore", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                }
            }

            item {
                NeonCard(accentBorder = true) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_skillscore_badge,
                            contentDescription = "Emblema SkillScore",
                            modifier = Modifier.size(110.dp).clip(RoundedCornerShape(20.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Text("Pontuação Auditável e Meritocrática", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text(
                            "O SkillScore nunca pode ser comprado. Novos usuários começam com uma base justa e evoluem com entregas reais e avaliações verificadas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryGray
                        )
                    }
                }
            }

            if (skillScore != null) {
                item {
                    SkillScoreMeter(skillScore.score, skillScore.level, skillScore.progressToNextLevel)
                }
                item {
                    NeonCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Composição da Pontuação", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            ScoreRow("Base inicial justa", "${skillScore.baseTrustPoints} / 100 pts")
                            ScoreRow("Perfil e portfólio", "${skillScore.profileQualityPoints} / 100 pts")
                            ScoreRow("Qualidade nas avaliações", "${skillScore.ratingPoints} / 350 pts")
                            ScoreRow("Pedidos concluídos (${skillScore.completedOrders})", "${skillScore.volumePoints} / 250 pts")
                            ScoreRow("Taxa de conclusão (${skillScore.completionRatePercent}%)", "${skillScore.completionRatePoints} / 100 pts")
                            ScoreRow("Pontualidade (${skillScore.punctualityPercent}%)", "${skillScore.punctualityPoints} / 100 pts")
                        }
                    }
                }
            }

            item {
                NeonCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Níveis de Evolução", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        SkillLevel.entries.forEach { lvl ->
                            val active = skillScore?.level == lvl
                            Text(
                                text = "${if (active) "▶ " else "• "}${lvl.label} — a partir de ${lvl.minScore} pontos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (active) ElectricCyan else SecondaryGray
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
        Text(value, style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = PureWhite)
                    }
                    Text("Notificações", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                }
            }
            if (notifications.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = "Tudo em dia",
                        subtitle = "Você receberá alertas aqui quando houver novos pedidos, mensagens ou avaliações."
                    )
                }
            } else {
                items(notifications, key = { it.id }) { notif ->
                    NeonCard(
                        accentBorder = !notif.read,
                        onClick = { if (!notif.read) onMarkRead(notif.id) }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(NotificationType.fromRaw(notif.type).label, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                if (!notif.read) {
                                    Text("Não lida", style = MaterialTheme.typography.labelSmall, color = NeonPink)
                                }
                            }
                            Text(notif.title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text(notif.body, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlansScreen(
    currentProfile: UserProfile?,
    subscriptions: List<SubscriptionRecord>,
    platformConfig: PlatformConfig,
    isLoading: Boolean,
    onBack: () -> Unit,
    onSelectPlan: (PlanTier) -> Unit
) {
    val activeTier = PlanTier.fromRaw(currentProfile?.planTier)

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
                    Text("Planos e Assinaturas", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                }
            }

            item {
                NeonCard {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Info, null, tint = WarningAmber)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Integração de pagamento (Brasil)", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text(
                                text = if (platformConfig.paymentGatewayConfigured) {
                                    "Provedor ativo: ${platformConfig.paymentProviderName}."
                                } else {
                                    "Integração com provedor brasileiro (Mercado Pago / Asaas / Stripe BR) pendente de configuração. Nenhuma cobrança é simulada e planos pagos só são ativados mediante confirmação real do provedor."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryGray
                            )
                        }
                    }
                }
            }

            items(PlanTier.entries) { plan ->
                val isCurrent = activeTier == plan
                NeonCard(accentBorder = isCurrent || plan == PlanTier.PREMIUM) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(plan.title, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                            Text(
                                text = if (plan.priceBrl == 0.0) "Grátis" else "${formatBrl(plan.priceBrl)}/mês",
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricCyan
                            )
                        }
                        plan.highlights.forEach { item ->
                            Text("✓ $item", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                        }
                        GradientButton(
                            text = when {
                                isCurrent -> "Plano atual"
                                plan == PlanTier.FREE -> "Usar Plano Free"
                                else -> "Solicitar ${plan.title}"
                            },
                            enabled = !isCurrent,
                            isLoading = isLoading,
                            onClick = { onSelectPlan(plan) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (subscriptions.isNotEmpty()) {
                item {
                    Text("Histórico de assinaturas", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
                items(subscriptions, key = { it.id }) { sub ->
                    NeonCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${PlanTier.fromRaw(sub.planTier).title} • ${formatBrl(sub.priceBrl)}", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text(
                                text = "Status: ${SubscriptionStatus.fromRaw(sub.status).label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (sub.status == SubscriptionStatus.ACTIVE.name) SuccessGreen else WarningAmber
                            )
                            Text("Provedor: ${sub.paymentProvider}", style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    privateAccount: UserPrivateAccount?,
    onBack: () -> Unit,
    onSwitchRole: (RoleMode) -> Unit,
    onUpdateNotifications: (Boolean, Boolean, Boolean) -> Unit,
    onOpenInstitutional: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var notifyOrders by remember(privateAccount?.userId) { mutableStateOf(privateAccount?.notifyOrders ?: true) }
    var notifyMessages by remember(privateAccount?.userId) { mutableStateOf(privateAccount?.notifyMessages ?: true) }
    var notifyReviews by remember(privateAccount?.userId) { mutableStateOf(privateAccount?.notifyReviews ?: true) }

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
                    Text("Configurações", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                }
            }

            if (profile != null) {
                item {
                    NeonCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Modo de atuação na plataforma", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            val currentMode = RoleMode.fromRaw(profile.roleMode)
                            RoleMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = currentMode == mode,
                                    onClick = { onSwitchRole(mode) },
                                    label = { Text(mode.description) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            item {
                NeonCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Notificações e Privacidade (LGPD)", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        if (!privateAccount?.email.isNullOrBlank()) {
                            Text("E-mail privado: ${privateAccount?.email}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                        }
                        SettingToggleRow("Alertas de pedidos", notifyOrders) {
                            notifyOrders = it
                            onUpdateNotifications(notifyOrders, notifyMessages, notifyReviews)
                        }
                        SettingToggleRow("Alertas de mensagens", notifyMessages) {
                            notifyMessages = it
                            onUpdateNotifications(notifyOrders, notifyMessages, notifyReviews)
                        }
                        SettingToggleRow("Alertas de avaliações", notifyReviews) {
                            notifyReviews = it
                            onUpdateNotifications(notifyOrders, notifyMessages, notifyReviews)
                        }
                    }
                }
            }

            item {
                NeonCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Documentos e Suporte", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        OutlinedButton(onClick = { onOpenInstitutional("termos") }, modifier = Modifier.fillMaxWidth()) {
                            Text("Termos de Uso", color = PureWhite)
                        }
                        OutlinedButton(onClick = { onOpenInstitutional("privacidade") }, modifier = Modifier.fillMaxWidth()) {
                            Text("Política de Privacidade e LGPD", color = PureWhite)
                        }
                        OutlinedButton(onClick = { onOpenInstitutional("ajuda") }, modifier = Modifier.fillMaxWidth()) {
                            Text("Central de Ajuda", color = PureWhite)
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button"),
                    border = BorderStroke(1.dp, ErrorRose),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = ErrorRose)
                    Spacer(Modifier.size(8.dp))
                    Text("Sair da conta", color = ErrorRose)
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun InstitutionalInfoScreen(
    section: String,
    onBack: () -> Unit
) {
    val title = when (section) {
        "sobre" -> "Sobre o SKILLUP"
        "ajuda" -> "Central de Ajuda"
        "termos" -> "Termos de Uso"
        else -> "Política de Privacidade e LGPD"
    }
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
                    Text(title, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                }
            }
            item {
                NeonCard {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(legalContentFor(section), style = MaterialTheme.typography.bodyLarge, color = PureWhite)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPanelScreen(
    usersState: UiState<List<UserProfile>>,
    servicesState: UiState<List<ServiceListing>>,
    ordersState: UiState<List<ServiceOrder>>,
    reportsState: UiState<List<ModerationReport>>,
    logsState: UiState<List<AdminAuditLog>>,
    onBack: () -> Unit,
    onToggleVerifyUser: (String, Boolean) -> Unit,
    onToggleSuspendUser: (String, Boolean) -> Unit,
    onModerateService: (String, ServiceStatus, Boolean) -> Unit,
    onResolveReport: (String, ReportStatus, String) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val services = (servicesState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val logs = (logsState as? UiState.Success)?.data.orEmpty()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = PureWhite)
                }
                Text("Painel Administrativo", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
            }

            // Admin KPI summary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminKpiChip("Usuários: ${users.size}", Modifier.weight(1f))
                AdminKpiChip("Serviços: ${services.size}", Modifier.weight(1f))
                AdminKpiChip("Pedidos: ${orders.size}", Modifier.weight(1f))
                AdminKpiChip("Denúncias: ${reports.count { it.status == ReportStatus.PENDING.name }}", Modifier.weight(1f))
            }

            TabRow(selectedTabIndex = tab, containerColor = Graphite, contentColor = ElectricCyan) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Usuários") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Serviços") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Denúncias") })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Logs") })
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> items(users, key = { it.userId }) { u ->
                        NeonCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${u.fullName} (@${u.username})", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                Text(
                                    "Plano: ${u.planTier} • Verificado: ${u.verified} • Suspenso: ${u.suspended}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryGray
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onToggleVerifyUser(u.userId, !u.verified) }) {
                                        Icon(Icons.Rounded.Verified, null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(if (u.verified) "Remover selo" else "Verificar", color = ElectricCyan)
                                    }
                                    OutlinedButton(onClick = { onToggleSuspendUser(u.userId, !u.suspended) }) {
                                        Icon(Icons.Rounded.Block, null, tint = ErrorRose, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(if (u.suspended) "Reativar" else "Suspender", color = ErrorRose)
                                    }
                                }
                            }
                        }
                    }

                    1 -> items(services, key = { it.id }) { srv ->
                        NeonCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(srv.title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                Text("${srv.providerName} • Status: ${srv.status} • Destaque: ${srv.featured}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        onModerateService(srv.id, ServiceStatus.ACTIVE, !srv.featured)
                                    }) {
                                        Text(if (srv.featured) "Remover destaque" else "Destacar", color = ElectricCyan)
                                    }
                                    OutlinedButton(onClick = {
                                        val next = if (srv.status == ServiceStatus.REMOVED.name) ServiceStatus.ACTIVE else ServiceStatus.REMOVED
                                        onModerateService(srv.id, next, false)
                                    }) {
                                        Text(if (srv.status == ServiceStatus.REMOVED.name) "Restaurar" else "Remover", color = ErrorRose)
                                    }
                                }
                            }
                        }
                    }

                    2 -> items(reports, key = { it.id }) { rep ->
                        NeonCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${rep.targetType} • ${rep.category} (${rep.status})", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                Text(rep.description, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                                if (rep.status == ReportStatus.PENDING.name) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onResolveReport(rep.id, ReportStatus.RESOLVED, "Resolvido pelo administrador") }) {
                                            Icon(Icons.Rounded.CheckCircle, null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Resolver", color = SuccessGreen)
                                        }
                                        OutlinedButton(onClick = { onResolveReport(rep.id, ReportStatus.DISMISSED, "Arquivada após análise") }) {
                                            Text("Arquivar", color = SecondaryGray)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> items(logs, key = { it.id }) { log ->
                        NeonCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${log.action} • ${log.targetType}", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                                Text("${log.details} (${log.adminEmail})", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiChip(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = GraphiteElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}
