package com.pacelog.fitness.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.data.AccountEntity
import com.pacelog.fitness.domain.FitnessTools
import com.pacelog.fitness.ui.components.FitLogIcons
import com.pacelog.fitness.ui.components.GlassCard
import com.pacelog.fitness.ui.components.GlassHeroCard
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalGlassPalette

private enum class AuthScreenMode { WELCOME, SIGN_IN, CREATE_ACCOUNT }

private fun accountInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return if (parts.size >= 2) {
        "${parts[0].first()}${parts[1].first()}".uppercase()
    } else {
        name.trim().take(2).uppercase().ifEmpty { "SP" }
    }
}

@Composable
fun AuthAccountScreen(
    existingAccounts: List<AccountEntity>,
    isCloudSyncing: Boolean = false,
    onSignIn: (username: String, password: String, onError: (String) -> Unit) -> Unit,
    onCreateAccount: (username: String, displayName: String, password: String, onError: (String) -> Unit) -> Unit,
    onGmailSignIn: (onError: (String) -> Unit) -> Unit = {},
    onRestoreJson: (rawJson: String, onDone: (Result<String>) -> Unit) -> Unit = { _, _ -> }
) {
    val glass = LocalGlassPalette.current
    val context = LocalContext.current

    var mode by remember(existingAccounts.isEmpty()) {
        mutableStateOf(if (existingAccounts.isEmpty()) AuthScreenMode.WELCOME else AuthScreenMode.SIGN_IN)
    }
    var username by remember(existingAccounts) {
        mutableStateOf(existingAccounts.firstOrNull()?.username.orEmpty())
    }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showSignInPass by remember { mutableStateOf(false) }
    var showSignUpPass by remember { mutableStateOf(false) }
    var showConfirmPass by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }
    var isRestoringJson by remember { mutableStateOf(false) }

    val jsonPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        errorMsg = ""
        isRestoringJson = true
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
        }.getOrDefault("")
        if (raw.isBlank()) {
            isRestoringJson = false
            errorMsg = "Could not read the selected .json backup file."
            return@rememberLauncherForActivityResult
        }
        onRestoreJson(raw) { res ->
            isRestoringJson = false
            res.onFailure { err ->
                errorMsg = err.message ?: "Invalid StridePulse JSON backup."
            }
        }
    }

    val selectedAccount = remember(existingAccounts, username) {
        existingAccounts.find { it.username.equals(username.trim(), ignoreCase = true) }
    }

    val strength = remember(password) { FitnessTools.evaluatePasswordStrength(password) }
    val animatedStrength by animateFloatAsState(
        targetValue = strength.fraction,
        animationSpec = tween(durationMillis = 180),
        label = "password_strength_bar"
    )
    val strengthColor = when {
        strength.score <= 1 -> FitColors.RoseTest
        strength.score == 2 -> FitColors.AmberGym
        else -> FitColors.EmeraldHero
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "auth_hero") {
            GlassHeroCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x2EFFFFFF))
                            .border(1.2.dp, Color(0x66FFFFFF), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(30.dp)) {
                            val w = size.width
                            val h = size.height
                            val pulse = Path().apply {
                                moveTo(w * 0.08f, h * 0.56f)
                                lineTo(w * 0.30f, h * 0.56f)
                                lineTo(w * 0.44f, h * 0.18f)
                                lineTo(w * 0.58f, h * 0.84f)
                                lineTo(w * 0.72f, h * 0.44f)
                                lineTo(w * 0.92f, h * 0.44f)
                            }
                            drawPath(
                                path = pulse,
                                color = Color.White,
                                style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "StridePulse",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            "Synced with Gmail · Offline v4.00+ JSON ready",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE6FFFA)
                        )
                    }
                }
            }
        }

        item(key = "auth_pane") {
            AnimatedContent(
                targetState = mode,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(110)) },
                label = "auth_mode_transition"
            ) { activeMode ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.animateContentSize(animationSpec = tween(180))
                ) {
                    when (activeMode) {
                        AuthScreenMode.WELCOME -> {
                            GlassCard {
                                Text(
                                    "How would you like to start?",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    "Choose one option to launch StridePulse.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))

                                LaunchOptionRow(
                                    icon = Icons.Rounded.RocketLaunch,
                                    iconTint = FitColors.EmeraldHero,
                                    title = "Fresh start",
                                    subtitle = "Create a new athlete workspace from scratch.",
                                    busy = false,
                                    onClick = {
                                        errorMsg = ""
                                        mode = AuthScreenMode.CREATE_ACCOUNT
                                    }
                                )

                                LaunchOptionRow(
                                    icon = Icons.Rounded.CloudDone,
                                    iconTint = FitColors.CyanAccent,
                                    title = if (isCloudSyncing) "Connecting Gmail..." else "Log in with Gmail",
                                    subtitle = "Sync your existing account across phones & web.",
                                    busy = isCloudSyncing,
                                    onClick = {
                                        errorMsg = ""
                                        onGmailSignIn { err -> errorMsg = err }
                                    }
                                )

                                LaunchOptionRow(
                                    icon = Icons.Rounded.FileOpen,
                                    iconTint = FitColors.AmberGym,
                                    title = if (isRestoringJson) "Reading backup..." else "Restore using .json",
                                    subtitle = "Supports v4.00+, v5.x, and v6.00 JSON backups.",
                                    busy = isRestoringJson,
                                    onClick = {
                                        errorMsg = ""
                                        jsonPicker.launch(arrayOf("application/json", "*/*"))
                                    }
                                )

                                if (existingAccounts.isNotEmpty()) {
                                    TextButton(onClick = { errorMsg = ""; mode = AuthScreenMode.SIGN_IN }) {
                                        Text("Back to local accounts", fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                if (errorMsg.isNotEmpty()) {
                                    Text(
                                        errorMsg,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        AuthScreenMode.SIGN_IN -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { errorMsg = ""; mode = AuthScreenMode.WELCOME }) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back to options",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("Options", fontWeight = FontWeight.SemiBold)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = true,
                                        onClick = {},
                                        label = { Text("Sign In", maxLines = 1) }
                                    )
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            mode = AuthScreenMode.CREATE_ACCOUNT
                                            username = ""
                                            password = ""
                                            confirmPassword = ""
                                            errorMsg = ""
                                        },
                                        label = { Text("New", maxLines = 1) }
                                    )
                                }
                            }

                            if (existingAccounts.isNotEmpty()) {
                                GlassCard(contentPadding = 0.dp) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            "Accounts on Device",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                        )
                                        existingAccounts.forEachIndexed { idx, acc ->
                                            val isSelected = acc.username.equals(username.trim(), ignoreCase = true)
                                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(if (isSelected) glass.accentSoftBg else Color.Transparent)
                                                    .clickable {
                                                        username = acc.username
                                                        password = ""
                                                        errorMsg = ""
                                                    }
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) {
                                                                Brush.linearGradient(listOf(glass.accentColor, FitColors.BlueOutdoor))
                                                            } else {
                                                                Brush.linearGradient(listOf(glass.innerWellBg, glass.innerWellBg))
                                                            }
                                                        )
                                                        .border(
                                                            1.dp,
                                                            if (isSelected) Color(0x66FFFFFF) else MaterialTheme.colorScheme.outline,
                                                            CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = accountInitials(acc.displayName.ifBlank { acc.username }),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        acc.displayName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                        color = if (isSelected) glass.accentColor else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        "@${acc.username} · ${if (acc.passwordHash.isBlank()) "Quick unlock" else "Password protected"}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            GlassCard(accentBorder = glass.accentColor.copy(alpha = 0.45f)) {
                                Text("Sign In", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it; errorMsg = "" },
                                    label = { Text("Username") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (selectedAccount == null || selectedAccount.passwordHash.isNotBlank()) {
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it; errorMsg = "" },
                                        label = { Text("Password") },
                                        visualTransformation = if (showSignInPass) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        trailingIcon = {
                                            IconButton(onClick = { showSignInPass = !showSignInPass }) {
                                                Icon(
                                                    imageVector = if (showSignInPass) FitLogIcons.EyeOff else FitLogIcons.Eye,
                                                    contentDescription = if (showSignInPass) "Hide password" else "Show password"
                                                )
                                            }
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Text(
                                        "No password required for this profile. Tap below to unlock.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (errorMsg.isNotEmpty()) {
                                    Text(errorMsg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }

                                Button(
                                    onClick = { onSignIn(username.trim(), password) { err -> errorMsg = err } },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FitColors.EmeraldHero,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                                ) {
                                    Text("Unlock Account", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { errorMsg = ""; onGmailSignIn { err -> errorMsg = err } },
                                        enabled = !isCloudSyncing,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (isCloudSyncing) "Syncing..." else "Gmail Login", maxLines = 1, softWrap = false)
                                    }
                                    OutlinedButton(
                                        onClick = { errorMsg = ""; jsonPicker.launch(arrayOf("application/json", "*/*")) },
                                        enabled = !isRestoringJson,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Restore .json", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }

                        AuthScreenMode.CREATE_ACCOUNT -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { errorMsg = ""; mode = AuthScreenMode.WELCOME }) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back to options",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("Options", fontWeight = FontWeight.SemiBold)
                                }
                                if (existingAccounts.isNotEmpty()) {
                                    FilterChip(
                                        selected = false,
                                        onClick = { errorMsg = ""; mode = AuthScreenMode.SIGN_IN },
                                        label = { Text("Local Sign In", maxLines = 1) }
                                    )
                                }
                            }

                            GlassCard(accentBorder = glass.accentColor.copy(alpha = 0.45f)) {
                                Text(
                                    "Create Account",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Set up a local workspace. You can connect Gmail cloud sync anytime inside Profile → Account.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { displayName = it; errorMsg = "" },
                                    label = { Text("Full Name or Athlete Name") },
                                    placeholder = { Text("Sami") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it; errorMsg = "" },
                                    label = { Text("Username (letters, numbers, . _ -)") },
                                    placeholder = { Text("sami_runner") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it; errorMsg = "" },
                                        label = { Text("Password (min 4 characters)") },
                                        visualTransformation = if (showSignUpPass) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        trailingIcon = {
                                            IconButton(onClick = { showSignUpPass = !showSignUpPass }) {
                                                Icon(
                                                    imageVector = if (showSignUpPass) FitLogIcons.EyeOff else FitLogIcons.Eye,
                                                    contentDescription = if (showSignUpPass) "Hide password" else "Show password"
                                                )
                                            }
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(glass.innerWellBg)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(animatedStrength)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(strengthColor)
                                        )
                                    }
                                    if (password.isNotEmpty()) {
                                        Text(
                                            strength.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = strengthColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedTextField(
                                        value = confirmPassword,
                                        onValueChange = { confirmPassword = it; errorMsg = "" },
                                        label = { Text("Confirm Password") },
                                        visualTransformation = if (showConfirmPass) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        trailingIcon = {
                                            IconButton(onClick = { showConfirmPass = !showConfirmPass }) {
                                                Icon(
                                                    imageVector = if (showConfirmPass) FitLogIcons.EyeOff else FitLogIcons.Eye,
                                                    contentDescription = if (showConfirmPass) "Hide confirm password" else "Show confirm password"
                                                )
                                            }
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (confirmPassword.isNotEmpty()) {
                                        val matches = password == confirmPassword
                                        Text(
                                            if (matches) "Passwords match" else "Passwords do not match",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (matches) FitColors.EmeraldHero else FitColors.RoseTest,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                if (errorMsg.isNotEmpty()) {
                                    Text(errorMsg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }

                                Button(
                                    onClick = {
                                        if (password != confirmPassword) {
                                            errorMsg = "Passwords do not match."
                                            return@Button
                                        }
                                        onCreateAccount(
                                            username.trim(),
                                            displayName.trim().ifBlank { username.trim() },
                                            password
                                        ) { err -> errorMsg = err }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FitColors.EmeraldHero,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                                ) {
                                    Text("Create Account & Continue", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LaunchOptionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    busy: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = LocalGlassPalette.current.innerWellBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !busy, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        color = iconTint,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
