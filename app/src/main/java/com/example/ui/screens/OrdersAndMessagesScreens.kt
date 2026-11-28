package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.OrderHistoryEntry
import com.example.data.model.OrderStatus
import com.example.data.model.ReportCategory
import com.example.data.model.ReportTargetType
import com.example.data.model.ServiceOrder
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorPanel
import com.example.ui.components.GradientButton
import com.example.ui.components.LoadingPanel
import com.example.ui.components.NeonCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatBrl
import com.example.ui.state.UiState
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.Graphite
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrdersScreen(
    currentUserId: String,
    ordersState: UiState<List<ServiceOrder>>,
    orderHistoryState: UiState<List<OrderHistoryEntry>>,
    onTransitionStatus: (ServiceOrder, OrderStatus, String) -> Unit,
    onSelectOrderForHistory: (String?) -> Unit,
    onOpenChat: (otherUserId: String, otherUserName: String) -> Unit,
    onSubmitReview: (ServiceOrder, Int, Int, Int, Int, String) -> Unit,
    onExploreServices: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var deliveryTargetOrder by remember { mutableStateOf<ServiceOrder?>(null) }
    var reviewTargetOrder by remember { mutableStateOf<ServiceOrder?>(null) }
    var historyTargetOrder by remember { mutableStateOf<ServiceOrder?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Pedidos", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                Text("Acompanhe solicitações recebidas e contratadas.", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Graphite,
                contentColor = ElectricCyan
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Recebidos (Prestador)") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Solicitados (Contratante)") }
                )
            }

            when (ordersState) {
                is UiState.Loading -> LoadingPanel("Carregando pedidos...")
                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorPanel(ordersState.message) }
                is UiState.Success -> {
                    val filtered = ordersState.data.filter { order ->
                        if (selectedTab == 0) order.providerId == currentUserId else order.clientId == currentUserId
                    }
                    if (filtered.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyStatePanel(
                                title = if (selectedTab == 0) "Nenhuma solicitação recebida" else "Nenhum pedido realizado",
                                subtitle = if (selectedTab == 0) "Publique serviços completos para receber pedidos de contratantes." else "Explore o marketplace e solicite seu primeiro serviço.",
                                actionText = "Explorar marketplace",
                                onAction = onExploreServices
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { order ->
                                val status = OrderStatus.fromRaw(order.status)
                                val isProvider = order.providerId == currentUserId
                                val otherId = if (isProvider) order.clientId else order.providerId
                                val otherName = if (isProvider) order.clientName else order.providerName

                                NeonCard(modifier = Modifier.testTag("order_card_${order.id}")) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OrderStatusBadge(status)
                                            Text(
                                                text = formatBrl(order.agreedPriceBrl),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = ElectricCyan
                                            )
                                        }
                                        Text(order.serviceTitle, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        Text(
                                            text = if (isProvider) "Contratante: ${order.clientName}" else "Prestador: ${order.providerName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SecondaryGray
                                        )
                                        Text(
                                            text = "Detalhes: ${order.requirements}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PureWhite
                                        )
                                        Text(
                                            text = "Prazo desejado: ${order.desiredDeadlineDays} dias",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SecondaryGray
                                        )
                                        if (!order.deliveryNote.isNullOrBlank()) {
                                            Surface(
                                                color = GraphiteElevated,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, SubtleBorder)
                                            ) {
                                                Text(
                                                    text = "Entrega: ${order.deliveryNote}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ElectricCyan,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        }

                                        // Action Buttons
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onOpenChat(otherId, otherName) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.Chat, null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("Chat", color = ElectricCyan)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onSelectOrderForHistory(order.id)
                                                    historyTargetOrder = order
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.History, null, tint = SecondaryGray, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("Histórico", color = SecondaryGray)
                                            }
                                        }

                                        if (isProvider) {
                                            when (status) {
                                                OrderStatus.PENDING -> {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                        OutlinedButton(
                                                            onClick = { onTransitionStatus(order, OrderStatus.REJECTED, "Solicitação recusada pelo prestador.") },
                                                            modifier = Modifier.weight(1f),
                                                            border = BorderStroke(1.dp, ErrorRose)
                                                        ) {
                                                            Text("Recusar", color = ErrorRose)
                                                        }
                                                        GradientButton(
                                                            text = "Aceitar",
                                                            onClick = { onTransitionStatus(order, OrderStatus.ACCEPTED, "Pedido aceito pelo prestador.") },
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                }
                                                OrderStatus.ACCEPTED -> {
                                                    GradientButton(
                                                        text = "Iniciar andamento",
                                                        onClick = { onTransitionStatus(order, OrderStatus.IN_PROGRESS, "Trabalho iniciado.") },
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                                OrderStatus.IN_PROGRESS -> {
                                                    GradientButton(
                                                        text = "Entregar trabalho",
                                                        onClick = { deliveryTargetOrder = order },
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                                else -> Unit
                                            }
                                        } else {
                                            when (status) {
                                                OrderStatus.PENDING, OrderStatus.ACCEPTED -> {
                                                    OutlinedButton(
                                                        onClick = { onTransitionStatus(order, OrderStatus.CANCELLED, "Cancelado pelo contratante.") },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        border = BorderStroke(1.dp, ErrorRose)
                                                    ) {
                                                        Text("Cancelar pedido", color = ErrorRose)
                                                    }
                                                }
                                                OrderStatus.AWAITING_APPROVAL -> {
                                                    GradientButton(
                                                        text = "Confirmar conclusão",
                                                        onClick = { onTransitionStatus(order, OrderStatus.COMPLETED, "Conclusão confirmada pelo contratante.") },
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                                OrderStatus.COMPLETED -> {
                                                    if (!order.reviewed) {
                                                        GradientButton(
                                                            text = "Avaliar prestador",
                                                            onClick = { reviewTargetOrder = order },
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                    } else {
                                                        Text(
                                                            "✓ Avaliação registrada",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = ElectricCyan
                                                        )
                                                    }
                                                }
                                                else -> Unit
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

    deliveryTargetOrder?.let { order ->
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { deliveryTargetOrder = null },
            containerColor = Graphite,
            title = { Text("Entregar trabalho", color = PureWhite) },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Mensagem ou resumo da entrega") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onTransitionStatus(order, OrderStatus.AWAITING_APPROVAL, note)
                    deliveryTargetOrder = null
                }) {
                    Text("Confirmar entrega", color = ElectricCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { deliveryTargetOrder = null }) {
                    Text("Cancelar", color = SecondaryGray)
                }
            }
        )
    }

    reviewTargetOrder?.let { order ->
        ReviewOrderDialog(
            order = order,
            onDismiss = { reviewTargetOrder = null },
            onSubmit = { q, c, p, o, comment ->
                onSubmitReview(order, q, c, p, o, comment)
                reviewTargetOrder = null
            }
        )
    }

    historyTargetOrder?.let {
        AlertDialog(
            onDismissRequest = {
                historyTargetOrder = null
                onSelectOrderForHistory(null)
            },
            containerColor = Graphite,
            title = { Text("Histórico do pedido", color = PureWhite) },
            text = {
                when (orderHistoryState) {
                    is UiState.Loading -> LoadingPanel("Carregando histórico...")
                    is UiState.Error -> ErrorPanel(orderHistoryState.message)
                    is UiState.Success -> {
                        if (orderHistoryState.data.isEmpty()) {
                            Text("Sem registros de alteração.", color = SecondaryGray)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                orderHistoryState.data.forEach { entry ->
                                    Column {
                                        Text(
                                            text = "${OrderStatus.fromRaw(entry.toStatus).label} • ${entry.actorName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ElectricCyan
                                        )
                                        Text(entry.note, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    historyTargetOrder = null
                    onSelectOrderForHistory(null)
                }) {
                    Text("Fechar", color = PureWhite)
                }
            }
        )
    }
}

@Composable
private fun ReviewOrderDialog(
    order: ServiceOrder,
    onDismiss: () -> Unit,
    onSubmit: (Int, Int, Int, Int, String) -> Unit
) {
    var quality by remember { mutableIntStateOf(5) }
    var communication by remember { mutableIntStateOf(5) }
    var punctuality by remember { mutableIntStateOf(5) }
    var overall by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Graphite,
        title = { Text("Avaliar ${order.providerName}", color = PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StarRatingSelector("Qualidade", quality) { quality = it }
                StarRatingSelector("Comunicação", communication) { communication = it }
                StarRatingSelector("Pontualidade", punctuality) { punctuality = it }
                StarRatingSelector("Experiência geral", overall) { overall = it }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Seu comentário") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(quality, communication, punctuality, overall, comment) },
                enabled = comment.trim().length >= 3
            ) {
                Text("Publicar avaliação", color = ElectricCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = SecondaryGray)
            }
        }
    )
}

@Composable
private fun StarRatingSelector(label: String, rating: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = PureWhite)
        Row {
            (1..5).forEach { star ->
                IconButton(onClick = { onChange(star) }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "$star estrelas",
                        tint = if (star <= rating) WarningAmber else SecondaryGray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ConversationsScreen(
    currentUserId: String,
    conversationsState: UiState<List<Conversation>>,
    onOpenConversation: (Conversation) -> Unit,
    onExploreServices: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR")) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Mensagens", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                Text("Conversas privadas com profissionais e contratantes.", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
            }

            when (conversationsState) {
                is UiState.Loading -> item { LoadingPanel("Carregando conversas...") }
                is UiState.Error -> item { ErrorPanel(conversationsState.message) }
                is UiState.Success -> {
                    if (conversationsState.data.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                title = "Nenhuma conversa iniciada",
                                subtitle = "Abra qualquer serviço ou pedido para conversar diretamente com outro usuário.",
                                actionText = "Explorar serviços",
                                onAction = onExploreServices
                            )
                        }
                    } else {
                        items(conversationsState.data, key = { it.id }) { conv ->
                            val otherId = conv.participantIds.firstOrNull { it != currentUserId }.orEmpty()
                            val otherName = conv.participantNames[otherId] ?: "Usuário SKILLUP"
                            val hasUnread = currentUserId in conv.unreadBy
                            val timeStr = conv.updatedAt?.toDate()?.let { formatter.format(it) } ?: ""

                            NeonCard(
                                accentBorder = hasUnread,
                                onClick = { onOpenConversation(conv) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    UserAvatar(photoUrl = null, name = otherName, size = 46.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(otherName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                            Text(timeStr, style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
                                        }
                                        if (!conv.serviceTitle.isNullOrBlank()) {
                                            Text(conv.serviceTitle, style = MaterialTheme.typography.labelSmall, color = NeonPurple)
                                        }
                                        Text(
                                            text = conv.lastMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (hasUnread) PureWhite else SecondaryGray,
                                            maxLines = 1
                                        )
                                    }
                                    if (hasUnread) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(ElectricCyan)
                                        )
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
fun ChatScreen(
    conversationId: String,
    currentUserId: String,
    conversationsState: UiState<List<Conversation>>,
    messagesState: UiState<List<ChatMessage>>,
    onBack: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onMarkRead: (Conversation) -> Unit,
    onSendMessage: (Conversation, String) -> Unit,
    onReportMessage: (String, ReportCategory, String) -> Unit
) {
    val conversation = (conversationsState as? UiState.Success)?.data?.firstOrNull { it.id == conversationId }
    var messageText by remember { mutableStateOf("") }
    var reportMessageTarget by remember { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale("pt", "BR")) }

    LaunchedEffect(conversationId) {
        onSelectConversation(conversationId)
    }

    LaunchedEffect(conversation?.id, conversation?.unreadBy) {
        if (conversation != null && currentUserId in conversation.unreadBy) {
            onMarkRead(conversation)
        }
    }

    val otherId = conversation?.participantIds?.firstOrNull { it != currentUserId }.orEmpty()
    val otherName = conversation?.participantNames?.get(otherId) ?: "Chat"

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            Surface(color = Graphite, border = BorderStroke(1.dp, SubtleBorder)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = PureWhite)
                    }
                    UserAvatar(photoUrl = null, name = otherName, size = 36.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(otherName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        if (!conversation?.serviceTitle.isNullOrBlank()) {
                            Text(conversation?.serviceTitle.orEmpty(), style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                    }
                }
            }

            when (messagesState) {
                is UiState.Loading -> Box(Modifier.weight(1f).fillMaxWidth()) { LoadingPanel("Carregando mensagens...") }
                is UiState.Error -> Box(Modifier.weight(1f).padding(16.dp)) { ErrorPanel(messagesState.message) }
                is UiState.Success -> {
                    val msgs = messagesState.data
                    LaunchedEffect(msgs.size) {
                        if (msgs.isNotEmpty()) {
                            listState.animateScrollToItem(msgs.lastIndex)
                        }
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(msgs, key = { it.id }) { msg ->
                            val isMine = msg.senderId == currentUserId
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = if (isMine) NeonPurple.copy(alpha = 0.35f) else GraphiteElevated,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, if (isMine) NeonPurple else SubtleBorder),
                                    modifier = Modifier.widthIn(max = 300.dp)
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            val date = msg.createdAt?.toDate() ?: Date()
                                            Text(timeFmt.format(date), style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
                                            if (!isMine) {
                                                IconButton(
                                                    onClick = { reportMessageTarget = msg },
                                                    modifier = Modifier.size(20.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Flag, contentDescription = "Denunciar mensagem", tint = SecondaryGray, modifier = Modifier.size(14.dp))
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

            if (conversation != null) {
                Surface(color = Graphite, border = BorderStroke(1.dp, SubtleBorder)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it },
                            placeholder = { Text("Escreva sua mensagem...", color = SecondaryGray) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_message_input"),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = SubtleBorder,
                                focusedContainerColor = DeepBlack,
                                unfocusedContainerColor = DeepBlack,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite
                            )
                        )
                        IconButton(
                            onClick = {
                                val txt = messageText.trim()
                                if (txt.isNotEmpty()) {
                                    onSendMessage(conversation, txt)
                                    messageText = ""
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ElectricCyan)
                                .testTag("chat_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar", tint = DeepBlack)
                        }
                    }
                }
            }
        }
    }

    reportMessageTarget?.let { msg ->
        ReportDialog(
            title = "Denunciar mensagem",
            onDismiss = { reportMessageTarget = null },
            onSubmit = { cat, desc ->
                onReportMessage(msg.id, cat, desc)
                reportMessageTarget = null
            }
        )
    }
}
