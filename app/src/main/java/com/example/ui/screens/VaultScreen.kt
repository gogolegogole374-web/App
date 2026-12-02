package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ConceptStatus
import com.example.model.ViralConcept
import com.example.ui.CreatorTab
import com.example.ui.CreatorViewModel
import com.example.ui.VaultUiState
import com.example.ui.components.ColorSwatchRow
import com.example.ui.components.CopyActionButton
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.SelectableChipStrip
import com.example.ui.components.ViralScoreBadge

@Composable
fun VaultScreen(
    viewModel: CreatorViewModel,
    modifier: Modifier = Modifier
) {
    val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var selectedConcept by remember { mutableStateOf<ViralConcept?>(null) }

    if (selectedConcept != null) {
        ConceptDetailDialog(
            concept = selectedConcept!!,
            onDismiss = { selectedConcept = null },
            onSaveChanges = { status, notes, hook, title ->
                viewModel.updateSavedConceptMeta(
                    conceptId = selectedConcept!!.id,
                    status = status,
                    notes = notes,
                    selectedHook = hook,
                    selectedTitle = title
                )
                selectedConcept = null
            },
            onDelete = {
                viewModel.deleteSavedConcept(selectedConcept!!.id)
                selectedConcept = null
            },
            onCopied = viewModel::notifyMessage
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Creator Vault",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Your cloud-synced pipeline of viral scripts, hooks, and thumbnail concepts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search topics, titles, or niches") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vault_search_input")
            )
        }

        item {
            val filterOptions = listOf("ALL") + ConceptStatus.entries.map { it.name }
            SelectableChipStrip(
                items = filterOptions,
                selected = statusFilter,
                onSelected = { statusFilter = it },
                testTagPrefix = "vault_status_filter"
            )
        }

        when (val state = vaultState) {
            is VaultUiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is VaultUiState.Error -> {
                item {
                    ErrorStateCard(message = state.message)
                }
            }

            is VaultUiState.Success -> {
                val filtered = state.concepts.filter { concept ->
                    val matchesStatus = statusFilter == "ALL" ||
                        concept.status.equals(statusFilter, ignoreCase = true)
                    val q = searchQuery.trim()
                    val matchesQuery = q.isEmpty() ||
                        concept.topic.contains(q, ignoreCase = true) ||
                        concept.selectedTitle.contains(q, ignoreCase = true) ||
                        concept.niche.contains(q, ignoreCase = true)
                    matchesStatus && matchesQuery
                }

                if (filtered.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderSpecial,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = if (state.concepts.isEmpty()) "No Saved Concepts Yet" else "No Matching Concepts",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = if (state.concepts.isEmpty()) {
                                        "Generate a Viral Concept Package in the Studio and tap Save Package to Vault."
                                    } else {
                                        "Try clearing your search or status filter."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (state.concepts.isEmpty()) {
                                    Button(
                                        onClick = { viewModel.selectTab(CreatorTab.STUDIO) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("empty_vault_go_studio")
                                    ) {
                                        Text("Open Concept Studio")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(filtered, key = { _, item -> item.id }) { index, concept ->
                        SavedConceptCard(
                            concept = concept,
                            index = index,
                            onClick = { selectedConcept = concept }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedConceptCard(
    concept: ViralConcept,
    index: Int,
    onClick: () -> Unit
) {
    val status = ConceptStatus.fromRaw(concept.status)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("vault_concept_card_$index"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = status.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "${concept.niche} • ${concept.platform}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = concept.selectedTitle.ifBlank { concept.topic },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (concept.selectedHook.isNotBlank()) {
                    Text(
                        text = "\"${concept.selectedHook}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            ViralScoreBadge(score = concept.viralScore.toInt(), size = 54.dp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConceptDetailDialog(
    concept: ViralConcept,
    onDismiss: () -> Unit,
    onSaveChanges: (ConceptStatus, String, String, String) -> Unit,
    onDelete: () -> Unit,
    onCopied: (String) -> Unit
) {
    var status by remember(concept.id) { mutableStateOf(ConceptStatus.fromRaw(concept.status)) }
    var notes by remember(concept.id) { mutableStateOf(concept.notes) }
    var selectedHook by remember(concept.id) { mutableStateOf(concept.selectedHook) }
    var selectedTitle by remember(concept.id) { mutableStateOf(concept.selectedTitle) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = concept.topic,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Vault"
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete concept",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Pipeline Stage", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConceptStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                            modifier = Modifier.testTag("detail_status_${st.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(1000) },
                    label = { Text("Creator Production Notes") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_notes_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Close")
                    }
                    Button(
                        onClick = { onSaveChanges(status, notes, selectedHook, selectedTitle) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("detail_save_button")
                    ) {
                        Text("Update Vault")
                    }
                }

                if (concept.hooks.isNotEmpty()) {
                    Text("Script Hooks", style = MaterialTheme.typography.titleLarge)
                    concept.hooks.forEachIndexed { idx, hook ->
                        HookIdeaCard(
                            hook = hook,
                            isSelected = selectedHook == hook.spokenLine,
                            onSelect = { selectedHook = hook.spokenLine },
                            onCopied = onCopied,
                            index = idx
                        )
                    }
                }

                if (concept.titles.isNotEmpty()) {
                    Text("Title Candidates", style = MaterialTheme.typography.titleLarge)
                    concept.titles.forEachIndexed { idx, titleIdea ->
                        TitleIdeaCard(
                            titleIdea = titleIdea,
                            isSelected = selectedTitle == titleIdea.title,
                            onSelect = { selectedTitle = titleIdea.title },
                            onCopied = onCopied,
                            index = idx
                        )
                    }
                }

                if (concept.thumbnailConcepts.isNotEmpty()) {
                    Text("Thumbnail Concepts", style = MaterialTheme.typography.titleLarge)
                    concept.thumbnailConcepts.forEach { thumb ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${thumb.conceptName} — \"${thumb.overlayText}\"",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(text = thumb.composition, style = MaterialTheme.typography.bodyMedium)
                                if (thumb.colorHexes.isNotEmpty()) {
                                    ColorSwatchRow(hexCodes = thumb.colorHexes)
                                }
                                Text(
                                    text = "Tip: ${thumb.eyeTrackTip}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (concept.scriptOutline.isNotBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Script Outline",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                CopyActionButton(
                                    textToCopy = concept.scriptOutline,
                                    label = "Script",
                                    onCopied = onCopied,
                                    testTag = "detail_copy_script"
                                )
                            }
                            Text(text = concept.scriptOutline, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
