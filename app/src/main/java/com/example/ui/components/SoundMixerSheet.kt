package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.AmbientSound
import com.example.core.SoundRecipe

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundMixerSheet(
    activeLayers: Map<String, Float>,
    customRecipes: List<SoundRecipe>,
    isAmbientEnabled: Boolean,
    errorMessage: String?,
    onToggleLayer: (AmbientSound) -> Unit,
    onLayerVolumeChange: (AmbientSound, Float) -> Unit,
    onApplyRecipe: (SoundRecipe) -> Unit,
    onSaveCustomRecipe: (String) -> Unit,
    onDeleteCustomRecipe: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var recipeName by remember { mutableStateOf("") }
    var showSaveInput by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = "Sound Mixer",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Blend up to ${SoundRecipe.MAX_LAYERS} recordings (${activeLayers.size}/${SoundRecipe.MAX_LAYERS} active)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = { showSaveInput = !showSaveInput },
                    modifier = Modifier.testTag("mixer_save_toggle"),
                ) {
                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = "Save current mix")
                }
            }

            if (showSaveInput) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = recipeName,
                        onValueChange = { recipeName = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mixer_recipe_name_input"),
                        placeholder = { Text("Recipe name (e.g. Late Study)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                    )
                    Button(
                        onClick = {
                            if (recipeName.trim().isNotEmpty() && activeLayers.isNotEmpty()) {
                                onSaveCustomRecipe(recipeName.trim())
                                recipeName = ""
                                showSaveInput = false
                            }
                        },
                        enabled = recipeName.trim().isNotEmpty() && activeLayers.isNotEmpty(),
                        shape = CircleShape,
                    ) {
                        Text("Save")
                    }
                }
            }

            // Preset + Saved Recipes row
            val allRecipes = remember(customRecipes) { SoundRecipe.builtInPresets + customRecipes }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 4.dp),
            ) {
                items(allRecipes, key = { it.id }) { recipe ->
                    FilterChip(
                        selected = activeLayers.keys == recipe.layers.keys,
                        onClick = { onApplyRecipe(recipe) },
                        label = { Text(recipe.name) },
                        trailingIcon = if (!recipe.isBuiltIn) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete recipe",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onDeleteCustomRecipe(recipe.id) },
                                )
                            }
                        } else null,
                        modifier = Modifier.testTag("recipe_${recipe.id}"),
                    )
                }
            }

            if (!isAmbientEnabled) {
                Text(
                    text = "Ambient audio is muted right now — turn it on in Focus to hear your mix.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            // Active Layer sliders
            if (activeLayers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    activeLayers.entries.forEach { (id, vol) ->
                        val sound = AmbientSound.fromLabel(id)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = sound.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${(vol * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        IconButton(
                                            onClick = { onToggleLayer(sound) },
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Remove ${sound.label}",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                                Slider(
                                    value = vol,
                                    onValueChange = { onLayerVolumeChange(sound, it) },
                                    valueRange = 0.05f..1f,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Tap sounds to add or remove",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(AmbientSound.entries, key = { it.id }) { sound ->
                    val selected = sound.id in activeLayers.keys
                    val canAdd = selected || activeLayers.size < SoundRecipe.MAX_LAYERS
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = canAdd) { onToggleLayer(sound) }
                            .testTag("mixer_track_${sound.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sound.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (canAdd) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${sound.category} · ${sound.subtitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
