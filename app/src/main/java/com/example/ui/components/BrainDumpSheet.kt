package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.R
import com.example.data.BrainDumpPlan
import com.example.data.SuggestedTaskItem
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrainDumpSheet(
    isBusy: Boolean,
    errorMessage: String?,
    plan: BrainDumpPlan?,
    equippedAccessory: String,
    onDismiss: () -> Unit,
    onSubmitDump: (String) -> Unit,
    onStartStarterFocus: (SuggestedTaskItem) -> Unit,
    onAddPlanToPlanner: (BrainDumpPlan) -> Unit,
    onLogWaterCup: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dumpText by remember { mutableStateOf("") }
    var voiceUnavailableHint by remember { mutableStateOf<String?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty().trim()
            if (spoken.isNotEmpty()) {
                dumpText = if (dumpText.isBlank()) spoken else "$dumpText $spoken"
                voiceUnavailableHint = null
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MomoDynamicAvatar(
                    drawableRes = R.drawable.momo_cut_think_0,
                    accessoryRaw = equippedAccessory,
                    contentDescription = "Momo listening",
                    size = 64.dp,
                    actionClipOverride = if (plan != null) MomoActionClip.CELEBRATE else MomoActionClip.THINK,
                    motionState = if (isBusy) MomoMotionState.THINKING else MomoMotionState.CALM,
                    interactiveBounce = true,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Voice Brain Dump",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Spill everything out. Momo will shrink it to one calm 5-min step.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                OutlinedTextField(
                    value = dumpText,
                    onValueChange = { dumpText = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("brain_dump_input"),
                    placeholder = { Text("What feels noisy or heavy right now?") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(18.dp),
                )
                FilledTonalIconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Tell Momo what's on your mind...")
                        }
                        try {
                            speechLauncher.launch(intent)
                        } catch (_: Exception) {
                            voiceUnavailableHint = "Voice input isn't available on this device — you can type freely."
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("brain_dump_mic_button"),
                    shape = CircleShape,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mic,
                        contentDescription = "Speak brain dump",
                    )
                }
            }

            voiceUnavailableHint?.let { hint ->
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Button(
                onClick = { onSubmitDump(dumpText) },
                enabled = !isBusy && dumpText.trim().isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("brain_dump_submit_button"),
                shape = CircleShape,
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text("Turn into 1 tiny step")
                }
            }

            errorMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            plan?.let { p ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = p.calmingNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Starter step",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = p.starterStep.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = "${p.starterStep.durationMinutes} min",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        if (p.extraSteps.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                p.extraSteps.forEach { step ->
                                    Text(
                                        text = "• ${step.title} (${step.durationMinutes} min)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onStartStarterFocus(p.starterStep) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("brain_dump_start_focus"),
                                shape = CircleShape,
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(" Start ${p.starterStep.durationMinutes}m")
                            }
                            OutlinedButton(
                                onClick = { onAddPlanToPlanner(p) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("brain_dump_add_planner"),
                                shape = CircleShape,
                            ) {
                                Icon(Icons.Outlined.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(" Save")
                            }
                        }
                        if (p.suggestWaterCup) {
                            OutlinedButton(
                                onClick = onLogWaterCup,
                                modifier = Modifier.fillMaxWidth(),
                                shape = CircleShape,
                            ) {
                                Icon(Icons.Outlined.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(" Sip +1 cup first")
                            }
                        }
                    }
                }
            }
        }
    }
}
