package com.cinemahub.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemahub.app.player.DvrRecorder
import com.cinemahub.app.player.DvrRecording
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.theme.ErrorColor
import com.cinemahub.app.ui.theme.PrimaryRed
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date

enum class ParentalPinDialogMode {
    SET_NEW,
    CHANGE_VERIFY_CURRENT,
    CHANGE_ENTER_NEW,
    VERIFY_DISABLE_FAMILY,
    VERIFY_REMOVE_PIN
}

@Composable
fun ParentalPinDialog(
    initialMode: ParentalPinDialogMode,
    onVerifyPin: suspend (String) -> Boolean,
    onSaveNewPin: (String) -> Unit,
    onVerifiedDisableFamily: () -> Unit,
    onVerifiedRemovePin: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var pinInput by remember(mode) { mutableStateOf("") }
    var confirmPinInput by remember(mode) { mutableStateOf("") }
    var errorText by remember(mode) { mutableStateOf<String?>(null) }

    val isCreateOrSetMode = mode == ParentalPinDialogMode.SET_NEW ||
        mode == ParentalPinDialogMode.CHANGE_ENTER_NEW

    val titleText = when (mode) {
        ParentalPinDialogMode.SET_NEW -> strings.pinDialogSetTitle
        ParentalPinDialogMode.CHANGE_VERIFY_CURRENT -> strings.pinDialogVerifyChangeTitle
        ParentalPinDialogMode.CHANGE_ENTER_NEW -> strings.pinDialogChangeTitle
        ParentalPinDialogMode.VERIFY_DISABLE_FAMILY -> strings.pinDialogVerifyDisableTitle
        ParentalPinDialogMode.VERIFY_REMOVE_PIN -> strings.pinDialogVerifyRemoveTitle
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = PrimaryRed
            )
        },
        title = {
            Text(
                text = titleText,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        val digits = raw.filter(Char::isDigit).take(4)
                        pinInput = digits
                        errorText = null
                    },
                    label = { Text(strings.pinDialogInputLabel) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryRed,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        cursorColor = PrimaryRed
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parental_pin_input")
                )

                if (isCreateOrSetMode) {
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { raw ->
                            val digits = raw.filter(Char::isDigit).take(4)
                            confirmPinInput = digits
                            errorText = null
                        },
                        label = { Text(strings.pinDialogConfirmLabel) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryRed,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            cursorColor = PrimaryRed
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parental_pin_confirm_input")
                    )
                }

                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText.orEmpty(),
                        color = ErrorColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pinInput.length != 4) {
                        errorText = strings.pinDialogErrorLength
                        return@Button
                    }
                    if (isCreateOrSetMode) {
                        if (pinInput != confirmPinInput) {
                            errorText = strings.pinDialogErrorMismatch
                            return@Button
                        }
                        onSaveNewPin(pinInput)
                        onDismiss()
                    } else {
                        scope.launch {
                            val ok = onVerifyPin(pinInput)
                            if (!ok) {
                                errorText = strings.pinDialogErrorIncorrect
                            } else {
                                when (mode) {
                                    ParentalPinDialogMode.CHANGE_VERIFY_CURRENT -> {
                                        mode = ParentalPinDialogMode.CHANGE_ENTER_NEW
                                    }
                                    ParentalPinDialogMode.VERIFY_DISABLE_FAMILY -> {
                                        onVerifiedDisableFamily()
                                        onDismiss()
                                    }
                                    ParentalPinDialogMode.VERIFY_REMOVE_PIN -> {
                                        onVerifiedRemovePin()
                                        onDismiss()
                                    }
                                    else -> onDismiss()
                                }
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("parental_pin_confirm_button")
            ) {
                Text(strings.confirm, color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("parental_pin_cancel_button")
            ) {
                Text(strings.cancel, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun SettingsConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    confirmTestTag: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Text(
                text = body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(confirmTestTag)
            ) {
                Text(confirmLabel, color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(strings.cancel, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun SettingsDvrManagerDialog(
    recordings: List<DvrRecording>,
    onDeleteRecording: (File) -> Unit,
    onRequestDeleteAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val dateFormatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = strings.playerDvrRecordingsTitle,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            if (recordings.isEmpty()) {
                Text(
                    text = strings.playerDvrEmpty,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(recordings, key = { it.file.absolutePath }) { item ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VideoFile,
                                    contentDescription = null,
                                    tint = PrimaryRed,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${DvrRecorder.formatBytes(item.sizeBytes)} • ${dateFormatter.format(Date(item.createdAtMs))}",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteRecording(item.file) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_dvr_delete_item_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = strings.playerDvrDeleteLabel,
                                        tint = ErrorColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_dvr_close_button")
            ) {
                Text(strings.close, color = PrimaryRed, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            if (recordings.isNotEmpty()) {
                TextButton(
                    onClick = onRequestDeleteAll,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_dvr_delete_all_button")
                ) {
                    Text(strings.settingsClearAllDvrButton, color = ErrorColor, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    )
}
