package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.ui.graphics.vector.ImageVector
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RoleMode(val label: String, val description: String) {
    PROVIDER("PROVIDER", "Quero oferecer serviços"),
    CLIENT("CLIENT", "Quero contratar serviços"),
    BOTH("BOTH", "Quero fazer os dois");

    companion object {
        fun fromRaw(raw: String?): RoleMode =
            entries.firstOrNull { it.name == raw } ?: BOTH
    }
}

enum class PlanTier(
    val title: String,
    val priceBrl: Double,
    val maxActiveServices: Int,
    val highlights: List<String>
) {
    FREE(
        title = "Plano Free",
        priceBrl = 0.0,
        maxActiveServices = 3,
        highlights = listOf(
            "Perfil profissional completo",
            "Até 3 serviços publicados simultaneamente",
            "Receba solicitações e chat integrado",
            "Sistema de reputação SkillScore"
        )
    ),
    PRO(
        title = "Plano Pro",
        priceBrl = 19.90,
        maxActiveServices = 12,
        highlights = listOf(
            "Até 12 serviços publicados simultaneamente",
            "Estatísticas adicionais de visualização e pedidos",
            "Personalização avançada de portfólio",
            "Ferramentas extras de produtividade"
        )
    ),
    PREMIUM(
        title = "Plano Premium",
        priceBrl = 39.90,
        maxActiveServices = 50,
        highlights = listOf(
            "Até 50 serviços publicados",
            "Maior visibilidade nos resultados de busca",
            "Estatísticas completas de desempenho",
            "Elegível para destaques patrocinados e suporte prioritário"
        )
    );

    companion object {
        fun fromRaw(raw: String?): PlanTier =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class BillingType(val label: String) {
    FIXED("Preço fixo"),
    HOURLY("Por hora"),
    PACKAGE("Pacote fechado");

    companion object {
        fun fromRaw(raw: String?): BillingType =
            entries.firstOrNull { it.name == raw } ?: FIXED
    }
}

enum class ServiceStatus(val label: String) {
    ACTIVE("Ativo"),
    PAUSED("Pausado"),
    REMOVED("Removido");

    companion object {
        fun fromRaw(raw: String?): ServiceStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class OrderStatus(val label: String) {
    PENDING("Aguardando resposta"),
    ACCEPTED("Aceito"),
    IN_PROGRESS("Em andamento"),
    AWAITING_APPROVAL("Aguardando aprovação"),
    COMPLETED("Concluído"),
    REJECTED("Recusado"),
    CANCELLED("Cancelado");

    fun isTerminal(): Boolean = this == COMPLETED || this == REJECTED || this == CANCELLED

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class SkillLevel(val label: String, val minScore: Int, val nextThreshold: Int?) {
    INICIANTE("Iniciante", 0, 250),
    BRONZE("Bronze", 250, 450),
    PRATA("Prata", 450, 650),
    OURO("Ouro", 650, 850),
    DIAMANTE("Diamante", 850, null);

    companion object {
        fun fromScore(score: Int): SkillLevel = when {
            score >= 850 -> DIAMANTE
            score >= 650 -> OURO
            score >= 450 -> PRATA
            score >= 250 -> BRONZE
            else -> INICIANTE
        }

        fun fromRaw(raw: String?): SkillLevel =
            entries.firstOrNull { it.name == raw } ?: INICIANTE
    }
}

enum class NotificationType(val label: String) {
    NEW_ORDER("Novo pedido"),
    ORDER_ACCEPTED("Pedido aceito"),
    ORDER_REJECTED("Pedido recusado"),
    NEW_MESSAGE("Nova mensagem"),
    ORDER_COMPLETED("Pedido concluído"),
    NEW_REVIEW("Nova avaliação"),
    SYSTEM("Atualização importante");

    companion object {
        fun fromRaw(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class ReportTargetType(val label: String) {
    USER("Usuário"),
    SERVICE("Serviço"),
    MESSAGE("Mensagem"),
    REVIEW("Avaliação");

    companion object {
        fun fromRaw(raw: String?): ReportTargetType =
            entries.firstOrNull { it.name == raw } ?: SERVICE
    }
}

enum class ReportCategory(val label: String) {
    SPAM("Spam ou propaganda enganosa"),
    FRAUD("Fraude ou golpe"),
    HARASSMENT("Assédio ou abuso"),
    INAPPROPRIATE("Conteúdo inadequado"),
    OTHER("Outro motivo");

    companion object {
        fun fromRaw(raw: String?): ReportCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class ReportStatus(val label: String) {
    PENDING("Pendente"),
    RESOLVED("Resolvida"),
    DISMISSED("Arquivada");

    companion object {
        fun fromRaw(raw: String?): ReportStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class SubscriptionStatus(val label: String) {
    ACTIVE("Ativa"),
    PENDING_PAYMENT_CONFIG("Pendente de configuração de pagamento"),
    CANCELLED("Cancelada");

    companion object {
        fun fromRaw(raw: String?): SubscriptionStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_PAYMENT_CONFIG
    }
}

data class ServiceCategory(
    val id: String,
    val slug: String,
    val name: String,
    val description: String,
    val icon: ImageVector,
    val subcategories: List<String>
)

object SkillUpCategories {
    val all: List<ServiceCategory> = listOf(
        ServiceCategory(
            id = "design_grafico",
            slug = "design-grafico",
            name = "Design gráfico",
            description = "Identidade visual, UI/UX, logotipos e peças para marcas.",
            icon = Icons.Rounded.Palette,
            subcategories = listOf("Identidade visual", "UI/UX Design", "Apresentações", "Material gráfico")
        ),
        ServiceCategory(
            id = "edicao_videos",
            slug = "edicao-de-videos",
            name = "Edição de vídeos",
            description = "Cortes dinâmicos, color grading, Reels, YouTube e institucionais.",
            icon = Icons.Rounded.MovieCreation,
            subcategories = listOf("YouTube & Cortes", "Reels & TikTok", "Vídeos institucionais", "Color Grading")
        ),
        ServiceCategory(
            id = "programacao",
            slug = "programacao",
            name = "Programação",
            description = "Apps mobile, APIs, automações, scripts e software sob medida.",
            icon = Icons.Rounded.Code,
            subcategories = listOf("Android & iOS", "APIs & Backend", "Automações", "Banco de dados")
        ),
        ServiceCategory(
            id = "desenvolvimento_sites",
            slug = "desenvolvimento-de-sites",
            name = "Desenvolvimento de sites",
            description = "Landing pages, e-commerce, sistemas web e otimização SEO.",
            icon = Icons.Rounded.Language,
            subcategories = listOf("Landing Pages", "E-commerce", "Sistemas Web", "Performance & SEO")
        ),
        ServiceCategory(
            id = "marketing_digital",
            slug = "marketing-digital",
            name = "Marketing digital",
            description = "Tráfego pago, funis de conversão, SEO e estratégia de crescimento.",
            icon = Icons.Rounded.Campaign,
            subcategories = listOf("Tráfego Pago", "SEO", "E-mail Marketing", "Lançamentos")
        ),
        ServiceCategory(
            id = "fotografia",
            slug = "fotografia",
            name = "Fotografia",
            description = "Ensaios, fotografia de produtos, eventos e tratamento profissional.",
            icon = Icons.Rounded.CameraAlt,
            subcategories = listOf("Produtos", "Retratos", "Eventos", "Tratamento de imagem")
        ),
        ServiceCategory(
            id = "musica_audio",
            slug = "musica-e-audio",
            name = "Música e áudio",
            description = "Mixagem, masterização, locução, trilhas sonoras e podcasts.",
            icon = Icons.Rounded.GraphicEq,
            subcategories = listOf("Mixagem e Master", "Locução", "Edição de Podcast", "Trilha Sonora")
        ),
        ServiceCategory(
            id = "escrita_traducao",
            slug = "escrita-e-traducao",
            name = "Escrita e tradução",
            description = "Copywriting, artigos, revisão técnica, roteiros e traduções.",
            icon = Icons.Rounded.EditNote,
            subcategories = listOf("Copywriting", "Tradução", "Roteiros", "Revisão e Edição")
        ),
        ServiceCategory(
            id = "consultoria",
            slug = "consultoria",
            name = "Consultoria",
            description = "Negócios, finanças, jurídico, carreira e estratégia empresarial.",
            icon = Icons.Rounded.AccountBalance,
            subcategories = listOf("Negócios & Estratégia", "Finanças", "Carreira", "Processos")
        ),
        ServiceCategory(
            id = "tecnologia",
            slug = "tecnologia",
            name = "Tecnologia",
            description = "Infraestrutura cloud, suporte técnico, cibersegurança e dados.",
            icon = Icons.Rounded.Memory,
            subcategories = listOf("Cloud & DevOps", "Cibersegurança", "Análise de Dados", "Suporte Técnico")
        ),
        ServiceCategory(
            id = "ilustracao",
            slug = "ilustracao",
            name = "Ilustração",
            description = "Arte digital, personagens, vetores, concept art e capas.",
            icon = Icons.Rounded.Brush,
            subcategories = listOf("Arte Digital", "Personagens", "Ilustração Vetorial", "Concept Art")
        ),
        ServiceCategory(
            id = "animacao",
            slug = "animacao",
            name = "Animação",
            description = "Motion graphics, animação 2D/3D, vinhetas e explicadores.",
            icon = Icons.Rounded.SlowMotionVideo,
            subcategories = listOf("Motion Graphics", "Animação 2D", "Animação 3D", "Vinhetas")
        ),
        ServiceCategory(
            id = "social_media",
            slug = "social-media",
            name = "Social media",
            description = "Gestão de redes sociais, calendário editorial e posicionamento.",
            icon = Icons.Rounded.Public,
            subcategories = listOf("Gestão de Instagram", "Calendário Editorial", "Conteúdo B2B", "Comunidade")
        ),
        ServiceCategory(
            id = "organizacao_produtividade",
            slug = "organizacao-e-produtividade",
            name = "Organização e produtividade",
            description = "Notion, planilhas avançadas, CRM e assistência virtual.",
            icon = Icons.Rounded.DashboardCustomize,
            subcategories = listOf("Templates Notion", "Planilhas & BI", "Assistência Virtual", "Gestão de Projetos")
        ),
        ServiceCategory(
            id = "outros_servicos",
            slug = "outros-servicos",
            name = "Outros serviços",
            description = "Habilidades especializadas e demandas personalizadas.",
            icon = Icons.Rounded.Workspaces,
            subcategories = listOf("Projetos sob demanda", "Aulas particulares", "Mentoria")
        )
    )

    fun byId(id: String): ServiceCategory =
        all.firstOrNull { it.id == id } ?: all.last()

    fun bySlug(slug: String): ServiceCategory =
        all.firstOrNull { it.slug == slug } ?: all.last()
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val bio: String? = null,
    val location: String? = null,
    val photoUrl: String? = null,
    val roleMode: String = RoleMode.BOTH.name,
    val skills: List<String> = emptyList(),
    val categories: List<String> = emptyList(),
    val verified: Boolean = false,
    val suspended: Boolean = false,
    val planTier: String = PlanTier.FREE.name,
    val skillScore: Long = 100L,
    val skillLevel: String = SkillLevel.INICIANTE.name,
    val ratingAvg: Double = 0.0,
    val ratingCount: Long = 0L,
    val completedOrdersCount: Long = 0L,
    val onTimeRate: Double = 100.0,
    val completionRate: Double = 100.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivateAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val notifyOrders: Boolean = true,
    val notifyMessages: Boolean = true,
    val notifyReviews: Boolean = true,
    val acceptedLgpd: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PortfolioItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String? = null,
    val categoryId: String = "outros_servicos",
    val imageUri: String? = null,
    val externalUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceListing(
    @DocumentId val id: String = "",
    val providerId: String = "",
    val providerName: String = "",
    val providerUsername: String = "",
    val providerPhotoUrl: String? = null,
    val title: String = "",
    val description: String = "",
    val categoryId: String = "outros_servicos",
    val subcategory: String? = null,
    val coverImageUri: String? = null,
    val galleryUris: List<String> = emptyList(),
    val priceBrl: Double = 0.0,
    val billingType: String = BillingType.FIXED.name,
    val deliveryDays: Long = 3L,
    val additionalInfo: String? = null,
    val tags: List<String> = emptyList(),
    val status: String = ServiceStatus.ACTIVE.name,
    val featured: Boolean = false,
    val viewCount: Long = 0L,
    val orderCount: Long = 0L,
    val ratingAvg: Double = 0.0,
    val ratingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val serviceId: String = "",
    val serviceTitle: String = "",
    val categoryId: String = "",
    val priceBrl: Double = 0.0,
    val providerName: String = "",
    val coverImageUri: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceOrder(
    @DocumentId val id: String = "",
    val serviceId: String = "",
    val serviceTitle: String = "",
    val categoryId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val providerId: String = "",
    val providerName: String = "",
    val participantIds: List<String> = emptyList(),
    val requirements: String = "",
    val desiredDeadlineDays: Long = 5L,
    val agreedPriceBrl: Double = 0.0,
    val status: String = OrderStatus.PENDING.name,
    val deliveryNote: String? = null,
    val reviewed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderHistoryEntry(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val participantIds: List<String> = emptyList(),
    val fromStatus: String = "",
    val toStatus: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val unreadBy: List<String> = emptyList(),
    val serviceId: String? = null,
    val serviceTitle: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    val attachmentUri: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceReview(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val serviceId: String = "",
    val providerId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val qualityRating: Long = 5L,
    val communicationRating: Long = 5L,
    val punctualityRating: Long = 5L,
    val overallRating: Long = 5L,
    val comment: String = "",
    val reported: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = NotificationType.SYSTEM.name,
    val title: String = "",
    val body: String = "",
    val targetId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = ReportTargetType.SERVICE.name,
    val targetId: String = "",
    val category: String = ReportCategory.OTHER.name,
    val description: String = "",
    val status: String = ReportStatus.PENDING.name,
    val resolutionNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planTier: String = PlanTier.FREE.name,
    val status: String = SubscriptionStatus.ACTIVE.name,
    val priceBrl: Double = 0.0,
    val paymentProvider: String = "Não configurado",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "",
    val publicConfig: Boolean = true,
    val paymentGatewayConfigured: Boolean = false,
    val paymentProviderName: String = "Mercado Pago / Asaas (Pendente)",
    val featuredServicesEnabled: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
