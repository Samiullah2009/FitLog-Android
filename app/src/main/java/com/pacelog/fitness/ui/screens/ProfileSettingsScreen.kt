package com.pacelog.fitness.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.data.AccountEntity
import com.pacelog.fitness.data.ActivityLevel
import com.pacelog.fitness.data.BiologicalSex
import com.pacelog.fitness.data.DarkPaletteStyle
import com.pacelog.fitness.data.FitnessGoal
import com.pacelog.fitness.data.ThemeMode
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.domain.AlarmSoundId
import com.pacelog.fitness.domain.BackupExport
import com.pacelog.fitness.domain.BackupPayload
import com.pacelog.fitness.domain.BmiCalculator
import com.pacelog.fitness.domain.ClockThemeStyle
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.domain.FitnessTools
import com.pacelog.fitness.domain.PdfReportGenerator
import com.pacelog.fitness.domain.TickSoundId
import com.pacelog.fitness.ui.ClockSettingsState
import com.pacelog.fitness.ui.components.FitLogIcons
import com.pacelog.fitness.ui.components.GlassCard
import com.pacelog.fitness.ui.components.GlassHeroCard
import com.pacelog.fitness.ui.components.SectionHeader
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalGlassPalette
import com.pacelog.fitness.ui.theme.darkPreviewSwatches

private enum class ProfileSectionTab(val label: String) {
    BIOMETRICS("Biometrics"),
    ACCOUNT("Account"),
    SETTINGS("Settings")
}

private fun profileInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return if (parts.size >= 2) {
        "${parts[0].first()}${parts[1].first()}".uppercase()
    } else {
        name.trim().take(2).uppercase().ifEmpty { "PR" }
    }
}

