package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.PasswordPromptState
import com.example.ui.formatBytes
import com.example.ui.icons.IosIcons
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun PasswordUnlockDialog(
    state: PasswordPromptState,
    onUnlock: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val dark = LocalIsDarkTheme.current
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var localEmptyError by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    val fileName = when (state) {
        is PasswordPromptState.ForUri -> state.meta.displayName
        is PasswordPromptState.ForZipEntry -> state.entry.name
    }
    val category = when (state) {
        is PasswordPromptState.ForUri -> state.meta.category
        is PasswordPromptState.ForZipEntry -> state.entry.category
    }
    val extension = when (state) {
        is PasswordPromptState.ForUri -> state.meta.extension
        is PasswordPromptState.ForZipEntry -> state.entry.name.substringAfterLast('.', "")
    }
    val sizeBytes = when (state) {
        is PasswordPromptState.ForUri -> state.meta.sizeBytes
        is PasswordPromptState.ForZipEntry -> state.entry.sizeBytes
    }
    val isUnlocking = when (state) {
        is PasswordPromptState.ForUri -> state.isUnlocking
        is PasswordPromptState.ForZipEntry -> state.isUnlocking
    }
    val errorMsg = when (state) {
        is PasswordPromptState.ForUri -> state.errorMessage
        is PasswordPromptState.ForZipEntry -> state.errorMessage
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    fun submit() {
        if (password.isEmpty()) {
            localEmptyError = true
            return
        }
        localEmptyError = false
        onUnlock(password)
    }

    Dialog(
        onDismissRequest = { if (!isUnlocking) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            shape = RoundedCornerShape(32.dp),
            elevated = true,
            elevation = 20.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_locked_vault)
                } else null

                AsyncImage(
                    model = R.drawable.img_locked_vault,
                    contentDescription = "Locked document illustration",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .aspectRatio(1f),
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.password_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    ExtensionPill(extension = extension, category = category)
                    Text(
                        text = fileName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (sizeBytes > 0L) {
                        Text(
                            text = "· ${formatBytes(sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.password_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(18.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        localEmptyError = false
                    },
                    label = { Text(stringResource(R.string.password_label)) },
                    singleLine = true,
                    enabled = !isUnlocking,
                    isError = localEmptyError || errorMsg != null,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("password_visibility_toggle"),
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) IosIcons.EyeSlash else IosIcons.Eye,
                                contentDescription = stringResource(
                                    if (passwordVisible) R.string.password_hide else R.string.password_show
                                ),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = if (dark) Color(0xFF2C2C2E) else Color.White.copy(alpha = 0.72f),
                        unfocusedContainerColor = if (dark) Color(0xFF2C2C2E) else Color.White.copy(alpha = 0.56f),
                        unfocusedBorderColor = if (dark) Color(0xFF3A3A3C) else Color.White.copy(alpha = 0.85f),
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("password_input_field"),
                )

                AnimatedVisibility(
                    visible = localEmptyError || errorMsg != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Text(
                        text = if (localEmptyError) stringResource(R.string.password_error_empty) else errorMsg.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, start = 4.dp),
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = IosIcons.ShieldCheck,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "100% offline · Unlocked in memory only",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isUnlocking,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("password_cancel_button"),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = { submit() },
                        enabled = !isUnlocking,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(50.dp)
                            .testTag("password_unlock_button"),
                    ) {
                        if (isUnlocking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.password_unlocking))
                        } else {
                            Icon(
                                imageVector = IosIcons.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_unlock))
                        }
                    }
                }
            }
        }
    }
}
