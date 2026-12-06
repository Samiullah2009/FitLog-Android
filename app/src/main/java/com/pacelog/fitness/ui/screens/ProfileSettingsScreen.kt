package com.pacelog.fitness.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.data.AccountEntity
import com.pacelog.fitness.data.ActivityLevel
import com.pacelog.fitness.data.BiologicalSex
import com.pacelog.fitness.data.DarkPaletteStyle
import com.pacelog.fitness.data.FitnessGoal
import com.pacelog.fitness.data.ThemeMode
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.domain.BackupExport
import com.pacelog.fitness.domain.BackupPayload
import com.pacelog.fitness.domain.BmiCalculator
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.domain.PdfReportGenerator
import com.pacelog.fitness.ui.components.GlassCard
import com.pacelog.fitness.ui.components.GlassHeroCard
import com.pacelog.fitness.ui.components.GlassStatTile
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalGlassPalette
import com.pacelog.fitness.ui.theme.LocalIsDarkTheme
import com.pacelog.fitness.ui.theme.darkPreviewSwatches

@Composable
fun ProfileSettingsScreen(
    account: AccountEntity?,
    profiles: List<UserProfileEntity>,
    profile: UserProfileEntity,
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
    onOpenBmiCalculator: () -> Unit,
    onExportJson: () -> String,
    onExportCsv: () -> String,
    onRestoreBackup: (BackupPayload) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val glass = LocalGlassPalette.current
    val context = LocalContext.current

    // Editable detailed profile states keyed to profile.id + updatedAt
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
            BackupExport.importJson(text).onSuccess {
                onRestoreBackup(it)
                status = "Restored ${it.workouts.size} workout(s) to ${profile.profileName}."
            }.onFailure {
                status = "Invalid backup JSON file."
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Account & Profiles Hub
        item(key = "account_header") {
            GlassHeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            account?.displayName ?: "Primary Account",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "@${account?.username ?: "athlete"} · ${profiles.size} profile(s) · ${if (account?.passwordHash.isNullOrBlank()) "Unlocked" else "Password Protected"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE6FFFA)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        modifier = Modifier.clickable(onClick = onLockOrSwitchAccount)
                    ) {
                        Text(
                            "Switch / Lock",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = FitColors.EmeraldInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 2. Multi-Profile Manager
        item(key = "profiles_card") {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Profiles (${profiles.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showNewProfileForm = !showNewProfileForm }) {
                        Text(if (showNewProfileForm) "Cancel" else "+ New Profile", fontWeight = FontWeight.SemiBold)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    profiles.forEach { p ->
                        val active = p.id == profile.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) glass.accentSoftBg else glass.innerWellBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) glass.accentColor else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSwitchProfile(p.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        p.profileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) glass.accentColor else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "${"%.1f".format(p.weightKg)} kg · ${"%.0f".format(p.heightCm)} cm · ${p.fitnessGoal.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (active) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = glass.accentColor) {
                                            Text(
                                                "ACTIVE",
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    } else if (profiles.size > 1) {
                                        TextButton(
                                            onClick = { onDeleteProfile(p.id) { accountStatus = it } },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("Delete", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showNewProfileForm) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newProfName,
                            onValueChange = { newProfName = it },
                            label = { Text("New Profile Name") },
                            placeholder = { Text("Family / Bulking Cut / Race Prep") },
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

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showPasswordEditor = !showPasswordEditor },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            if (account?.passwordHash.isNullOrBlank()) "Set Password" else "Change Password",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenBmiCalculator,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("BMI Calculator", maxLines = 1, softWrap = false)
                    }
                }

                if (showPasswordEditor) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            label = { Text("New Password (min 4 chars)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmNewPassword,
                            onValueChange = { confirmNewPassword = it },
                            label = { Text("Confirm Password") },
                            visualTransformation = PasswordVisualTransformation(),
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
                }

                if (accountStatus.isNotEmpty()) {
                    Text(accountStatus, style = MaterialTheme.typography.bodySmall, color = glass.accentColor, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // 3. Detailed Biometrics & Metabolic Profile Card
        item(key = "detailed_profile_card") {
            GlassCard {
                Text("Detailed Profile · ${profile.profileName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                // Computed physiology overview grid
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassStatTile(
                        label = "Resting BMR",
                        value = "${biometrics.bmrKcal} kcal",
                        subtitle = "Mifflin-St Jeor",
                        bg = if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft,
                        accent = FitColors.BlueOutdoor,
                        modifier = Modifier.weight(1f)
                    )
                    GlassStatTile(
                        label = "Daily TDEE",
                        value = "${biometrics.tdeeKcal} kcal",
                        subtitle = "Hydration: ${biometrics.dailyWaterLiters} L/d",
                        bg = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft,
                        accent = FitColors.AmberGym,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (biometrics.bodyFatPercent != null || biometrics.waistToHeightRatio != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        biometrics.bodyFatPercent?.let { bf ->
                            GlassStatTile(
                                label = "Est. Body Fat",
                                value = "%.1f%%".format(bf),
                                subtitle = "US Navy method",
                                bg = if (isDark) FitColors.VioletSoftDark else FitColors.VioletSoft,
                                accent = FitColors.VioletAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        biometrics.waistToHeightRatio?.let { whtr ->
                            GlassStatTile(
                                label = "Waist-to-Height",
                                value = "%.2f".format(whtr),
                                subtitle = if (whtr < 0.5) "Healthy (<0.50)" else "Elevated (≥0.50)",
                                bg = glass.accentSoftBg,
                                accent = glass.accentColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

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

                Text("Body Tape Measurements (optional · US Navy Body Fat %)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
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
                    label = { Text("Training Notes / Injury Considerations") },
                    modifier = Modifier.fillMaxWidth()
                )

                bmiResult?.let {
                    Surface(shape = RoundedCornerShape(10.dp), color = glass.accentSoftBg) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Personal BMI: %.1f — ${it.category}".format(it.bmi), fontWeight = FontWeight.Bold, color = glass.accentColor)
                            Text(it.disclaimer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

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
                        status = "Detailed profile saved."
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FitColors.EmeraldHero, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Save Detailed Profile", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
            }
        }

        // 4. Appearance & Curated Dark Mode Color Palettes
        item(key = "appearance_card") {
            GlassCard {
                Text("Theme & Dark Mode Palettes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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

        // 5. PDF Save Location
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

        // 6. Local Backup & Export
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
                    onClick = { jsonImportLauncher.launch(arrayOf("application/json")) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Import & Restore JSON Backup", maxLines = 1, softWrap = false) }
                if (status.isNotEmpty()) {
                    Text(status, style = MaterialTheme.typography.bodySmall, color = glass.accentColor, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