@Composable
fun ProfileSettingsScreen(
    account: AccountEntity?,
    profiles: List<UserProfileEntity>,
    profile: UserProfileEntity,
    clockSettings: ClockSettingsState,
    onSwitchProfile: (String) -> Unit,
    onCreateProfile: (
        name: String,
        dob: String,
        weightKg: Double,
        heightCm: Double,
        sex: BiologicalSex?,
        goal: FitnessGoal,
        activityLevel: ActivityLevel,
        onCreated: () -> Unit
    ) -> Unit,
    onDeleteProfile: (String, (String) -> Unit) -> Unit,
    onSetAccountPassword: (newPassword: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit,
    onLockOrSwitchAccount: () -> Unit,
    onSaveDetailedProfile: (UserProfileEntity) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetDarkPalette: (DarkPaletteStyle) -> Unit,
    onSetClockTheme: (ClockThemeStyle) -> Unit,
    onSetSfxEnabled: (Boolean) -> Unit,
    onSetCountdownBeep: (Boolean) -> Unit,
    onSetAlarmSound: (AlarmSoundId, Boolean) -> Unit,
    onSetTickSound: (TickSoundId, Boolean) -> Unit,
    onOpenBmiCalculator: () -> Unit,
    onExportJson: () -> String,
    onExportCsv: () -> String,
    onRestoreBackup: (BackupPayload) -> Unit,
    lastSyncAt: String? = null,
    cloudUserEmail: String? = null,
    isCloudSyncing: Boolean = false,
    cloudSyncMessage: String? = null,
    onGmailSignIn: (((String) -> Unit) -> Unit)? = null,
    onSyncCloudNow: (() -> Unit)? = null,
    onSignOutCloud: (() -> Unit)? = null,
    onRestoreFullJson: ((String, (Result<String>) -> Unit) -> Unit)? = null,
    onPrepareSyncBundle: (((Result<File>) -> Unit) -> Unit)? = null,
    onMergeSyncBundle: ((String, (Result<String>) -> Unit) -> Unit)? = null
) {
    val glass = LocalGlassPalette.current
    val context = LocalContext.current

    var activeSection by remember { mutableStateOf(ProfileSectionTab.BIOMETRICS) }

    var profileName by remember(profile.id, profile.updatedAt) { mutableStateOf(profile.profileName) }
    var dob by remember(profile.id, profile.updatedAt) { mutableStateOf(profile.dateOfBirth) }
    var sex by remember(profile.id, profile.updatedAt) { mutableStateOf(profile.sex ?: BiologicalSex.MALE) }
    var weight by remember(profile.id, profile.updatedAt) { mutableStateOf(profile.weightKg.toString()) }
    var height by remember(profile.id, profile.updatedAt) { mutableStateOf(profile.heightCm.toString()) }
    var targetWeight by remember(profile.id, profile.updatedAt) { mutableStateOf(profile.targetWeightKg?.toString().orEmpty()) }
    var fitnessGoal by remember(profile.id, profile.updatedAt) { mutableStateOf(profile.fitnessGoal) }
    var activityLevel by remember(profile.id, profile.updatedAt) { mutableStateOf(profile.activityLevel) }
    var restingHr by remember(profile.id, profile.updatedAt) { mutableStateOf(profile.restingHrBpm?.toString().orEmpty()) }
    var waistCm by remember(profile.id, profile.updatedAt) { mutableStateOf(profile.waistCm?.toString().orEmpty()) }
    var neckCm by remember(profile.id, profile.updatedAt) { mutableStateOf(profile.neckCm?.toString().orEmpty()) }
    var hipCm by remember(profile.id, profile.updatedAt) { mutableStateOf(profile.hipCm?.toString().orEmpty()) }
    var bioNote by remember(profile.id, profile.updatedAt) { mutableStateOf(profile.bioNote.orEmpty()) }

    var showNewProfileForm by remember { mutableStateOf(false) }
    var newProfName by remember { mutableStateOf("") }
    var newProfDob by remember { mutableStateOf("1998-01-01") }
    var newProfWeight by remember { mutableStateOf("70") }
    var newProfHeight by remember { mutableStateOf("175") }
    var newProfSex by remember { mutableStateOf(BiologicalSex.MALE) }

    var showPasswordEditor by remember { mutableStateOf(false) }
    var newPassword by remember { mutableStateOf("") }
    var confirmNewPassword by remember { mutableStateOf("") }
    var showNewPassChars by remember { mutableStateOf(false) }
    var accountStatus by remember { mutableStateOf("") }

    var status by remember { mutableStateOf("") }
    var hasExactAccess by remember { mutableStateOf(PdfReportGenerator.hasAllFilesAccess()) }

    val draftProfile = remember(
        profile, profileName, dob, sex, weight, height, targetWeight, fitnessGoal, activityLevel, restingHr, waistCm, neckCm, hipCm, bioNote
    ) {
        profile.copy(
            profileName = profileName.ifBlank { profile.profileName },
            dateOfBirth = dob,
            sex = sex,
            weightKg = weight.toDoubleOrNull()?.takeIf { it > 0 } ?: profile.weightKg,
            heightCm = height.toDoubleOrNull()?.takeIf { it > 0 } ?: profile.heightCm,
            targetWeightKg = targetWeight.toDoubleOrNull(),
            fitnessGoal = fitnessGoal,
            activityLevel = activityLevel,
            restingHrBpm = restingHr.toIntOrNull(),
            waistCm = waistCm.toDoubleOrNull(),
            neckCm = neckCm.toDoubleOrNull(),
            hipCm = hipCm.toDoubleOrNull(),
            bioNote = bioNote.ifBlank { null }
        )
    }

    val bmiResult = remember(draftProfile) {
        runCatching {
            BmiCalculator.calculate(draftProfile.dateOfBirth, draftProfile.weightKg, draftProfile.heightCm, draftProfile.sex)
        }.getOrNull()
    }
    val biometrics = remember(draftProfile) {
        FitnessCalculations.computeProfileBiometrics(draftProfile)
    }

    val passStrength = remember(newPassword) { FitnessTools.evaluatePasswordStrength(newPassword) }
    val animatedStrength by animateFloatAsState(
        targetValue = passStrength.fraction,
        animationSpec = tween(180),
        label = "profile_pass_strength"
    )
    val strengthColor = when {
        passStrength.score <= 1 -> FitColors.RoseTest
        passStrength.score == 2 -> FitColors.AmberGym
        else -> FitColors.EmeraldHero
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { it.write(onExportJson().toByteArray()) }
            status = "JSON backup exported."
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { it.write(onExportCsv().toByteArray()) }
            status = "CSV history exported."
        }
    }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
            if (onRestoreFullJson != null) {
                onRestoreFullJson(text) { result ->
                    result.onSuccess { msg -> status = msg }
                        .onFailure { status = it.message ?: "Invalid backup JSON file." }
                }
            } else {
                BackupExport.importJson(text).onSuccess {
                    onRestoreBackup(it)
                    status = "Restored ${it.workouts.size} workout(s) to ${profile.profileName}."
                }.onFailure {
                    status = "Invalid backup JSON file."
                }
            }
        }
    }

    val syncBundleImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null && onMergeSyncBundle != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
            onMergeSyncBundle(text) { result ->
                accountStatus = result.fold(
                    onSuccess = { it },
                    onFailure = { "Invalid sync bundle JSON file." }
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionHeader("01 · Athlete Workspace", trailing = activeSection.label)
        // Strict Top Header + Clean 3-Section Switcher (Biometrics / Account / Settings)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    when (activeSection) {
                        ProfileSectionTab.BIOMETRICS -> "Personal Biometrics"
                        ProfileSectionTab.ACCOUNT -> "Account & Profiles"
                        ProfileSectionTab.SETTINGS -> "App Settings & Data"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    when (activeSection) {
                        ProfileSectionTab.BIOMETRICS -> "${profile.profileName} · Body & Metabolic Metrics"
                        ProfileSectionTab.ACCOUNT -> "@${account?.username ?: "athlete"} · ${profiles.size} profile(s)"
                        ProfileSectionTab.SETTINGS -> "Themes, Stopwatch Audio, Alarms & Storage"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProfileSectionTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeSection == tab,
                    onClick = { activeSection = tab },
                    label = {
                        Text(
                            tab.label,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        AnimatedContent(
            targetState = activeSection,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(110))
            },
            label = "profile_section_switcher",
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { section ->
            when (section) {
                ProfileSectionTab.BIOMETRICS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "biometric_summary") {
                            GlassCard(accentBorder = glass.accentColor) {
                                Text("Metabolic Overview · ${profile.profileName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Resting BMR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${biometrics.bmrKcal} kcal", style = MaterialTheme.typography.titleMedium, color = FitColors.BlueOutdoor, fontWeight = FontWeight.Bold)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Maintenance TDEE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${biometrics.tdeeKcal} kcal", style = MaterialTheme.typography.titleMedium, color = FitColors.AmberGym, fontWeight = FontWeight.Bold)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Hydration", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${biometrics.dailyWaterLiters} L/d", style = MaterialTheme.typography.titleMedium, color = glass.accentColor, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (biometrics.bodyFatPercent != null || biometrics.waistToHeightRatio != null) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        biometrics.bodyFatPercent?.let { bf ->
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Est. Body Fat (US Navy)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text("%.1f%%".format(bf), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        biometrics.waistToHeightRatio?.let { whtr ->
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Waist / Height Ratio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text("%.2f · ${if (whtr < 0.5) "Healthy" else "Elevated"}".format(whtr), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                bmiResult?.let {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Personal BMI: %.1f · ${it.category}".format(it.bmi), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = glass.accentColor)
                                        TextButton(onClick = onOpenBmiCalculator, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                                            Text("WHO Tool →", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    Text(it.disclaimer, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        item(key = "biometric_form") {
                            GlassCard {
                                Text("Body Metrics & Goals", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = profileName,
                                    onValueChange = { profileName = it },
                                    label = { Text("Profile Display Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = dob,
                                    onValueChange = { dob = it },
                                    label = { Text("Date of birth (YYYY-MM-DD)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(BiologicalSex.MALE to "Male", BiologicalSex.FEMALE to "Female").forEach { (option, label) ->
                                        FilterChip(
                                            selected = sex == option,
                                            onClick = { sex = option },
                                            label = { Text(label, maxLines = 1, softWrap = false) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = weight,
                                        onValueChange = { weight = it.replace(',', '.') },
                                        label = { Text("Weight (kg)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = height,
                                        onValueChange = { height = it.replace(',', '.') },
                                        label = { Text("Height (cm)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = targetWeight,
                                        onValueChange = { targetWeight = it.replace(',', '.') },
                                        label = { Text("Target Weight (kg)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = restingHr,
                                        onValueChange = { restingHr = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Resting HR (bpm)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Text("Body Tape (optional · US Navy BF%)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = waistCm,
                                        onValueChange = { waistCm = it.replace(',', '.') },
                                        label = { Text("Waist cm") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = neckCm,
                                        onValueChange = { neckCm = it.replace(',', '.') },
                                        label = { Text("Neck cm") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (sex == BiologicalSex.FEMALE) {
                                        OutlinedTextField(
                                            value = hipCm,
                                            onValueChange = { hipCm = it.replace(',', '.') },
                                            label = { Text("Hip cm") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Text("Fitness Goal", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                FitnessGoal.entries.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        pair.forEach { g ->
                                            FilterChip(
                                                selected = fitnessGoal == g,
                                                onClick = { fitnessGoal = g },
                                                label = { Text(g.label, maxLines = 1, softWrap = false) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                Text("Daily Activity Level", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                ActivityLevel.entries.forEach { lvl ->
                                    FilterChip(
                                        selected = activityLevel == lvl,
                                        onClick = { activityLevel = lvl },
                                        label = { Text(lvl.label, maxLines = 1, softWrap = false) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                OutlinedTextField(
                                    value = bioNote,
                                    onValueChange = { bioNote = it },
                                    label = { Text("Training Notes / Reminders") },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Button(
                                    onClick = {
                                        val w = weight.toDoubleOrNull() ?: return@Button
                                        val h = height.toDoubleOrNull() ?: return@Button
                                        onSaveDetailedProfile(
                                            draftProfile.copy(
                                                profileName = profileName.trim().ifBlank { "My Profile" },
                                                dateOfBirth = dob.trim(),
                                                weightKg = w,
                                                heightCm = h
                                            )
                                        )
                                        status = "Biometrics saved."
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = FitColors.EmeraldHero, contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text("Save Biometrics", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }

                                if (status.isNotEmpty()) {
                                    Text(status, style = MaterialTheme.typography.bodySmall, color = glass.accentColor, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                ProfileSectionTab.ACCOUNT -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "account_identity_hero") {
                            GlassHeroCard(cornerRadius = 20.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .background(Color(0x2EFFFFFF))
                                                .border(1.dp, Color(0x77FFFFFF), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = profileInitials(account?.displayName ?: "Primary"),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                account?.displayName ?: "Primary Account",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                "@${account?.username ?: "athlete"} · ${if (account?.passwordHash.isNullOrBlank()) "Quick unlock" else "Encrypted"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFE6FFFA)
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        modifier = Modifier.clickable(onClick = onLockOrSwitchAccount)
                                    ) {
                                        Text(
                                            "Switch / Lock",
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FitColors.EmeraldInk,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (onGmailSignIn != null && onSyncCloudNow != null) {
                            item(key = "cloud_sync_card") {
                                GlassCard(accentBorder = glass.accentColor) {
                                    Text(
                                        "Automatic Gmail Cloud Sync",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        if (!cloudUserEmail.isNullOrBlank()) {
                                            "Signed in as $cloudUserEmail. Devices using this same Gmail stay up to date automatically whenever you log workouts or open the app."
                                        } else {
                                            "Sign in with Gmail so all your phones, tablets, and web browsers stay automatically synced with your latest workouts, profiles, and schedules."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!lastSyncAt.isNullOrBlank()) {
                                        Text(
                                            "Last synced: ${lastSyncAt.take(19).replace('T', ' ')}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.accentColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                if (cloudUserEmail.isNullOrBlank()) {
                                                    onGmailSignIn { err -> accountStatus = err }
                                                } else {
                                                    onSyncCloudNow()
                                                }
                                            },
                                            enabled = !isCloudSyncing,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = FitColors.EmeraldHero,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                        ) {
                                            Text(
                                                when {
                                                    isCloudSyncing -> "Syncing..."
                                                    cloudUserEmail.isNullOrBlank() -> "Connect Gmail"
                                                    else -> "Sync Now"
                                                },
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        if (!cloudUserEmail.isNullOrBlank() && onSignOutCloud != null) {
                                            OutlinedButton(
                                                onClick = onSignOutCloud,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.heightIn(min = 44.dp)
                                            ) {
                                                Text("Sign Out", maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                    val msg = cloudSyncMessage ?: accountStatus
                                    if (msg.isNotEmpty()) {
                                        Text(
                                            msg,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.accentColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        if (onPrepareSyncBundle != null && onMergeSyncBundle != null) {
                            item(key = "wireless_sync_card") {
                                GlassCard {
                                    Text(
                                        "Offline Quick Share Transfer",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Optional offline backup transfer via Quick Share, Bluetooth, or Wi-Fi Direct.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                onPrepareSyncBundle { result ->
                                                    result.onSuccess { file ->
                                                        val uri = FileProvider.getUriForFile(
                                                            context,
                                                            "${context.packageName}.fileprovider",
                                                            file
                                                        )
                                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                            type = "application/json"
                                                            putExtra(Intent.EXTRA_STREAM, uri)
                                                            putExtra(Intent.EXTRA_SUBJECT, "StridePulse Sync Bundle")
                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                        }
                                                        context.startActivity(
                                                            Intent.createChooser(sendIntent, "Send Backup Offline")
                                                        )
                                                        accountStatus = "Sync bundle ready to send."
                                                    }.onFailure {
                                                        accountStatus = "Unable to prepare sync bundle."
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                                        ) {
                                            Text("Send File", maxLines = 1, softWrap = false)
                                        }
                                        OutlinedButton(
                                            onClick = { syncBundleImportLauncher.launch(arrayOf("application/json", "*/*")) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                                        ) {
                                            Text("Merge File", maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "profiles_card") {
                            GlassCard(contentPadding = 0.dp) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().animateContentSize(tween(180))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Athlete Profiles (${profiles.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        TextButton(onClick = { showNewProfileForm = !showNewProfileForm }) {
                                            Text(if (showNewProfileForm) "Cancel" else "+ New Profile", fontWeight = FontWeight.SemiBold)
                                        }
                                    }

                                    profiles.forEachIndexed { idx, p ->
                                        val active = p.id == profile.id
                                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (active) glass.accentSoftBg else Color.Transparent)
                                                .clickable { onSwitchProfile(p.id) }
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (active) Brush.linearGradient(listOf(glass.accentColor, FitColors.BlueOutdoor))
                                                        else Brush.linearGradient(listOf(glass.innerWellBg, glass.innerWellBg))
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    profileInitials(p.profileName),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    p.profileName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (active) glass.accentColor else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    "${"%.1f".format(p.weightKg)} kg · ${"%.0f".format(p.heightCm)} cm${if (active) " · Currently active" else ""}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (!active && profiles.size > 1) {
                                                TextButton(
                                                    onClick = { onDeleteProfile(p.id) { accountStatus = it } },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text("Delete", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }

                                    if (showNewProfileForm) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = newProfName,
                                                onValueChange = { newProfName = it },
                                                label = { Text("New Profile Name") },
                                                placeholder = { Text("Race Prep / Family") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            OutlinedTextField(
                                                value = newProfDob,
                                                onValueChange = { newProfDob = it },
                                                label = { Text("Date of birth (YYYY-MM-DD)") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = newProfWeight,
                                                    onValueChange = { newProfWeight = it.replace(',', '.') },
                                                    label = { Text("Weight (kg)") },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedTextField(
                                                    value = newProfHeight,
                                                    onValueChange = { newProfHeight = it.replace(',', '.') },
                                                    label = { Text("Height (cm)") },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                listOf(BiologicalSex.MALE to "Male", BiologicalSex.FEMALE to "Female").forEach { (opt, lbl) ->
                                                    FilterChip(
                                                        selected = newProfSex == opt,
                                                        onClick = { newProfSex = opt },
                                                        label = { Text(lbl, maxLines = 1, softWrap = false) },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                            Button(
                                                onClick = {
                                                    val w = newProfWeight.toDoubleOrNull() ?: return@Button
                                                    val h = newProfHeight.toDoubleOrNull() ?: return@Button
                                                    onCreateProfile(
                                                        newProfName.trim().ifBlank { "Profile ${profiles.size + 1}" },
                                                        newProfDob.trim(),
                                                        w,
                                                        h,
                                                        newProfSex,
                                                        FitnessGoal.ENDURANCE_RUN,
                                                        ActivityLevel.MODERATE
                                                    ) {
                                                        showNewProfileForm = false
                                                        newProfName = ""
                                                        accountStatus = "Created and switched to new profile."
                                                    }
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) { Text("Create & Switch Profile") }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "security_card") {
                            GlassCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth().animateContentSize(tween(180)),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Account Password & Lock", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (account?.passwordHash.isNullOrBlank()) {
                                            "No password set for @${account?.username ?: "athlete"}. Add one to require unlock on startup."
                                        } else {
                                            "@${account?.username ?: "athlete"} is protected locally with salted PBKDF2-SHA256."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = { showPasswordEditor = !showPasswordEditor },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            if (showPasswordEditor) "Hide Password Form" else if (account?.passwordHash.isNullOrBlank()) "Set Account Password" else "Change Password",
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    if (showPasswordEditor) {
                                        OutlinedTextField(
                                            value = newPassword,
                                            onValueChange = { newPassword = it },
                                            label = { Text("New Password (min 4 chars)") },
                                            visualTransformation = if (showNewPassChars) VisualTransformation.None else PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                            trailingIcon = {
                                                IconButton(onClick = { showNewPassChars = !showNewPassChars }) {
                                                    Icon(
                                                        imageVector = if (showNewPassChars) FitLogIcons.EyeOff else FitLogIcons.Eye,
                                                        contentDescription = if (showNewPassChars) "Hide password" else "Show password"
                                                    )
                                                }
                                            },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (newPassword.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(glass.innerWellBg)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(animatedStrength)
                                                        .height(5.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(strengthColor)
                                                )
                                            }
                                            Text(passStrength.label, style = MaterialTheme.typography.labelSmall, color = strengthColor, fontWeight = FontWeight.SemiBold)
                                        }
                                        OutlinedTextField(
                                            value = confirmNewPassword,
                                            onValueChange = { confirmNewPassword = it },
                                            label = { Text("Confirm Password") },
                                            visualTransformation = if (showNewPassChars) VisualTransformation.None else PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Button(
                                            onClick = {
                                                if (newPassword != confirmNewPassword) {
                                                    accountStatus = "Passwords do not match."
                                                    return@Button
                                                }
                                                onSetAccountPassword(
                                                    newPassword,
                                                    { accountStatus = it },
                                                    {
                                                        newPassword = ""
                                                        confirmNewPassword = ""
                                                        showPasswordEditor = false
                                                        accountStatus = "Account password updated (PBKDF2 encrypted)."
                                                    }
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Save Account Password") }
                                    }

                                    if (accountStatus.isNotEmpty()) {
                                        Text(accountStatus, style = MaterialTheme.typography.bodySmall, color = glass.accentColor, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                ProfileSectionTab.SETTINGS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "appearance_card") {
                            GlassCard {
                                Text("Theme & Liquid-Glass Palettes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ThemeMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = profile.themeMode == mode,
                                            onClick = { onSetTheme(mode) },
                                            label = {
                                                Text(
                                                    mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Text(
                                    "OLED / Battery-Optimized Dark Palettes",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DarkPaletteStyle.entries.forEach { style ->
                                        val selected = profile.darkPalette == style
                                        val swatches = darkPreviewSwatches(style)
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) glass.accentSoftBg else glass.innerWellBg,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) glass.accentColor else MaterialTheme.colorScheme.outline,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { onSetDarkPalette(style) }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(style.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                    Text(style.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    swatches.forEach { c ->
                                                        Box(
                                                            modifier = Modifier
                                                                .size(16.dp)
                                                                .clip(CircleShape)
                                                                .background(c)
                                                                .border(1.dp, Color(0x55FFFFFF), CircleShape)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "clock_audio_card") {
                            GlassCard {
                                Text("Stopwatch, Sound FX & Timer Alarms", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Default Clock Variant", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    ClockThemeStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = clockSettings.clockTheme == style,
                                            onClick = { onSetClockTheme(style) },
                                            label = { Text(style.label, maxLines = 1, softWrap = false) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    FilterChip(
                                        selected = clockSettings.sfxEnabled,
                                        onClick = { onSetSfxEnabled(!clockSettings.sfxEnabled) },
                                        label = { Text(if (clockSettings.sfxEnabled) "Sound FX On" else "Sound FX Muted", maxLines = 1, softWrap = false) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = clockSettings.countdownBeep,
                                        onClick = { onSetCountdownBeep(!clockSettings.countdownBeep) },
                                        label = { Text(if (clockSettings.countdownBeep) "3-2-1 Beep On" else "3-2-1 Beep Off", maxLines = 1, softWrap = false) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Text("Tick-Tick Sound (tap to select & preview)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TickSoundId.entries.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        pair.forEach { tick ->
                                            val selected = clockSettings.tickSound == tick
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) glass.accentSoftBg else glass.innerWellBg,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .border(
                                                        width = if (selected) 1.5.dp else 1.dp,
                                                        color = if (selected) glass.accentColor else MaterialTheme.colorScheme.outline,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable { onSetTickSound(tick, true) }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        tick.title,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selected) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        tick.tagline,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                        if (pair.size == 1) {
                                            Box(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                                Text("Timer Alarm Tone (tap to select & preview)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                AlarmSoundId.entries.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        pair.forEach { sound ->
                                            val selected = clockSettings.alarmSound == sound
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) glass.accentSoftBg else glass.innerWellBg,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .border(
                                                        width = if (selected) 1.5.dp else 1.dp,
                                                        color = if (selected) glass.accentColor else MaterialTheme.colorScheme.outline,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable { onSetAlarmSound(sound, true) }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        sound.title,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selected) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        sound.tagline,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "pdf_location_card") {
                            GlassCard {
                                Text("PDF Save Location", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Priority 1: SD Card/fitness log/pdf\nPriority 2: Mobile storage/fitness log/pdf (when SD card isn't inserted)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!hasExactAccess) {
                                    OutlinedButton(
                                        onClick = {
                                            PdfReportGenerator.createAllFilesAccessIntent(context)?.let { context.startActivity(it) }
                                            hasExactAccess = PdfReportGenerator.hasAllFilesAccess()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Allow Exact /fitness log/pdf Access", maxLines = 1, softWrap = false)
                                    }
                                } else {
                                    Text(
                                        "Direct /fitness log/pdf folder access is active.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.accentColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        item(key = "backup_card") {
                            GlassCard {
                                Text("Local Backup & Export (${profile.profileName})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedButton(
                                    onClick = { jsonExportLauncher.launch("stridepulse-backup.json") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Export JSON Backup", maxLines = 1, softWrap = false) }
                                OutlinedButton(
                                    onClick = { csvExportLauncher.launch("stridepulse-history.csv") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Export CSV History (incl. Calories)", maxLines = 1, softWrap = false) }
                                OutlinedButton(
                                    onClick = { jsonImportLauncher.launch(arrayOf("application/json", "*/*")) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Restore v4.00+ / v6.00 JSON Backup", maxLines = 1, softWrap = false) }
                                if (status.isNotEmpty()) {
                                    Text(status, style = MaterialTheme.typography.bodySmall, color = glass.accentColor, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
