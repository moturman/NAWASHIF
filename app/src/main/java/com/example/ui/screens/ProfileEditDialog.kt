package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLevel
import com.example.data.model.DietaryStyleOption
import com.example.data.model.Gender
import com.example.data.model.NawashefHelpers
import com.example.data.model.NutritionGoal
import com.example.data.model.UserAccount
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassTextField
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.NawashefPalette
import kotlinx.coroutines.delay

private enum class UsernameCheckState {
    IDLE, UNCHANGED, INVALID, CHECKING, AVAILABLE, TAKEN, ERROR
}

@Composable
fun EditProfileDialog(
    account: UserAccount,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (UserAccount) -> Unit,
    onCheckUsername: (suspend (String) -> Result<Boolean>)? = null
) {
    val glass = LocalGlassColors.current
    val initialUsername = remember(account.username) { NawashefHelpers.normalizeUsername(account.username) }
    var name by remember { mutableStateOf(account.displayName) }
    var usernameInput by remember { mutableStateOf(initialUsername) }
    var usernameStatus by remember { mutableStateOf(if (initialUsername.isNotBlank()) UsernameCheckState.UNCHANGED else UsernameCheckState.IDLE) }
    var age by remember { mutableStateOf(account.age?.toString().orEmpty()) }
    var height by remember { mutableStateOf(account.heightCm?.toInt()?.toString().orEmpty()) }
    var weight by remember { mutableStateOf(account.weightKg?.toString().orEmpty()) }
    var gender by remember { mutableStateOf(Gender.fromRaw(account.gender)) }
    var goal by remember { mutableStateOf(NutritionGoal.fromRaw(account.nutritionGoal)) }
    var activity by remember { mutableStateOf(ActivityLevel.fromRaw(account.activityLevel)) }
    var dietaryStyle by remember { mutableStateOf(account.dietaryStyle.ifBlank { "BALANCED" }) }
    var allergies by remember { mutableStateOf(account.allergies.joinToString(", ")) }
    var conditions by remember { mutableStateOf(account.healthConditions.joinToString(", ")) }
    var favorites by remember { mutableStateOf(account.favoriteFoods.joinToString(", ")) }
    var avoided by remember { mutableStateOf(account.avoidedFoods.joinToString(", ")) }
    var cuisines by remember { mutableStateOf(account.preferredCuisines.joinToString(", ")) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(usernameInput, onCheckUsername) {
        val clean = NawashefHelpers.normalizeUsername(usernameInput)
        when {
            clean.isEmpty() -> usernameStatus = UsernameCheckState.IDLE
            clean == initialUsername -> usernameStatus = UsernameCheckState.UNCHANGED
            !NawashefHelpers.isValidUsername(clean) -> usernameStatus = UsernameCheckState.INVALID
            onCheckUsername == null -> usernameStatus = UsernameCheckState.AVAILABLE
            else -> {
                usernameStatus = UsernameCheckState.CHECKING
                delay(420L)
                val res = onCheckUsername(clean)
                usernameStatus = res.fold(
                    onSuccess = { available -> if (available) UsernameCheckState.AVAILABLE else UsernameCheckState.TAKEN },
                    onFailure = { err ->
                        if (err.message?.contains("USERNAME_INVALID") == true) UsernameCheckState.INVALID
                        else UsernameCheckState.ERROR
                    }
                )
            }
        }
    }

    val hasUnsavedChanges = name != account.displayName ||
        NawashefHelpers.normalizeUsername(usernameInput) != initialUsername ||
        age != account.age?.toString().orEmpty() ||
        height != account.heightCm?.toInt()?.toString().orEmpty() ||
        weight != account.weightKg?.toString().orEmpty() ||
        gender.name != account.gender ||
        goal.name != account.nutritionGoal ||
        activity.name != account.activityLevel ||
        dietaryStyle != account.dietaryStyle ||
        allergies != account.allergies.joinToString(", ") ||
        conditions != account.healthConditions.joinToString(", ") ||
        favorites != account.favoriteFoods.joinToString(", ") ||
        avoided != account.avoidedFoods.joinToString(", ") ||
        cuisines != account.preferredCuisines.joinToString(", ")

    fun attemptClose() {
        if (hasUnsavedChanges) showDiscardConfirm = true else onDismiss()
    }

    fun splitCsv(raw: String, max: Int): List<String> =
        raw.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(max)

    val canSaveUsername = usernameStatus !in setOf(
        UsernameCheckState.INVALID,
        UsernameCheckState.TAKEN,
        UsernameCheckState.CHECKING
    )

    AlertDialog(
        onDismissRequest = { attemptClose() },
        title = { Text(if (isArabic) "تعديل الملف الشخصي والغذائي" else "Edit Profile & Nutrition") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = if (isArabic) "الاسم المعروض" else "Display Name",
                    testTag = "profile_edit_name_input"
                )
                GlassTextField(
                    value = usernameInput,
                    onValueChange = { raw ->
                        usernameInput = NawashefHelpers.normalizeUsername(raw)
                        errorMsg = null
                    },
                    label = if (isArabic) "اسم المستخدم (@username)" else "Username (@username)",
                    leadingIcon = Icons.Rounded.AlternateEmail,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Next
                    ),
                    testTag = "profile_edit_username_input"
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (usernameStatus) {
                        UsernameCheckState.IDLE -> Text(
                            text = if (isArabic) "اختر يوزر فريد (3–24 حرف إنجليزي صغير، أرقام، _ أو .)"
                            else "Choose a unique handle (3–24 lowercase chars, digits, _ or .)",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary
                        )
                        UsernameCheckState.UNCHANGED -> {
                            Icon(Icons.Rounded.CheckCircle, null, tint = NawashefPalette.ChartGreen, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isArabic) "يوزرك الحالي: @$initialUsername" else "Current handle: @$initialUsername",
                                style = MaterialTheme.typography.labelSmall,
                                color = NawashefPalette.ChartGreen
                            )
                        }
                        UsernameCheckState.CHECKING -> {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = glass.accent)
                            Text(
                                text = if (isArabic) "جارٍ التحقق من التوفر..." else "Checking availability...",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textSecondary
                            )
                        }
                        UsernameCheckState.AVAILABLE -> {
                            Icon(Icons.Rounded.CheckCircle, null, tint = NawashefPalette.ChartGreen, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isArabic) "متاح للاستخدام ✓ (@$usernameInput)" else "Available ✓ (@$usernameInput)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = NawashefPalette.ChartGreen
                            )
                        }
                        UsernameCheckState.TAKEN -> {
                            Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isArabic) "غير متاح — مستخدم من عضو آخر، اختر اسماً آخر" else "Already taken — choose another handle",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        UsernameCheckState.INVALID -> {
                            Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isArabic) "استخدم 3–24 حرف إنجليزي صغير، أرقام، نقطة أو _ بدون نقاط متتالية"
                                else "Use 3–24 lowercase letters, digits, _ or single dots",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        UsernameCheckState.ERROR -> {
                            Icon(Icons.Rounded.ErrorOutline, null, tint = glass.warning, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isArabic) "تعذر التحقق الآن — سيتم التحقق عند الحفظ" else "Could not verify now — will check on save",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.warning
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(
                        value = age,
                        onValueChange = { age = NawashefHelpers.sanitizeIntegerInput(it, 3) },
                        label = if (isArabic) "العمر" else "Age",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        modifier = Modifier.weight(1f),
                        testTag = "profile_edit_age_input"
                    )
                    GlassTextField(
                        value = height,
                        onValueChange = { height = NawashefHelpers.sanitizeDecimalInput(it, 6) },
                        label = if (isArabic) "الطول سم" else "Height",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        modifier = Modifier.weight(1f),
                        testTag = "profile_edit_height_input"
                    )
                    GlassTextField(
                        value = weight,
                        onValueChange = { weight = NawashefHelpers.sanitizeDecimalInput(it, 6) },
                        label = if (isArabic) "الوزن كغ" else "Weight",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        modifier = Modifier.weight(1f),
                        testTag = "profile_edit_weight_input"
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Gender.entries.forEach { g ->
                        GlassChip(if (isArabic) g.arLabel else g.enLabel, gender == g, onClick = { gender = g })
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NutritionGoal.entries.forEach { g ->
                        GlassChip(if (isArabic) g.arLabel else g.enLabel, goal == g, onClick = { goal = g })
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActivityLevel.entries.forEach { a ->
                        GlassChip(if (isArabic) a.arLabel else a.enLabel, activity == a, onClick = { activity = a })
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DietaryStyleOption.entries.forEach { d ->
                        GlassChip(
                            label = if (isArabic) d.arLabel else d.enLabel,
                            selected = dietaryStyle.equals(d.code, ignoreCase = true),
                            onClick = { dietaryStyle = d.code }
                        )
                    }
                }
                val parsedAllergies = splitCsv(allergies, 20)
                val conflicts = NawashefHelpers.detectDietAllergyConflicts(dietaryStyle, parsedAllergies, isArabic)
                if (conflicts.isNotEmpty()) {
                    Text(
                        text = conflicts.first(),
                        color = glass.warning,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                GlassTextField(allergies, { allergies = it }, if (isArabic) "الحساسية الغذائية (مفصولة بفاصلة)" else "Allergies (comma-separated)")
                GlassTextField(conditions, { conditions = it }, if (isArabic) "الحالات الصحية الاختيارية" else "Optional Health Conditions")
                GlassTextField(favorites, { favorites = it }, if (isArabic) "الأطعمة المفضلة" else "Favorite Foods")
                GlassTextField(avoided, { avoided = it }, if (isArabic) "أطعمة تتجنبها" else "Avoided Foods")
                GlassTextField(cuisines, { cuisines = it }, if (isArabic) "المطابخ المفضلة" else "Preferred Cuisines")
                errorMsg?.takeIf { it.isNotBlank() }?.let { msg ->
                    Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSaveUsername,
                onClick = {
                    val cleanUsername = NawashefHelpers.normalizeUsername(usernameInput)
                    if (cleanUsername.isNotEmpty() && !NawashefHelpers.isValidUsername(cleanUsername)) {
                        errorMsg = if (isArabic) "صيغة اسم المستخدم غير صحيحة" else "Invalid username format"
                        return@TextButton
                    }
                    if (usernameStatus == UsernameCheckState.TAKEN) {
                        errorMsg = if (isArabic) "اسم المستخدم غير متاح — اختر اسماً آخر" else "Username is already taken"
                        return@TextButton
                    }
                    val metricError = NawashefHelpers.validateBodyMetrics(age, height, weight)
                    if (metricError != null) {
                        errorMsg = when (metricError) {
                            "INVALID_AGE" -> if (isArabic) "العمر بين 12 و100 أو فارغ" else "Age must be 12–100 or blank"
                            "INVALID_HEIGHT" -> if (isArabic) "الطول بين 110 و240 سم أو فارغ" else "Height must be 110–240 cm or blank"
                            else -> if (isArabic) "الوزن بين 30 و300 كغ أو فارغ" else "Weight must be 30–300 kg or blank"
                        }
                        return@TextButton
                    }
                    onSave(
                        account.copy(
                            displayName = name.trim().ifBlank { account.displayName },
                            username = cleanUsername,
                            age = NawashefHelpers.parseNormalizedInt(age),
                            heightCm = NawashefHelpers.parseNormalizedDouble(height),
                            weightKg = NawashefHelpers.parseNormalizedDouble(weight),
                            gender = gender.name,
                            nutritionGoal = goal.name,
                            activityLevel = activity.name,
                            dietaryStyle = dietaryStyle.trim().ifBlank { "BALANCED" },
                            allergies = splitCsv(allergies, 20),
                            healthConditions = splitCsv(conditions, 20),
                            favoriteFoods = splitCsv(favorites, 30),
                            avoidedFoods = splitCsv(avoided, 30),
                            preferredCuisines = splitCsv(cuisines, 20),
                            onboardingCompleted = true
                        )
                    )
                }
            ) {
                Text(if (isArabic) "حفظ التغييرات" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = { attemptClose() }) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text(if (isArabic) "تجاهل التغييرات؟" else "Discard changes?") },
            text = {
                Text(
                    if (isArabic) "لديك تعديلات غير محفوظة في ملفك الغذائي." else "You have unsaved changes in your profile."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        onDismiss()
                    }
                ) {
                    Text(if (isArabic) "تجاهل" else "Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text(if (isArabic) "متابعة التعديل" else "Keep Editing")
                }
            }
        )
    }
}
