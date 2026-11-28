package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.GoogleAuthHelper
import com.example.data.model.PlanTier
import com.example.data.model.SkillUpCategories
import com.example.ui.components.NeonCard
import com.example.ui.components.SkillUpLogo
import com.example.ui.components.formatBrl
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.Graphite
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class LegalModalType(val title: String) {
    ABOUT("Sobre o SKILLUP"),
    HELP("Central de Ajuda"),
    TERMS("Termos de Uso"),
    PRIVACY("Política de Privacidade e LGPD"),
    COMMUNITY("Diretrizes da Comunidade e Cancelamento")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AuthLandingScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val listState = rememberLazyListState()

    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var searchDraft by remember { mutableStateOf("") }
    var activeLegalModal by remember { mutableStateOf<LegalModalType?>(null) }
    var expandedFaqIndex by remember { mutableStateOf<Int?>(0) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        delay(150L)
        GoogleAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    val triggerGoogleSignIn: () -> Unit = {
        authError = null
        isLoading = true
        GoogleAuthHelper.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                authError = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    Scaffold(
        containerColor = DeepBlack,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkillUpLogo()
                        OutlinedButton(
                            onClick = triggerGoogleSignIn,
                            enabled = !isLoading,
                            border = BorderStroke(1.dp, NeonPurple),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("header_login_button")
                        ) {
                            Text("Entrar", color = PureWhite)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val navChips = listOf(
                            "Início" to 0,
                            "Categorias" to 2,
                            "Como funciona" to 3,
                            "Planos" to 5,
                            "FAQ" to 6
                        )
                        items(navChips) { (label, idx) ->
                            FilterChip(
                                selected = false,
                                onClick = { scope.launch { listState.animateScrollToItem(idx) } },
                                label = { Text(label, color = SecondaryGray) },
                                colors = FilterChipDefaults.filterChipColors(containerColor = Graphite),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = SubtleBorder
                                )
                            )
                        }
                    }
                }

                // Hero Section
                item {
                    NeonCard(accentBorder = true) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AsyncImage(
                                model = R.drawable.img_hero_skillup,
                                contentDescription = "Marketplace tecnológico SKILLUP",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(165.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )

                            Surface(
                                color = NeonPurple.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "SUAS HABILIDADES TÊM VALOR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }

                            Text(
                                text = "Suas habilidades podem mudar seu futuro.",
                                style = MaterialTheme.typography.displayMedium,
                                color = PureWhite
                            )

                            Text(
                                text = "Encontre oportunidades, ofereça seus serviços e conecte-se com pessoas que valorizam o que você sabe fazer.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = SecondaryGray
                            )

                            OutlinedTextField(
                                value = searchDraft,
                                onValueChange = { searchDraft = it },
                                placeholder = {
                                    Text("O que você está procurando?", color = SecondaryGray)
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = "Pesquisar", tint = ElectricCyan)
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("landing_search_input"),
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

                            if (authError != null) {
                                Surface(
                                    color = ErrorRose.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = authError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ErrorRose,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = triggerGoogleSignIn,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("google_sign_in_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonPurple,
                                    contentColor = PureWhite
                                )
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = PureWhite,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = "Começar agora com Google",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = triggerGoogleSignIn,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("explore_services_cta"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f))
                            ) {
                                Text("Explorar serviços", color = ElectricCyan)
                            }
                        }
                    }
                }

                // Popular Categories
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Categorias populares",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite
                        )
                        Text(
                            text = "15 áreas profissionais para contratar ou oferecer seus serviços.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryGray
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(SkillUpCategories.all) { cat ->
                                NeonCard(
                                    modifier = Modifier.width(165.dp),
                                    onClick = triggerGoogleSignIn
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = cat.icon,
                                            contentDescription = cat.name,
                                            tint = ElectricCyan,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = PureWhite,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = cat.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SecondaryGray,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // How It Works
                item {
                    NeonCard {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Como funciona",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite
                            )
                            val steps = listOf(
                                "1. Crie seu perfil" to "Escolha atuar como prestador, contratante ou ambos em segundos.",
                                "2. Publique ou pesquise" to "Apresente seus serviços com preço em R$, prazo e portfólio real.",
                                "3. Negocie e acompanhe" to "Chat privado em tempo real e pedidos com status transparente.",
                                "4. Conclua e evolua no SkillScore" to "Receba avaliações verificadas e suba de Iniciante até Diamante."
                            )
                            steps.forEach { (title, desc) ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                        Text(desc, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                                    }
                                }
                            }
                        }
                    }
                }

                // Advantages + Become a Provider
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Por que escolher o SKILLUP",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeonCard(modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.VerifiedUser, null, tint = NeonPurple)
                                    Text("Reputação real", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                    Text("Avaliações liberadas somente após pedido concluído.", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                                }
                            }
                            NeonCard(modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Security, null, tint = ElectricCyan)
                                    Text("Proteção & LGPD", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                    Text("Dados isolados por conta e moderação dedicada.", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                                }
                            }
                        }
                        NeonCard(accentBorder = true) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(NeonPurple.copy(alpha = 0.22f), ElectricCyan.copy(alpha = 0.12f))
                                        )
                                    )
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Bolt, null, tint = ElectricCyan)
                                    Text("Transforme conhecimento em renda", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                                }
                                Text(
                                    "Publique seus serviços gratuitamente, construa seu portfólio e conquiste novos clientes no Brasil.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryGray
                                )
                                Button(
                                    onClick = triggerGoogleSignIn,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepBlack),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Tornar-se prestador", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Plans Comparison
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Planos SKILLUP", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                        PlanTier.entries.forEach { plan ->
                            NeonCard(accentBorder = plan == PlanTier.PREMIUM) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(plan.title, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                                        Text(
                                            text = if (plan.priceBrl == 0.0) "Grátis" else "${formatBrl(plan.priceBrl)}/mês",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (plan == PlanTier.PREMIUM) NeonPink else ElectricCyan
                                        )
                                    }
                                    plan.highlights.forEach { h ->
                                        Text("• $h", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                                    }
                                }
                            }
                        }
                    }
                }

                // FAQ
                item {
                    val faqs = listOf(
                        "Como começo a oferecer meus serviços?" to "Entre com sua conta Google, selecione seu perfil de prestador e publique seu primeiro serviço gratuitamente.",
                        "Posso atuar como prestador e contratante?" to "Sim! Durante o cadastro ou nas configurações você pode ativar os dois modos simultaneamente.",
                        "O que é o SkillScore?" to "É o índice transparente de confiabilidade (0 a 1000) baseado em avaliações reais, pontualidade, taxa de conclusão e portfólio. Não pode ser comprado.",
                        "Como funcionam as avaliações?" to "Somente contratantes que concluíram um pedido real podem avaliar o prestador em qualidade, comunicação, pontualidade e experiência geral."
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Perguntas frequentes", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                        faqs.forEachIndexed { index, (q, a) ->
                            val expanded = expandedFaqIndex == index
                            NeonCard(onClick = { expandedFaqIndex = if (expanded) null else index }) {
                                Column(Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(q, style = MaterialTheme.typography.titleSmall, color = PureWhite, modifier = Modifier.weight(1f))
                                        Icon(
                                            if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = ElectricCyan
                                        )
                                    }
                                    AnimatedVisibility(visible = expanded) {
                                        Text(
                                            text = a,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SecondaryGray,
                                            modifier = Modifier.padding(top = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer
                item {
                    NeonCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SkillUpLogo(fontSize = 20.sp)
                            Text(
                                "Suas habilidades têm valor. Transforme-as em oportunidades.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryGray
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LegalModalType.entries.forEach { modal ->
                                    TextButton(onClick = { activeLegalModal = modal }) {
                                        Text(modal.title, color = ElectricCyan, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            Text(
                                "© 2026 SKILLUP • Plataforma em Português (BRL)",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryGray
                            )
                        }
                    }
                }
            }
        }
    }

    activeLegalModal?.let { modal ->
        ModalBottomSheet(
            onDismissRequest = { activeLegalModal = null },
            containerColor = Graphite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(modal.title, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                Text(legalContentFor(modal), style = MaterialTheme.typography.bodyMedium, color = SecondaryGray)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

fun legalContentFor(type: String): String = when (type) {
    "sobre" -> legalContentFor(LegalModalType.ABOUT)
    "ajuda" -> legalContentFor(LegalModalType.HELP)
    "termos" -> legalContentFor(LegalModalType.TERMS)
    else -> legalContentFor(LegalModalType.PRIVACY)
}

private fun legalContentFor(modal: LegalModalType): String = when (modal) {
    LegalModalType.ABOUT ->
        "O SKILLUP é um marketplace profissional de habilidades e serviços que conecta talentos a oportunidades reais no Brasil. Nossa missão é valorizar o conhecimento técnico e criativo com transparência, segurança e reputação auditável (SkillScore)."
    LegalModalType.HELP ->
        "Precisa de suporte? Utilize a aba Pedidos para acompanhar prazos e entregas, ou abra o menu de denúncia dentro de qualquer serviço, perfil ou avaliação caso identifique comportamento inadequado."
    LegalModalType.TERMS ->
        "Ao utilizar o SKILLUP, você concorda em publicar apenas serviços legítimos, manter comunicação respeitosa, respeitar prazos acordados e não manipular avaliações ou pontuações. Contas que violarem as regras podem ser suspensas após análise."
    LegalModalType.PRIVACY ->
        "Seus dados pessoais privados (como e-mail e preferências) ficam isolados de perfis públicos em conformidade inicial com boas práticas da LGPD. Você pode ajustar preferências e gerenciar suas informações a qualquer momento em Configurações. Nota: recomenda-se revisão jurídica dedicada antes da operação comercial em larga escala."
    LegalModalType.COMMUNITY ->
        "Diretrizes da Comunidade: tolerância zero a fraudes, assédio, spam ou cobranças enganosas. Cancelamentos são permitidos antes do início da entrega pelo contratante ou por recusa do prestador."
}
