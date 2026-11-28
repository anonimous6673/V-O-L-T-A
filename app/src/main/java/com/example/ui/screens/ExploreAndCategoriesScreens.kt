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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppNotification
import com.example.data.model.FavoriteItem
import com.example.data.model.ServiceListing
import com.example.data.model.SkillUpCategories
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ErrorPanel
import com.example.ui.components.GradientButton
import com.example.ui.components.LoadingPanel
import com.example.ui.components.NeonCard
import com.example.ui.components.ProfessionalCard
import com.example.ui.components.ServiceCard
import com.example.ui.components.SkillUpLogo
import com.example.ui.state.MarketplaceFilters
import com.example.ui.state.ServiceSortOption
import com.example.ui.state.UiState
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.Graphite
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.SubtleBorder

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    filteredServicesState: UiState<List<ServiceListing>>,
    profilesState: UiState<List<UserProfile>>,
    favorites: List<FavoriteItem>,
    notifications: List<AppNotification>,
    filters: MarketplaceFilters,
    onSearchChange: (String) -> Unit,
    onCategoryFilterChange: (String?) -> Unit,
    onMaxDeliveryChange: (Int?) -> Unit,
    onSortChange: (ServiceSortOption) -> Unit,
    onClearFilters: () -> Unit,
    onToggleFavorite: (ServiceListing, Boolean) -> Unit,
    onServiceClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onProfessionalClick: (String) -> Unit,
    onPublishServiceClick: () -> Unit,
    onNotificationsClick: () -> Unit
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    val favIds = remember(favorites) { favorites.map { it.serviceId }.toSet() }
    val unreadNotifCount = remember(notifications) { notifications.count { !it.read } }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkillUpLogo()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onNotificationsClick,
                            modifier = Modifier.testTag("notifications_bell_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotifCount > 0) {
                                        Badge(containerColor = ElectricCyan, contentColor = DeepBlack) {
                                            Text("$unreadNotifCount")
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.Notifications,
                                    contentDescription = "Notificações",
                                    tint = PureWhite
                                )
                            }
                        }
                        IconButton(
                            onClick = onPublishServiceClick,
                            modifier = Modifier.testTag("quick_publish_service_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Publicar serviço", tint = ElectricCyan)
                        }
                    }
                }
            }

            // Search & Filter row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = filters.query,
                        onValueChange = onSearchChange,
                        placeholder = { Text("O que você está procurando?", color = SecondaryGray) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Buscar", tint = ElectricCyan) },
                        trailingIcon = {
                            if (filters.query.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Limpar busca", tint = SecondaryGray)
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("explore_search_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = SubtleBorder,
                            focusedContainerColor = Graphite,
                            unfocusedContainerColor = Graphite,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        )
                    )
                    Surface(
                        onClick = { showFilterSheet = true },
                        color = Graphite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (filters.maxDeliveryDays != null || filters.sortOption != ServiceSortOption.RECENT) ElectricCyan else SubtleBorder),
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("explore_filter_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Filtros e ordenação", tint = ElectricCyan)
                        }
                    }
                }
            }

            // Category quick chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = filters.categoryId == null,
                            onClick = { onCategoryFilterChange(null) },
                            label = { Text("Todas") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Graphite,
                                selectedContainerColor = NeonPurple.copy(alpha = 0.3f),
                                labelColor = SecondaryGray,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                    items(SkillUpCategories.all) { cat ->
                        val selected = filters.categoryId == cat.id
                        FilterChip(
                            selected = selected,
                            onClick = { onCategoryFilterChange(if (selected) null else cat.id) },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Graphite,
                                selectedContainerColor = NeonPurple.copy(alpha = 0.3f),
                                labelColor = SecondaryGray,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
            }

            // Services state
            when (filteredServicesState) {
                is UiState.Loading -> item { LoadingPanel("Buscando serviços disponíveis...") }
                is UiState.Error -> item { ErrorPanel(filteredServicesState.message) }
                is UiState.Success -> {
                    val allServices = filteredServicesState.data
                    val featured = allServices.filter { it.featured }
                    if (featured.isNotEmpty() && filters.query.isBlank() && filters.categoryId == null) {
                        item {
                            Text("Serviços em destaque", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                        }
                        items(featured, key = { "feat_${it.id}" }) { srv ->
                            ServiceCard(
                                service = srv,
                                isFavorite = srv.id in favIds,
                                onFavoriteClick = { onToggleFavorite(srv, srv.id in favIds) },
                                onClick = { onServiceClick(srv.id) }
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Serviços disponíveis (${allServices.size})",
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite
                            )
                            if (filters.query.isNotBlank() || filters.categoryId != null || filters.maxDeliveryDays != null) {
                                TextButton(onClick = onClearFilters) {
                                    Text("Limpar filtros", color = ElectricCyan)
                                }
                            }
                        }
                    }

                    if (allServices.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                title = "Nenhum serviço encontrado",
                                subtitle = "Ainda não há ofertas publicadas para este filtro. Que tal publicar o primeiro serviço agora?",
                                actionText = "Publicar serviço",
                                onAction = onPublishServiceClick
                            )
                        }
                    } else {
                        items(allServices, key = { it.id }) { srv ->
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

            // Recommended Professionals (from real active user profiles)
            item {
                Text("Profissionais no SKILLUP", style = MaterialTheme.typography.titleLarge, color = PureWhite)
            }
            when (profilesState) {
                is UiState.Loading -> item { LoadingPanel("Carregando profissionais...") }
                is UiState.Error -> item { ErrorPanel(profilesState.message) }
                is UiState.Success -> {
                    val providers = profilesState.data
                        .filter { it.roleMode != "CLIENT" }
                        .sortedByDescending { it.skillScore }
                        .take(8)
                    if (providers.isEmpty()) {
                        item {
                            NeonCard {
                                Text(
                                    "Os profissionais cadastrados aparecerão aqui conforme novos perfis forem criados.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryGray,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(providers, key = { "prof_${it.userId}" }) { profile ->
                            ProfessionalCard(
                                profile = profile,
                                onClick = { onProfessionalClick(profile.userId) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = Graphite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Ordenação e Filtros", style = MaterialTheme.typography.headlineMedium, color = PureWhite)

                Text("Ordenar por", style = MaterialTheme.typography.titleSmall, color = SecondaryGray)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ServiceSortOption.entries.forEach { opt ->
                        FilterChip(
                            selected = filters.sortOption == opt,
                            onClick = { onSortChange(opt) },
                            label = { Text(opt.label) }
                        )
                    }
                }

                Text("Prazo máximo de entrega", style = MaterialTheme.typography.titleSmall, color = SecondaryGray)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(null to "Qualquer prazo", 3 to "Até 3 dias", 7 to "Até 7 dias", 15 to "Até 15 dias", 30 to "Até 30 dias")
                        .forEach { (days, label) ->
                            FilterChip(
                                selected = filters.maxDeliveryDays == days,
                                onClick = { onMaxDeliveryChange(days) },
                                label = { Text(label) }
                            )
                        }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onClearFilters()
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Resetar", color = SecondaryGray)
                    }
                    GradientButton(
                        text = "Aplicar",
                        onClick = { showFilterSheet = false },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun CategoriesScreen(
    servicesState: UiState<List<ServiceListing>>,
    onCategorySelected: (String) -> Unit
) {
    val activeServices = (servicesState as? UiState.Success)?.data.orEmpty()
    val countsByCat = remember(activeServices) { activeServices.groupingBy { it.categoryId }.eachCount() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Categorias", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                Text(
                    "Explore as 15 áreas de atuação e especialidades do SKILLUP.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryGray
                )
            }
            items(SkillUpCategories.all, key = { it.id }) { cat ->
                val count = countsByCat[cat.id] ?: 0
                NeonCard(
                    modifier = Modifier.testTag("category_card_${cat.slug}"),
                    onClick = { onCategorySelected(cat.slug) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            color = NeonPurple.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = cat.name,
                                tint = ElectricCyan,
                                modifier = Modifier
                                    .padding(12.dp)
                                    .size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(cat.name, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(cat.description, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                            Text(
                                text = "Subcategorias: ${cat.subcategories.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonPurple
                            )
                        }
                        Surface(
                            color = Graphite,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryDetailScreen(
    slug: String,
    servicesState: UiState<List<ServiceListing>>,
    favorites: List<FavoriteItem>,
    onBack: () -> Unit,
    onToggleFavorite: (ServiceListing, Boolean) -> Unit,
    onServiceClick: (String) -> Unit,
    onPublishInCategory: () -> Unit
) {
    val category = remember(slug) { SkillUpCategories.bySlug(slug) }
    var selectedSubcategory by remember { mutableStateOf<String?>(null) }
    val favIds = remember(favorites) { favorites.map { it.serviceId }.toSet() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = PureWhite)
                    }
                    Icon(category.icon, contentDescription = null, tint = ElectricCyan)
                    Text(category.name, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                }
                Text(category.description, style = MaterialTheme.typography.bodyMedium, color = SecondaryGray)
            }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedSubcategory == null,
                        onClick = { selectedSubcategory = null },
                        label = { Text("Todas") }
                    )
                    category.subcategories.forEach { sub ->
                        FilterChip(
                            selected = selectedSubcategory == sub,
                            onClick = { selectedSubcategory = if (selectedSubcategory == sub) null else sub },
                            label = { Text(sub) }
                        )
                    }
                }
            }

            when (servicesState) {
                is UiState.Loading -> item { LoadingPanel() }
                is UiState.Error -> item { ErrorPanel(servicesState.message) }
                is UiState.Success -> {
                    val list = servicesState.data.filter { srv ->
                        srv.categoryId == category.id &&
                            (selectedSubcategory == null || srv.subcategory.equals(selectedSubcategory, ignoreCase = true))
                    }
                    if (list.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                title = "Sem serviços em ${category.name}",
                                subtitle = "Seja o primeiro profissional a publicar um serviço nesta categoria.",
                                actionText = "Publicar agora",
                                onAction = onPublishInCategory
                            )
                        }
                    } else {
                        items(list, key = { it.id }) { srv ->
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
        }
    }
}
