package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.FavoritesAnalysisSummary
import com.example.data.model.ThemeMode
import com.example.data.model.UserAccount
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date

private val Context.nawashefDataStore: DataStore<Preferences> by preferencesDataStore(name = "nawashef_settings")

data class LocalAppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ARABIC,
    val reducedMotion: Boolean = false,
    val reminderIntervalMinutes: Int = NotificationHelper.DEFAULT_REMINDER_INTERVAL_MINUTES
)

data class OnboardingDraft(
    val step: Int = 0,
    val detailedGoal: String = "",
    val nutritionGoal: String = "EAT_HEALTHY",
    val dietaryStyle: String = "BALANCED",
    val allergies: List<String> = emptyList(),
    val noKnownAllergies: Boolean = false,
    val favoriteFoods: List<String> = emptyList(),
    val dislikedFoods: List<String> = emptyList(),
    val preferredCuisines: List<String> = emptyList(),
    val activityLevel: String = "MODERATE",
    val age: String = "",
    val heightCm: String = "",
    val weightKg: String = "",
    val gender: String = "UNSPECIFIED",
    val conditionsText: String = "",
    val allowHealthDataInAi: Boolean = false
)

class UserPreferencesStore(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val languageKey = stringPreferencesKey("app_language")
    private val reducedMotionKey = booleanPreferencesKey("reduced_motion")
    private val reminderIntervalKey = androidx.datastore.preferences.core.intPreferencesKey("reminder_interval_minutes")
    private val recentSearchesKey = stringPreferencesKey("recent_searches_json")

    private fun draftKey(uid: String) = stringPreferencesKey("onboarding_draft_${uid.take(64)}")
    private fun onboardingCompletedKey(uid: String) = booleanPreferencesKey("onboarding_completed_${uid.take(64)}")

    val settingsFlow: Flow<LocalAppSettings> = context.nawashefDataStore.data.map { prefs ->
        val theme = ThemeMode.entries.firstOrNull { it.name == prefs[themeKey] } ?: ThemeMode.SYSTEM
        val lang = AppLanguage.entries.firstOrNull { it.name == prefs[languageKey] } ?: AppLanguage.ARABIC
        val reduced = prefs[reducedMotionKey] ?: false
        val interval = (prefs[reminderIntervalKey] ?: NotificationHelper.DEFAULT_REMINDER_INTERVAL_MINUTES).coerceAtLeast(5)
        LocalAppSettings(themeMode = theme, language = lang, reducedMotion = reduced, reminderIntervalMinutes = interval)
    }

    val recentSearchesFlow: Flow<List<String>> = context.nawashefDataStore.data.map { prefs ->
        val raw = prefs[recentSearchesKey] ?: return@map emptyList()
        try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                arr.optString(idx).trim().takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun addRecentSearch(query: String) {
        val clean = query.trim().take(80)
        if (clean.length < 2) return
        context.nawashefDataStore.edit { prefs ->
            val current = try {
                val arr = JSONArray(prefs[recentSearchesKey] ?: "[]")
                (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotBlank() } }
            } catch (_: Exception) {
                emptyList()
            }
            val updated = listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) }
            prefs[recentSearchesKey] = JSONArray(updated.take(10)).toString()
        }
    }

    suspend fun removeRecentSearch(query: String) {
        context.nawashefDataStore.edit { prefs ->
            val current = try {
                val arr = JSONArray(prefs[recentSearchesKey] ?: "[]")
                (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotBlank() } }
            } catch (_: Exception) {
                emptyList()
            }
            val updated = current.filterNot { it.equals(query.trim(), ignoreCase = true) }
            prefs[recentSearchesKey] = JSONArray(updated).toString()
        }
    }

    suspend fun clearRecentSearches() {
        context.nawashefDataStore.edit { prefs ->
            prefs.remove(recentSearchesKey)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.nawashefDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.nawashefDataStore.edit { prefs ->
            prefs[languageKey] = language.name
        }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.nawashefDataStore.edit { prefs ->
            prefs[reducedMotionKey] = enabled
        }
    }

    suspend fun setReminderIntervalMinutes(minutes: Int) {
        context.nawashefDataStore.edit { prefs ->
            prefs[reminderIntervalKey] = minutes.coerceAtLeast(5)
        }
    }

    suspend fun loadOnboardingDraft(uid: String): OnboardingDraft? {
        if (uid.isBlank()) return null
        val raw = context.nawashefDataStore.data.first()[draftKey(uid)] ?: return null
        return try {
            val obj = JSONObject(raw)
            fun jsonList(name: String): List<String> {
                val arr = obj.optJSONArray(name) ?: return emptyList()
                return (0 until arr.length()).mapNotNull { i ->
                    arr.optString(i).takeIf { it.isNotBlank() }
                }
            }
            OnboardingDraft(
                step = obj.optInt("step", 0).coerceIn(0, 7),
                detailedGoal = obj.optString("detailedGoal", ""),
                nutritionGoal = obj.optString("nutritionGoal", "EAT_HEALTHY"),
                dietaryStyle = obj.optString("dietaryStyle", "BALANCED"),
                allergies = jsonList("allergies"),
                noKnownAllergies = obj.optBoolean("noKnownAllergies", false),
                favoriteFoods = jsonList("favoriteFoods"),
                dislikedFoods = jsonList("dislikedFoods"),
                preferredCuisines = jsonList("preferredCuisines"),
                activityLevel = obj.optString("activityLevel", "MODERATE"),
                age = obj.optString("age", ""),
                heightCm = obj.optString("heightCm", ""),
                weightKg = obj.optString("weightKg", ""),
                gender = obj.optString("gender", "UNSPECIFIED"),
                conditionsText = obj.optString("conditionsText", ""),
                allowHealthDataInAi = obj.optBoolean("allowHealthDataInAi", false)
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveOnboardingDraft(uid: String, draft: OnboardingDraft) {
        if (uid.isBlank()) return
        val obj = JSONObject().apply {
            put("step", draft.step)
            put("detailedGoal", draft.detailedGoal)
            put("nutritionGoal", draft.nutritionGoal)
            put("dietaryStyle", draft.dietaryStyle)
            put("allergies", JSONArray(draft.allergies))
            put("noKnownAllergies", draft.noKnownAllergies)
            put("favoriteFoods", JSONArray(draft.favoriteFoods))
            put("dislikedFoods", JSONArray(draft.dislikedFoods))
            put("preferredCuisines", JSONArray(draft.preferredCuisines))
            put("activityLevel", draft.activityLevel)
            put("age", draft.age)
            put("heightCm", draft.heightCm)
            put("weightKg", draft.weightKg)
            put("gender", draft.gender)
            put("conditionsText", draft.conditionsText)
            put("allowHealthDataInAi", draft.allowHealthDataInAi)
        }
        context.nawashefDataStore.edit { prefs ->
            prefs[draftKey(uid)] = obj.toString()
        }
    }

    suspend fun clearOnboardingDraft(uid: String) {
        if (uid.isBlank()) return
        context.nawashefDataStore.edit { prefs ->
            prefs.remove(draftKey(uid))
        }
    }

    private fun completedSnapshotKey(uid: String) = stringPreferencesKey("completed_prefs_snapshot_${uid.take(64)}")

    suspend fun saveCompletedPreferencesSnapshot(uid: String, draft: OnboardingDraft) {
        if (uid.isBlank()) return
        val obj = JSONObject().apply {
            put("detailedGoal", draft.detailedGoal)
            put("nutritionGoal", draft.nutritionGoal)
            put("dietaryStyle", draft.dietaryStyle)
            put("allergies", JSONArray(draft.allergies))
            put("noKnownAllergies", draft.noKnownAllergies)
            put("favoriteFoods", JSONArray(draft.favoriteFoods))
            put("dislikedFoods", JSONArray(draft.dislikedFoods))
            put("preferredCuisines", JSONArray(draft.preferredCuisines))
            put("activityLevel", draft.activityLevel)
            put("age", draft.age)
            put("heightCm", draft.heightCm)
            put("weightKg", draft.weightKg)
            put("gender", draft.gender)
            put("conditionsText", draft.conditionsText)
            put("allowHealthDataInAi", draft.allowHealthDataInAi)
        }
        context.nawashefDataStore.edit { prefs ->
            prefs[completedSnapshotKey(uid)] = obj.toString()
        }
    }

    suspend fun loadCompletedPreferencesSnapshot(uid: String): OnboardingDraft? {
        if (uid.isBlank()) return null
        val raw = context.nawashefDataStore.data.first()[completedSnapshotKey(uid)] ?: return null
        return try {
            val obj = JSONObject(raw)
            fun jsonList(name: String): List<String> {
                val arr = obj.optJSONArray(name) ?: return emptyList()
                return (0 until arr.length()).mapNotNull { i ->
                    arr.optString(i).takeIf { it.isNotBlank() }
                }
            }
            OnboardingDraft(
                step = 7,
                detailedGoal = obj.optString("detailedGoal", ""),
                nutritionGoal = obj.optString("nutritionGoal", "EAT_HEALTHY"),
                dietaryStyle = obj.optString("dietaryStyle", "BALANCED"),
                allergies = jsonList("allergies"),
                noKnownAllergies = obj.optBoolean("noKnownAllergies", false),
                favoriteFoods = jsonList("favoriteFoods"),
                dislikedFoods = jsonList("dislikedFoods"),
                preferredCuisines = jsonList("preferredCuisines"),
                activityLevel = obj.optString("activityLevel", "MODERATE"),
                age = obj.optString("age", ""),
                heightCm = obj.optString("heightCm", ""),
                weightKg = obj.optString("weightKg", ""),
                gender = obj.optString("gender", "UNSPECIFIED"),
                conditionsText = obj.optString("conditionsText", ""),
                allowHealthDataInAi = obj.optBoolean("allowHealthDataInAi", false)
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun clearCompletedPreferencesSnapshot(uid: String) {
        if (uid.isBlank()) return
        context.nawashefDataStore.edit { prefs ->
            prefs.remove(completedSnapshotKey(uid))
        }
    }

    fun isOnboardingCompletedFlow(uid: String): Flow<Boolean> =
        context.nawashefDataStore.data.map { prefs ->
            if (uid.isBlank()) false else prefs[onboardingCompletedKey(uid)] ?: false
        }

    suspend fun setOnboardingCompleted(uid: String, completed: Boolean) {
        if (uid.isBlank()) return
        context.nawashefDataStore.edit { prefs ->
            prefs[onboardingCompletedKey(uid)] = completed
        }
    }

    private fun cachedAccountKey(uid: String) = stringPreferencesKey("cached_account_${uid.take(64)}")
    private fun cachedAnalysisKey(uid: String) = stringPreferencesKey("cached_analysis_${uid.take(64)}")

    suspend fun saveCachedAccountSnapshot(uid: String, account: UserAccount) {
        if (uid.isBlank()) return
        val obj = JSONObject().apply {
            put("userId", uid)
            put("email", account.email)
            put("displayName", account.displayName)
            put("photoUrl", account.photoUrl)
            put("coverUrl", account.coverUrl)
            if (account.age != null) put("age", account.age)
            if (account.heightCm != null) put("heightCm", account.heightCm)
            if (account.weightKg != null) put("weightKg", account.weightKg)
            put("gender", account.gender)
            put("nutritionGoal", account.nutritionGoal)
            put("detailedGoal", account.detailedGoal)
            put("activityLevel", account.activityLevel)
            put("dailyCalorieTarget", account.dailyCalorieTarget)
            put("dailyProteinTarget", account.dailyProteinTarget)
            put("dailyCarbsTarget", account.dailyCarbsTarget)
            put("dailyFatTarget", account.dailyFatTarget)
            put("dailyFiberTargetG", account.dailyFiberTargetG)
            put("dailyWaterTargetCups", account.dailyWaterTargetCups)
            put("bmr", account.bmr)
            put("tdee", account.tdee)
            put("allergies", JSONArray(account.allergies))
            put("healthConditions", JSONArray(account.healthConditions))
            put("favoriteFoods", JSONArray(account.favoriteFoods))
            put("avoidedFoods", JSONArray(account.avoidedFoods))
            put("preferredCuisines", JSONArray(account.preferredCuisines))
            put("dietaryStyle", account.dietaryStyle)
            put("notificationsEnabled", account.notificationsEnabled)
            put("waterRemindersEnabled", account.waterRemindersEnabled)
            put("mealRemindersEnabled", account.mealRemindersEnabled)
            put("allowHealthDataInAi", account.allowHealthDataInAi)
            put("onboardingCompleted", account.onboardingCompleted)
            put("onboardingStatus", account.onboardingStatus)
            put("analysisCompleted", account.analysisCompleted)
            put("analysisVersion", account.analysisVersion)
            put("analysisInputHash", account.analysisInputHash)
            put("analysisSummary", account.analysisSummary)
            put("lastAnalyzedAtMs", account.lastAnalyzedAt?.toDate()?.time ?: 0L)
            put("updatedAtMs", account.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
        }
        context.nawashefDataStore.edit { prefs ->
            prefs[cachedAccountKey(uid)] = obj.toString()
        }
    }

    suspend fun loadCachedAccountSnapshot(uid: String): UserAccount? {
        if (uid.isBlank()) return null
        val raw = context.nawashefDataStore.data.first()[cachedAccountKey(uid)] ?: return null
        return try {
            val obj = JSONObject(raw)
            fun jsonList(name: String): List<String> {
                val arr = obj.optJSONArray(name) ?: return emptyList()
                return (0 until arr.length()).mapNotNull { i ->
                    arr.optString(i).takeIf { it.isNotBlank() }
                }
            }
            val analyzedMs = obj.optLong("lastAnalyzedAtMs", 0L)
            val updatedMs = obj.optLong("updatedAtMs", 0L)
            UserAccount(
                userId = obj.optString("userId", uid),
                email = obj.optString("email", ""),
                displayName = obj.optString("displayName", ""),
                photoUrl = obj.optString("photoUrl", ""),
                coverUrl = obj.optString("coverUrl", ""),
                age = if (obj.has("age")) obj.optInt("age") else null,
                heightCm = if (obj.has("heightCm")) obj.optDouble("heightCm") else null,
                weightKg = if (obj.has("weightKg")) obj.optDouble("weightKg") else null,
                gender = obj.optString("gender", "UNSPECIFIED"),
                nutritionGoal = obj.optString("nutritionGoal", "EAT_HEALTHY"),
                detailedGoal = obj.optString("detailedGoal", ""),
                activityLevel = obj.optString("activityLevel", "MODERATE"),
                dailyCalorieTarget = obj.optInt("dailyCalorieTarget", 2000),
                dailyProteinTarget = obj.optInt("dailyProteinTarget", 100),
                dailyCarbsTarget = obj.optInt("dailyCarbsTarget", 250),
                dailyFatTarget = obj.optInt("dailyFatTarget", 65),
                dailyFiberTargetG = obj.optInt("dailyFiberTargetG", 28),
                dailyWaterTargetCups = obj.optInt("dailyWaterTargetCups", 8),
                bmr = obj.optInt("bmr", 0),
                tdee = obj.optInt("tdee", 0),
                allergies = jsonList("allergies"),
                healthConditions = jsonList("healthConditions"),
                favoriteFoods = jsonList("favoriteFoods"),
                avoidedFoods = jsonList("avoidedFoods"),
                preferredCuisines = jsonList("preferredCuisines"),
                dietaryStyle = obj.optString("dietaryStyle", "BALANCED"),
                notificationsEnabled = obj.optBoolean("notificationsEnabled", true),
                waterRemindersEnabled = obj.optBoolean("waterRemindersEnabled", true),
                mealRemindersEnabled = obj.optBoolean("mealRemindersEnabled", true),
                allowHealthDataInAi = obj.optBoolean("allowHealthDataInAi", false),
                onboardingCompleted = obj.optBoolean("onboardingCompleted", false),
                onboardingStatus = obj.optString("onboardingStatus", "not_started"),
                analysisCompleted = obj.optBoolean("analysisCompleted", false),
                analysisVersion = obj.optInt("analysisVersion", 0),
                analysisInputHash = obj.optString("analysisInputHash", ""),
                analysisSummary = obj.optString("analysisSummary", ""),
                lastAnalyzedAt = analyzedMs.takeIf { it > 0L }?.let { Timestamp(Date(it)) },
                updatedAt = updatedMs.takeIf { it > 0L }?.let { Timestamp(Date(it)) }
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveCachedAnalysisSummary(
        uid: String,
        summary: FavoritesAnalysisSummary,
        inputHash: String,
        version: Int,
        analyzedAtMs: Long = System.currentTimeMillis()
    ) {
        if (uid.isBlank()) return
        val obj = JSONObject().apply {
            put("preferenceSummary", summary.preferenceSummary)
            put("topIngredients", JSONArray(summary.topIngredients))
            put("suitableCuisines", JSONArray(summary.suitableCuisines))
            put("suggestedRecipes", JSONArray(summary.suggestedRecipes))
            put("healthyAlternatives", JSONArray(summary.healthyAlternatives))
            put("conflictWarnings", JSONArray(summary.conflictWarnings))
            put("hasRecordedData", summary.hasRecordedData)
            put("macroInsight", summary.macroInsight)
            put("timingPatterns", summary.timingPatterns)
            put("confidenceNote", summary.confidenceNote)
            put("inputHash", inputHash)
            put("version", version)
            put("analyzedAtMs", analyzedAtMs)
        }
        context.nawashefDataStore.edit { prefs ->
            prefs[cachedAnalysisKey(uid)] = obj.toString()
        }
    }

    data class CachedAnalysisRecord(
        val summary: FavoritesAnalysisSummary,
        val inputHash: String,
        val version: Int,
        val analyzedAtMs: Long
    )

    suspend fun loadCachedAnalysisSummary(uid: String): CachedAnalysisRecord? {
        if (uid.isBlank()) return null
        val raw = context.nawashefDataStore.data.first()[cachedAnalysisKey(uid)] ?: return null
        return try {
            val obj = JSONObject(raw)
            fun jsonList(name: String): List<String> {
                val arr = obj.optJSONArray(name) ?: return emptyList()
                return (0 until arr.length()).mapNotNull { i ->
                    arr.optString(i).takeIf { it.isNotBlank() }
                }
            }
            CachedAnalysisRecord(
                summary = FavoritesAnalysisSummary(
                    preferenceSummary = obj.optString("preferenceSummary", ""),
                    topIngredients = jsonList("topIngredients"),
                    suitableCuisines = jsonList("suitableCuisines"),
                    suggestedRecipes = jsonList("suggestedRecipes"),
                    healthyAlternatives = jsonList("healthyAlternatives"),
                    conflictWarnings = jsonList("conflictWarnings"),
                    hasRecordedData = obj.optBoolean("hasRecordedData", false),
                    macroInsight = obj.optString("macroInsight", ""),
                    timingPatterns = obj.optString("timingPatterns", ""),
                    confidenceNote = obj.optString("confidenceNote", "")
                ),
                inputHash = obj.optString("inputHash", ""),
                version = obj.optInt("version", 0),
                analyzedAtMs = obj.optLong("analyzedAtMs", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    data class PersistedCookingProgress(
        val recipeId: String,
        val recipeTitle: String,
        val stepIndex: Int,
        val remainingSeconds: Int,
        val servings: Int,
        val checkedIngredients: Set<Int>,
        val updatedAtMs: Long
    )

    private val cookingProgressKey = stringPreferencesKey("active_cooking_progress_json")

    suspend fun saveCookingProgress(progress: PersistedCookingProgress) {
        if (progress.recipeId.isBlank()) return
        val obj = JSONObject().apply {
            put("recipeId", progress.recipeId)
            put("recipeTitle", progress.recipeTitle)
            put("stepIndex", progress.stepIndex.coerceAtLeast(0))
            put("remainingSeconds", progress.remainingSeconds.coerceAtLeast(0))
            put("servings", progress.servings.coerceIn(1, 8))
            put("checkedIngredients", JSONArray(progress.checkedIngredients.toList()))
            put("updatedAtMs", progress.updatedAtMs)
        }
        context.nawashefDataStore.edit { prefs ->
            prefs[cookingProgressKey] = obj.toString()
        }
    }

    suspend fun loadCookingProgress(recipeId: String? = null): PersistedCookingProgress? {
        val raw = context.nawashefDataStore.data.first()[cookingProgressKey] ?: return null
        return try {
            val obj = JSONObject(raw)
            val savedId = obj.optString("recipeId", "")
            if (savedId.isBlank()) return null
            if (recipeId != null && savedId != recipeId) return null
            val checkedArr = obj.optJSONArray("checkedIngredients")
            val checkedSet = buildSet {
                if (checkedArr != null) {
                    for (i in 0 until checkedArr.length()) add(checkedArr.optInt(i))
                }
            }
            PersistedCookingProgress(
                recipeId = savedId,
                recipeTitle = obj.optString("recipeTitle", ""),
                stepIndex = obj.optInt("stepIndex", 0).coerceAtLeast(0),
                remainingSeconds = obj.optInt("remainingSeconds", 0).coerceAtLeast(0),
                servings = obj.optInt("servings", 1).coerceIn(1, 8),
                checkedIngredients = checkedSet,
                updatedAtMs = obj.optLong("updatedAtMs", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun clearCookingProgress() {
        context.nawashefDataStore.edit { prefs ->
            prefs.remove(cookingProgressKey)
        }
    }

    /**
     * Clears sensitive local session caches upon explicit sign-out.
     * Server-side Firestore account data, theme, and language preferences are preserved.
     */
    suspend fun clearSensitiveSessionState(uid: String) {
        context.nawashefDataStore.edit { prefs ->
            if (uid.isNotBlank()) {
                prefs.remove(draftKey(uid))
                prefs.remove(cachedAccountKey(uid))
                prefs.remove(cachedAnalysisKey(uid))
                prefs.remove(onboardingCompletedKey(uid))
                prefs.remove(completedSnapshotKey(uid))
            }
            prefs.remove(recentSearchesKey)
            prefs.remove(cookingProgressKey)
        }
    }
}
