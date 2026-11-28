package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BillingType
import com.example.data.model.OrderStatus
import com.example.data.model.ServiceListing
import com.example.data.model.SkillLevel
import com.example.data.model.SkillUpCategories
import com.example.data.model.UserProfile
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.Graphite
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.text.NumberFormat
import java.util.Locale

fun formatBrl(value: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    return formatter.format(value)
}

@Composable
fun SkillUpLogo(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 24.sp
) {
    val brandText = buildAnnotatedString {
        withStyle(SpanStyle(color = PureWhite, fontWeight = FontWeight.Bold)) {
            append("SKILL")
        }
        withStyle(
            SpanStyle(
                brush = Brush.linearGradient(listOf(NeonPurple, ElectricCyan)),
                fontWeight = FontWeight.ExtraBold
            )
        ) {
            append("UP")
        }
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Brush.linearGradient(listOf(NeonPurple, ElectricCyan))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "Logotipo SKILLUP",
                tint = DeepBlack,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = brandText,
            fontFamily = SpaceGroteskFontFamily,
            fontSize = fontSize,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderBrush = if (accentBorder) {
        Brush.linearGradient(listOf(NeonPurple.copy(alpha = 0.7f), ElectricCyan.copy(alpha = 0.7f)))
    } else {
        Brush.linearGradient(listOf(SubtleBorder, SubtleBorder))
    }
    Card(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Graphite),
        border = BorderStroke(1.dp, borderBrush),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        content = content
    )
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = NeonPurple,
            contentColor = PureWhite,
            disabledContainerColor = GraphiteElevated,
            disabledContentColor = SecondaryGray
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = PureWhite,
                strokeWidth = 2.dp
            )
        } else {
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServiceCard(
    service: ServiceListing,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = SkillUpCategories.byId(service.categoryId)
    val billing = BillingType.fromRaw(service.billingType)
    NeonCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("service_card_${service.id}"),
        accentBorder = service.featured,
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (!service.coverImageUri.isNullOrBlank()) {
                AsyncImage(
                    model = service.coverImageUri,
                    contentDescription = service.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    NeonPurple.copy(alpha = 0.28f),
                                    GraphiteElevated,
                                    ElectricCyan.copy(alpha = 0.18f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = category.name,
                        tint = ElectricCyan,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            if (service.featured) {
                Surface(
                    color = NeonPink.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Patrocinado",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            IconButton(
                onClick = onFavoriteClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(48.dp)
                    .testTag("favorite_btn_${service.id}")
            ) {
                Surface(
                    shape = CircleShape,
                    color = DeepBlack.copy(alpha = 0.72f)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remover dos favoritos" else "Favoritar serviço",
                        tint = if (isFavorite) NeonPink else PureWhite,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }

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
                    color = GraphiteElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Avaliação",
                        tint = WarningAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (service.ratingCount > 0) String.format(Locale("pt", "BR"), "%.1f (%d)", service.ratingAvg, service.ratingCount) else "Novo",
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite
                    )
                }
            }

            Text(
                text = service.title,
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "por ${service.providerName} (@${service.providerUsername})",
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (service.tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    service.tags.take(3).forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryGray
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = "Prazo",
                        tint = SecondaryGray,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${service.deliveryDays} dias • ${billing.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryGray
                    )
                }
                Text(
                    text = formatBrl(service.priceBrl),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
fun ProfessionalCard(
    profile: UserProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val level = SkillLevel.fromRaw(profile.skillLevel)
    NeonCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(photoUrl = profile.photoUrl, name = profile.fullName, size = 52.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = profile.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (profile.verified) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Perfil verificado",
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = "@${profile.username} • ${level.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryGray
                )
                if (profile.skills.isNotEmpty()) {
                    Text(
                        text = profile.skills.take(3).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonPurple,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                color = GraphiteElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${profile.skillScore}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan
                    )
                    Text(
                        text = "Score",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryGray
                    )
                }
            }
        }
    }
}

@Composable
fun UserAvatar(
    photoUrl: String?,
    name: String,
    size: androidx.compose.ui.unit.Dp = 44.dp
) {
    if (!photoUrl.isNullOrBlank()) {
        AsyncImage(
            model = photoUrl,
            contentDescription = "Avatar de $name",
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(1.5.dp, Brush.linearGradient(listOf(NeonPurple, ElectricCyan)), CircleShape),
            contentScale = ContentScale.Crop
        )
    } else {
        val initials = name.trim().split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "SU" }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(NeonPurple.copy(alpha = 0.8f), ElectricCyan.copy(alpha = 0.6f)))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleSmall,
                color = DeepBlack,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun OrderStatusBadge(status: OrderStatus) {
    val (bg, fg) = when (status) {
        OrderStatus.PENDING -> WarningAmber.copy(alpha = 0.16f) to WarningAmber
        OrderStatus.ACCEPTED -> ElectricCyan.copy(alpha = 0.16f) to ElectricCyan
        OrderStatus.IN_PROGRESS -> NeonPurple.copy(alpha = 0.22f) to NeonPurple
        OrderStatus.AWAITING_APPROVAL -> NeonPink.copy(alpha = 0.18f) to NeonPink
        OrderStatus.COMPLETED -> SuccessGreen.copy(alpha = 0.18f) to SuccessGreen
        OrderStatus.REJECTED, OrderStatus.CANCELLED -> ErrorRose.copy(alpha = 0.18f) to ErrorRose
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SkillScoreMeter(
    score: Int,
    level: SkillLevel,
    progress: Float,
    modifier: Modifier = Modifier
) {
    NeonCard(modifier = modifier.fillMaxWidth(), accentBorder = true) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SkillScore",
                        style = MaterialTheme.typography.labelMedium,
                        color = SecondaryGray
                    )
                    Text(
                        text = "$score / 1000",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ElectricCyan
                    )
                }
                Surface(
                    color = NeonPurple.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonPurple)
                ) {
                    Text(
                        text = "Nível ${level.label}",
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = ElectricCyan,
                trackColor = GraphiteElevated
            )
            val nextLabel = level.nextThreshold?.let { "Próximo nível em $it pontos" } ?: "Nível máximo atingido!"
            Text(
                text = nextLabel,
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryGray
            )
        }
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    NeonCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_empty_marketplace,
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryGray
            )
            if (actionText != null && onAction != null) {
                GradientButton(
                    text = actionText,
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun LoadingPanel(message: String = "Carregando...") {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(color = ElectricCyan)
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = SecondaryGray)
        }
    }
}

@Composable
fun ErrorPanel(message: String) {
    NeonCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Ops! Algo deu errado",
                style = MaterialTheme.typography.titleMedium,
                color = ErrorRose
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryGray
            )
        }
    }
}
