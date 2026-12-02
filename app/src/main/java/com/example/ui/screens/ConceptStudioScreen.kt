package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.CreatorPresets
import com.example.model.HookIdea
import com.example.model.ThumbnailConcept
import com.example.model.TitleIdea
import com.example.model.ViralConcept
import com.example.ui.AiUiState
import com.example.ui.CreatorViewModel
import com.example.ui.ThumbnailGenState
import com.example.ui.components.AiThinkingBanner
import com.example.ui.components.ColorSwatchRow
import com.example.ui.components.CopyActionButton
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.SelectableChipStrip
import com.example.ui.components.ViralScoreBadge

@Composable
fun ConceptStudioScreen(
    viewModel: CreatorViewModel,
    modifier: Modifier = Modifier
) {
    val topic by viewModel.studioTopic.collectAsStateWithLifecycle()
    val niche by viewModel.studioNiche.collectAsStateWithLifecycle()
    val platform by viewModel.studioPlatform.collectAsStateWithLifecycle()
    val tone by viewModel.studioTone.collectAsStateWithLifecycle()
    val audience by viewModel.studioAudience.collectAsStateWithLifecycle()
    val conceptState by viewModel.conceptState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSavingConcept.collectAsStateWithLifecycle()
    val isSaved by viewModel.conceptSaved.collectAsStateWithLifecycle()
    val thumbnailPreviews by viewModel.thumbnailPreviews.collectAsStateWithLifecycle()

    var selectedOutputSection by rememberSaveable { mutableIntStateOf(0) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Viral Concept Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Generate 3-second hooks, CTR titles, script beats, and AI thumbnail concepts in one workflow.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = viewModel::updateStudioTopic,
                        label = { Text("Video topic or rough idea") },
                        placeholder = { Text("e.g. Why solo creators burn out and how to automate editing") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_topic_input")
                    )

                    Text("Niche", style = MaterialTheme.typography.labelLarge)
                    SelectableChipStrip(
                        items = CreatorPresets.niches,
                        selected = niche,
                        onSelected = viewModel::updateStudioNiche,
                        testTagPrefix = "studio_niche_chip"
                    )

                    Text("Platform", style = MaterialTheme.typography.labelLarge)
                    SelectableChipStrip(
                        items = CreatorPresets.platforms,
                        selected = platform,
                        onSelected = viewModel::updateStudioPlatform,
                        testTagPrefix = "studio_platform_chip"
                    )

                    Text("Tone & Pacing", style = MaterialTheme.typography.labelLarge)
                    SelectableChipStrip(
                        items = CreatorPresets.tones,
                        selected = tone,
                        onSelected = viewModel::updateStudioTone,
                        testTagPrefix = "studio_tone_chip"
                    )

                    OutlinedTextField(
                        value = audience,
                        onValueChange = viewModel::updateStudioAudience,
                        label = { Text("Audience / angle notes (optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_audience_input")
                    )

                    Button(
                        onClick = viewModel::generateViralConcept,
                        enabled = conceptState !is AiUiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("generate_concept_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = if (conceptState is AiUiState.Loading) "Crafting Package..." else "Generate Viral Package",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        when (val state = conceptState) {
            is AiUiState.Idle -> {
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
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MovieCreation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text("Your Production Suite Awaits", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Enter any video idea above to generate 5 scroll-stopping hooks, 5 viral titles, a 3-act script outline, and 3 visual thumbnail concepts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            is AiUiState.Loading -> {
                item {
                    AiThinkingBanner(
                        title = "Synthesizing Viral Package",
                        subtitle = "Writing 3-second hooks, optimizing CTR titles, and designing thumbnail compositions..."
                    )
                }
            }

            is AiUiState.Error -> {
                item {
                    ErrorStateCard(
                        message = state.message,
                        onRetry = viewModel::generateViralConcept
                    )
                }
            }

            is AiUiState.Success -> {
                val pkg = state.data
                item {
                    PackageHeaderCard(
                        pkg = pkg,
                        isSaving = isSaving,
                        isSaved = isSaved,
                        onSave = viewModel::saveCurrentConceptToVault
                    )
                }

                item {
                    val tabs = listOf(
                        "Hooks (${pkg.hooks.size})",
                        "Titles (${pkg.titles.size})",
                        "Thumbnails (${pkg.thumbnailConcepts.size})",
                        "Script"
                    )
                    TabRow(
                        selectedTabIndex = selectedOutputSection,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.clip(MaterialTheme.shapes.medium)
                    ) {
                        tabs.forEachIndexed { idx, title ->
                            Tab(
                                selected = selectedOutputSection == idx,
                                onClick = { selectedOutputSection = idx },
                                text = {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag("studio_output_tab_$idx")
                            )
                        }
                    }
                }

                when (selectedOutputSection) {
                    0 -> {
                        items(pkg.hooks.size) { index ->
                            val hook = pkg.hooks[index]
                            HookIdeaCard(
                                hook = hook,
                                isSelected = pkg.selectedHook == hook.spokenLine,
                                onSelect = { viewModel.selectPrimaryHook(hook.spokenLine) },
                                onCopied = viewModel::notifyMessage,
                                index = index
                            )
                        }
                    }

                    1 -> {
                        items(pkg.titles.size) { index ->
                            val titleIdea = pkg.titles[index]
                            TitleIdeaCard(
                                titleIdea = titleIdea,
                                isSelected = pkg.selectedTitle == titleIdea.title,
                                onSelect = { viewModel.selectPrimaryTitle(titleIdea.title) },
                                onCopied = viewModel::notifyMessage,
                                index = index
                            )
                        }
                    }

                    2 -> {
                        items(pkg.thumbnailConcepts.size) { index ->
                            val thumb = pkg.thumbnailConcepts[index]
                            ThumbnailConceptCard(
                                concept = thumb,
                                previewState = thumbnailPreviews[index] ?: ThumbnailGenState.Idle,
                                onGeneratePreview = { viewModel.generateThumbnailPreview(index, thumb) },
                                index = index
                            )
                        }
                    }

                    3 -> {
                        item {
                            ScriptOutlineCard(
                                outline = pkg.scriptOutline,
                                onCopied = viewModel::notifyMessage
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PackageHeaderCard(
    pkg: ViralConcept,
    isSaving: Boolean,
    isSaved: Boolean,
    onSave: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${pkg.niche} • ${pkg.platform} • ${pkg.tone}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = pkg.topic,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(Modifier.size(12.dp))
                ViralScoreBadge(score = pkg.viralScore.toInt())
            }

            FilledTonalButton(
                onClick = onSave,
                enabled = !isSaving && !isSaved,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("save_concept_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.Bookmark,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.size(8.dp))
                Text(if (isSaved) "Saved to Creator Vault" else "Save Package to Vault")
            }
        }
    }
}

@Composable
fun HookIdeaCard(
    hook: HookIdea,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onCopied: (String) -> Unit,
    index: Int
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${hook.category} • ${hook.retentionScore}% Hold",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CopyActionButton(
                        textToCopy = "${hook.spokenLine}\n[Visual: ${hook.visualCue}]",
                        label = "Hook",
                        onCopied = onCopied,
                        testTag = "copy_hook_$index"
                    )
                    IconButton(
                        onClick = onSelect,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("select_hook_$index")
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Select primary hook",
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = "\"${hook.spokenLine}\"",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "0–3s Visual Cue: ${hook.visualCue}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun TitleIdeaCard(
    titleIdea: TitleIdea,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onCopied: (String) -> Unit,
    index: Int
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Title,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = titleIdea.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "${titleIdea.ctrTrigger} • ${titleIdea.predictedCtr}% CTR Strength",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            CopyActionButton(
                textToCopy = titleIdea.title,
                label = "Title",
                onCopied = onCopied,
                testTag = "copy_title_$index"
            )
            IconButton(
                onClick = onSelect,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("select_title_$index")
            ) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = "Select primary title",
                    tint = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ThumbnailConceptCard(
    concept: ThumbnailConcept,
    previewState: ThumbnailGenState,
    onGeneratePreview: () -> Unit,
    index: Int
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = concept.conceptName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = concept.overlayText.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = concept.composition,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (concept.colorHexes.isNotEmpty()) {
                ColorSwatchRow(hexCodes = concept.colorHexes)
            }

            Text(
                text = "Eye-Track Tip: ${concept.eyeTrackTip}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            when (previewState) {
                is ThumbnailGenState.Idle -> {
                    FilledTonalButton(
                        onClick = onGeneratePreview,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("generate_thumb_preview_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(8.dp))
                        Text("Generate AI Thumbnail Preview (16:9)")
                    }
                }

                is ThumbnailGenState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(MaterialTheme.shapes.medium),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Synthesizing 16:9 concept (30–60s)...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is ThumbnailGenState.Success -> {
                    Image(
                        bitmap = previewState.bitmap.asImageBitmap(),
                        contentDescription = "AI generated thumbnail preview for ${concept.conceptName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(MaterialTheme.shapes.medium)
                    )
                }

                is ThumbnailGenState.Error -> {
                    ErrorStateCard(
                        message = previewState.message,
                        onRetry = onGeneratePreview
                    )
                }
            }
        }
    }
}

@Composable
private fun ScriptOutlineCard(
    outline: String,
    onCopied: (String) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "3-Act Retention Script Blueprint",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                CopyActionButton(
                    textToCopy = outline,
                    label = "Script Outline",
                    onCopied = onCopied,
                    testTag = "copy_script_outline"
                )
            }
            Text(
                text = outline,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
