package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.RoleMode
import com.example.data.model.SkillUpCategories
import com.example.ui.components.GradientButton
import com.example.ui.components.NeonCard
import com.example.ui.components.SkillUpLogo
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.Graphite
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.SubtleBorder
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    isSaving: Boolean,
    onSaveProfile: (
        fullName: String,
        username: String,
        roleMode: RoleMode,
        bio: String,
        location: String,
        skills: List<String>,
        categories: List<String>
    ) -> Unit
) {
    val authUser = Firebase.auth.currentUser
    var fullName by remember { mutableStateOf(authUser?.displayName.orEmpty()) }
    var username by remember {
        mutableStateOf(
            (authUser?.email?.substringBefore("@") ?: "talento")
                .lowercase()
                .replace(Regex("[^a-z0-9_.]"), "")
                .take(20)
        )
    }
    var selectedRole by remember { mutableStateOf(RoleMode.BOTH) }
    var bio by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var skillsInput by remember { mutableStateOf("") }
    var selectedCategories by remember { mutableStateOf(setOf<String>()) }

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
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SkillUpLogo()
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Configure seu perfil",
                        style = MaterialTheme.typography.displayMedium,
                        color = PureWhite
                    )
                    Text(
                        "Você pode atuar como prestador, contratante ou ambos, e alterar depois nas configurações.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryGray
                    )
                }

                item {
                    Text("Como deseja usar o SKILLUP?", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoleMode.entries.forEach { mode ->
                            val selected = selectedRole == mode
                            NeonCard(
                                accentBorder = selected,
                                modifier = Modifier.clickable { selectedRole = mode }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = mode.description,
                                        tint = if (selected) ElectricCyan else SecondaryGray
                                    )
                                    Text(mode.description, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                }
                            }
                        }
                    }
                }

                item {
                    NeonCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("Nome completo") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonPurple,
                                    unfocusedBorderColor = SubtleBorder,
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite
                                )
                            )
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it.lowercase().replace(Regex("[^a-z0-9_.]"), "") },
                                label = { Text("Nome de usuário exclusivo (@)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("onboarding_username_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonPurple,
                                    unfocusedBorderColor = SubtleBorder,
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite
                                )
                            )
                            OutlinedTextField(
                                value = location,
                                onValueChange = { location = it },
                                label = { Text("Cidade / Estado (opcional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonPurple,
                                    unfocusedBorderColor = SubtleBorder,
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite
                                )
                            )
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it },
                                label = { Text("Biografia profissional") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonPurple,
                                    unfocusedBorderColor = SubtleBorder,
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite
                                )
                            )
                            OutlinedTextField(
                                value = skillsInput,
                                onValueChange = { skillsInput = it },
                                label = { Text("Habilidades (separadas por vírgula)") },
                                placeholder = { Text("Ex: Figma, Kotlin, Edição de Vídeo") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonPurple,
                                    unfocusedBorderColor = SubtleBorder,
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite
                                )
                            )
                        }
                    }
                }

                item {
                    Text("Categorias de interesse ou atuação", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SkillUpCategories.all.forEach { cat ->
                            val isSelected = cat.id in selectedCategories
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedCategories = if (isSelected) selectedCategories - cat.id
                                    else (selectedCategories + cat.id).take(10).toSet()
                                },
                                label = { Text(cat.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Graphite,
                                    selectedContainerColor = NeonPurple.copy(alpha = 0.28f),
                                    labelColor = SecondaryGray,
                                    selectedLabelColor = PureWhite
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = SubtleBorder,
                                    selectedBorderColor = ElectricCyan
                                )
                            )
                        }
                    }
                }

                item {
                    GradientButton(
                        text = "Concluir cadastro",
                        isLoading = isSaving,
                        onClick = {
                            val skills = skillsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            onSaveProfile(
                                fullName,
                                username,
                                selectedRole,
                                bio,
                                location,
                                skills,
                                selectedCategories.toList()
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_submit_button")
                    )
                }
            }
        }
    }
}
