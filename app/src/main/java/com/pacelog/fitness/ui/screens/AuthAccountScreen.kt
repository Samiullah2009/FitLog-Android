package com.pacelog.fitness.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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

private enum class AuthTab { SIGN_IN, CREATE_ACCOUNT }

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
    onSignIn: (username: String, password: String, onError: (String) -> Unit) -> Unit,
    onCreateAccount: (username: String, displayName: String, password: String, onError: (String) -> Unit) -> Unit
) {
    val glass = LocalGlassPalette.current
    var activeTab by remember(existingAccounts.isEmpty()) {
        mutableStateOf(if (existingAccounts.isEmpty()) AuthTab.CREATE_ACCOUNT else AuthTab.SIGN_IN)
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
                            "StridePulse Vault",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            "Multi-profile fitness vault · PBKDF2-SHA256 encrypted locally",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE6FFFA)
                        )
                    }
                }
            }
        }

        if (existingAccounts.isNotEmpty()) {
            item(key = "tab_row") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = activeTab == AuthTab.SIGN_IN,
                        onClick = {
                            activeTab = AuthTab.SIGN_IN
                            password = ""
                            errorMsg = ""
                        },
                        label = { Text("Sign In", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = activeTab == AuthTab.CREATE_ACCOUNT,
                        onClick = {
                            activeTab = AuthTab.CREATE_ACCOUNT
                            username = ""
                            password = ""
                            confirmPassword = ""
                            errorMsg = ""
                        },
                        label = { Text("Create Account", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item(key = "auth_pane") {
            AnimatedContent(
                targetState = activeTab == AuthTab.SIGN_IN && existingAccounts.isNotEmpty(),
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(110))
                },
                label = "auth_mode_transition"
            ) { isSignIn ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.animateContentSize(animationSpec = tween(180))
                ) {
                    if (isSignIn) {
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
                                                .border(1.dp, if (isSelected) Color(0x66FFFFFF) else MaterialTheme.colorScheme.outline, CircleShape),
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
                                    "This account has no password set yet. Tap below to unlock directly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (errorMsg.isNotEmpty()) {
                                Text(errorMsg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }

                            Button(
                                onClick = {
                                    onSignIn(username.trim(), password) { err -> errorMsg = err }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FitColors.EmeraldHero,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                            ) {
                                Text("Unlock Account", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    } else {
                        GlassCard(accentBorder = glass.accentColor.copy(alpha = 0.45f)) {
                            Text(
                                if (existingAccounts.isEmpty()) "Create Your StridePulse Account" else "Create Local Account",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Each account keeps its own profiles, workouts, schedules, and personal records completely private on your phone.",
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
