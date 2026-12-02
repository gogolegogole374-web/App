package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.CreatorPresets
import com.example.ui.AiUiState
import com.example.ui.CreatorViewModel
import com.example.ui.components.AiThinkingBanner
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.SelectableChipStrip
import com.example.ui.components.ViralScoreBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HookDoctorScreen(
    viewModel: CreatorViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val draftHook by viewModel.doctorHook.collectAsStateWithLifecycle()
    val draftTitle by viewModel.doctorTitle.collectAsStateWithLifecycle()
    val niche by viewModel.doctorNiche.collectAsStateWithLifecycle()
    val platform by viewModel.doctorPlatform.collectAsStateWithLifecycle()
    val thumbnailBitmap by viewModel.doctorThumbnail.collectAsStateWithLifecycle()
    val doctorState by viewModel.doctorState.collectAsStateWithLifecycle()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            val source = ImageDecoder.createSource(context.contentResolver, uri)
                            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                                decoder.isMutableRequired = false
                            }
                        } else {
                            context.contentResolver.openInputStream(uri)?.use { stream ->
                                BitmapFactory.decodeStream(stream)
                            }
                        }
                    }.getOrNull()
                }
                if (decoded != null) {
                    viewModel.setDoctorThumbnail(decoded)
                } else {
                    viewModel.notifyMessage("Unable to load selected image.")
                }
            }
        }
    }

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
                    text = "Hook & Title Doctor",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Stress-test your draft title, opening 3-second hook, or thumbnail image before hitting publish.",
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
                    Text("Niche", style = MaterialTheme.typography.labelLarge)
                    SelectableChipStrip(
                        items = CreatorPresets.niches,
                        selected = niche,
                        onSelected = viewModel::updateDoctorNiche,
                        testTagPrefix = "doctor_niche_chip"
                    )

                    Text("Platform", style = MaterialTheme.typography.labelLarge)
                    SelectableChipStrip(
                        items = CreatorPresets.platforms,
                        selected = platform,
                        onSelected = viewModel::updateDoctorPlatform,
                        testTagPrefix = "doctor_platform_chip"
                    )

                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = viewModel::updateDoctorTitle,
                        label = { Text("Draft Video Title") },
                        placeholder = { Text("e.g. How I Built an App in 24 Hours") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("doctor_title_input")
                    )

                    OutlinedTextField(
                        value = draftHook,
                        onValueChange = viewModel::updateDoctorHook,
                        label = { Text("Draft Opening Hook (0–5 seconds)") },
                        placeholder = { Text("e.g. Hey guys, today I want to show you...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("doctor_hook_input")
                    )

                    if (thumbnailBitmap != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Attached Draft Thumbnail",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                IconButton(
                                    onClick = { viewModel.setDoctorThumbnail(null) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("remove_doctor_thumbnail")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove attached thumbnail"
                                    )
                                }
                            }
                            Image(
                                bitmap = thumbnailBitmap!!.asImageBitmap(),
                                contentDescription = "Selected draft thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(MaterialTheme.shapes.medium)
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("pick_doctor_thumbnail_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(8.dp))
                            Text("Attach Draft Thumbnail for Multimodal Critique")
                        }
                    }

                    Button(
                        onClick = viewModel::runDoctorAudit,
                        enabled = doctorState !is AiUiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("run_doctor_audit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MedicalServices,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = if (doctorState is AiUiState.Loading) "Diagnosing Draft..." else "Run Viral Audit",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        when (val state = doctorState) {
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
                                imageVector = Icons.Rounded.MedicalServices,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text("Pre-Publish Diagnostics", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Paste an existing title, intro line, or attach a thumbnail mockup. Gemini will pinpoint drop-off risks and rewrite stronger alternatives.",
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
                        title = "Diagnosing Retention & CTR",
                        subtitle = "Evaluating curiosity gap, pacing friction, and visual hierarchy..."
                    )
                }
            }

            is AiUiState.Error -> {
                item {
                    ErrorStateCard(
                        message = state.message,
                        onRetry = viewModel::runDoctorAudit
                    )
                }
            }

            is AiUiState.Success -> {
                val audit = state.data
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ViralScoreBadge(
                                score = audit.readinessScore,
                                label = "READY",
                                size = 64.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Diagnostic Verdict",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = audit.verdict,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "What's Working",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            audit.strengths.forEach { item ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircleOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(text = item, style = MaterialTheme.typography.bodyMedium)
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Drop-Off & CTR Risks",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            audit.risks.forEach { item ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(text = item, style = MaterialTheme.typography.bodyMedium)
                                }
                            }

                            if (audit.thumbnailAdvice.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Thumbnail Upgrade Tip",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = audit.thumbnailAdvice,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (audit.upgradedHooks.isNotEmpty()) {
                    item {
                        Text(
                            text = "Upgraded Script Hooks",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    items(audit.upgradedHooks.size) { index ->
                        val hook = audit.upgradedHooks[index]
                        HookIdeaCard(
                            hook = hook,
                            isSelected = false,
                            onSelect = {},
                            onCopied = viewModel::notifyMessage,
                            index = index
                        )
                    }
                }

                if (audit.upgradedTitles.isNotEmpty()) {
                    item {
                        Text(
                            text = "Upgraded Viral Titles",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    items(audit.upgradedTitles.size) { index ->
                        val titleIdea = audit.upgradedTitles[index]
                        TitleIdeaCard(
                            titleIdea = titleIdea,
                            isSelected = false,
                            onSelect = {},
                            onCopied = viewModel::notifyMessage,
                            index = index
                        )
                    }
                }
            }
        }
    }
}
