package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.HumanReviewDecision
import com.example.data.model.RecipeDiffReviewItem
import com.example.data.model.RecipePublicationStatus
import com.example.data.model.RecipeReviewWorkflowEngine
import com.example.ui.components.GlassActionButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun AdminRecipeReviewDialog(
    items: List<RecipeDiffReviewItem>,
    isArabic: Boolean,
    reviewerEmail: String,
    onUpdateItem: (RecipeDiffReviewItem) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalGlassColors.current
    var filterDecision by remember { mutableStateOf<HumanReviewDecision?>(null) }
    var filterStatus by remember { mutableStateOf<RecipePublicationStatus?>(null) }
    var lastOutcomeMessage by remember { mutableStateOf<String?>(null) }

    val prioritized = remember(items, filterDecision, filterStatus) {
        items
            .filter { filterDecision == null || it.humanDecision == filterDecision }
            .filter { filterStatus == null || it.currentStatus == filterStatus }
            .sortedBy {
                when (it.currentStatus) {
                    RecipePublicationStatus.VERIFIED -> 0
                    RecipePublicationStatus.IMAGE_PENDING -> 1
                    RecipePublicationStatus.NUTRITION_PENDING -> 2
                    RecipePublicationStatus.NEEDS_REVIEW -> 3
                    RecipePublicationStatus.REJECTED -> 4
                }
            }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isArabic) "مراجعة التغييرات البشرية (${items.size})" else "Human Review Diff Workflow (${items.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isArabic) {
                        "مرتبة بالأكثر اكتمالاً أولاً • لا يمكن تجاوز بوابة الجودة"
                    } else {
                        "Sorted most complete first • Quality Gate cannot be bypassed"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = WarningAmber
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(500.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                lastOutcomeMessage?.let { msg ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(glass.accentSoft.copy(alpha = 0.4f))
                            .padding(8.dp)
                    ) {
                        Text(msg, style = MaterialTheme.typography.labelSmall, color = glass.textPrimary)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassChip(
                        label = if (isArabic) "الكل (${items.size})" else "All (${items.size})",
                        selected = filterDecision == null && filterStatus == null,
                        onClick = {
                            filterDecision = null
                            filterStatus = null
                        }
                    )
                    listOf(
                        RecipePublicationStatus.VERIFIED,
                        RecipePublicationStatus.IMAGE_PENDING,
                        RecipePublicationStatus.REJECTED
                    ).forEach { st ->
                        val c = items.count { it.currentStatus == st }
                        if (c > 0) {
                            GlassChip(
                                label = "${if (isArabic) st.arLabel else st.enLabel} ($c)",
                                selected = filterStatus == st,
                                onClick = { filterStatus = if (filterStatus == st) null else st }
                            )
                        }
                    }
                    HumanReviewDecision.entries.forEach { d ->
                        val c = items.count { it.humanDecision == d }
                        GlassChip(
                            label = "${if (isArabic) d.arLabel else d.enLabel} ($c)",
                            selected = filterDecision == d,
                            onClick = { filterDecision = if (filterDecision == d) null else d }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).testTag("admin_human_review_list"),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(prioritized, key = { it.id }) { item ->
                        ReviewDiffCard(
                            item = item,
                            isArabic = isArabic,
                            onApprove = { note ->
                                val res = RecipeReviewWorkflowEngine.applyHumanDecision(
                                    item = item,
                                    decision = HumanReviewDecision.APPROVED,
                                    reviewerEmail = reviewerEmail,
                                    note = note
                                )
                                onUpdateItem(res.updatedItem)
                                lastOutcomeMessage = if (isArabic) res.messageAr else res.messageEn
                            },
                            onReject = { note ->
                                val res = RecipeReviewWorkflowEngine.applyHumanDecision(
                                    item = item,
                                    decision = HumanReviewDecision.REJECTED,
                                    reviewerEmail = reviewerEmail,
                                    note = note
                                )
                                onUpdateItem(res.updatedItem)
                                lastOutcomeMessage = if (isArabic) res.messageAr else res.messageEn
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
private fun ReviewDiffCard(
    item: RecipeDiffReviewItem,
    isArabic: Boolean,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit
) {
    val glass = LocalGlassColors.current
    val context = LocalContext.current
    val inspectionMode = LocalInspectionMode.current
    var showFullSteps by remember(item.id) { mutableStateOf(false) }
    var reviewerNote by remember(item.id) { mutableStateOf(item.reviewerNote) }

    val drawableResId = remember(item.imagePreviewKey) {
        if (item.imagePreviewKey.isBlank()) {
            0
        } else {
            context.resources.getIdentifier(item.imagePreviewKey, "drawable", context.packageName)
        }
    }

    val badgeColor = when (item.currentStatus) {
        RecipePublicationStatus.VERIFIED -> SuccessGreen
        RecipePublicationStatus.REJECTED -> ErrorCoral
        else -> WarningAmber
    }

    GlassCard(
        elevated = false,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier.fillMaxWidth().testTag("review_diff_card_${item.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) item.titleAr else item.titleEn.ifBlank { item.titleAr },
                        style = MaterialTheme.typography.titleSmall,
                        color = glass.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${item.id} • ${item.originalStatus.name} → ${item.currentStatus.name} • ${if (isArabic) item.humanDecision.arLabel else item.humanDecision.enLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor
                    )
                }
            }

            if (drawableResId != 0) {
                val previewPainter = if (inspectionMode) painterResource(drawableResId) else null
                AsyncImage(
                    model = drawableResId,
                    contentDescription = if (isArabic) "معاينة صورة الطبق: ${item.titleAr}" else "Dish preview: ${item.titleEn}",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(10.dp))
                )
                Text(
                    text = if (isArabic) "صورة فريدة مُتحقَّق منها (أصل مُولّد بالذكاء الاصطناعي — Nawashef)" else "Verified unique dish asset (AI-generated editorial — Nawashef)",
                    style = MaterialTheme.typography.labelSmall,
                    color = SuccessGreen
                )
            } else {
                Text(
                    text = if (isArabic) "الصورة: مفقودة / عنصر نائب مشترك (محجوبة عن النشر)" else "Image: Missing / shared placeholder (blocked from publication)",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarningAmber
                )
            }

            if (item.validationFailures.isNotEmpty()) {
                Text(
                    text = (if (isArabic) "عوائق التحقق: " else "Validation blockers: ") + item.validationFailures.joinToString(", "),
                    style = MaterialTheme.typography.labelSmall,
                    color = ErrorCoral
                )
            }

            if (item.originalIngredients.isNotEmpty() || item.reconstructedIngredientsAr.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, glass.glassBorderTop.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                        .padding(6.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isArabic) "المكونات (الأصل ← المعاد بناؤها):" else "Ingredients (Original → Reconstructed):",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = glass.textPrimary
                        )
                        if (item.originalIngredients.isNotEmpty()) {
                            Text("- ${item.originalIngredients.joinToString("، ")}", style = MaterialTheme.typography.labelSmall, color = ErrorCoral)
                        }
                        if (item.reconstructedIngredientsAr.isNotEmpty()) {
                            val reconIng = if (isArabic) item.reconstructedIngredientsAr else item.reconstructedIngredientsEn
                            Text("+ ${reconIng.joinToString("، ")}", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                        }
                    }
                }
            }

            val rn = item.reconstructedNutrition
            val on = item.originalNutrition
            if (rn.calories != null || on.calories != null) {
                Text(
                    text = if (isArabic) {
                        "التغذية / حصة: ${on.calories ?: "-"} ← ${rn.calories ?: "-"} kcal • P:${rn.proteinG ?: "-"}g C:${rn.carbsG ?: "-"}g F:${rn.fatG ?: "-"}g • ألياف:${rn.fiberG ?: "-"}g سكر:${rn.sugarG ?: "-"}g مشبعة:${rn.saturatedFatG ?: "-"}g صوديوم:${rn.sodiumMg ?: "-"}mg"
                    } else {
                        "Nutrition/serving: ${on.calories ?: "-"} → ${rn.calories ?: "-"} kcal • P:${rn.proteinG ?: "-"}g C:${rn.carbsG ?: "-"}g F:${rn.fatG ?: "-"}g • Fib:${rn.fiberG ?: "-"}g Sug:${rn.sugarG ?: "-"}g Sat:${rn.saturatedFatG ?: "-"}g Na:${rn.sodiumMg ?: "-"}mg"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.textPrimary
                )
            }
            if (item.fdcIds.isNotEmpty()) {
                Text(
                    text = "USDA SR Legacy FDC IDs: ${item.fdcIds.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.textSecondary
                )
            }

            if (item.originalSteps.isNotEmpty() || item.reconstructedStepsAr.isNotEmpty()) {
                TextButton(
                    onClick = { showFullSteps = !showFullSteps },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = if (showFullSteps) {
                            if (isArabic) "إخفاء الخطوات التفصيلية" else "Hide step-by-step diff"
                        } else {
                            if (isArabic) {
                                "عرض الخطوات (${item.originalSteps.size} ← ${item.reconstructedStepsAr.size})"
                            } else {
                                "Inspect steps (${item.originalSteps.size} → ${item.reconstructedStepsEn.size})"
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.accent
                    )
                }
                if (showFullSteps) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, glass.glassBorderTop.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        item.originalSteps.forEachIndexed { idx, s ->
                            Text("- ${idx + 1}. $s", style = MaterialTheme.typography.labelSmall, color = ErrorCoral)
                        }
                        val reconSteps = if (isArabic) item.reconstructedStepsAr else item.reconstructedStepsEn
                        reconSteps.forEachIndexed { idx, s ->
                            Text("+ ${idx + 1}. $s", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = reviewerNote,
                onValueChange = { reviewerNote = it },
                label = { Text(if (isArabic) "ملاحظة المراجع (اختياري)" else "Reviewer note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("review_note_${item.id}")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GlassActionButton(
                    text = if (isArabic) "اعتماد" else "Approve",
                    onClick = { onApprove(reviewerNote.trim()) },
                    modifier = Modifier.weight(1f).testTag("approve_review_${item.id}")
                )
                GlassOutlinedButton(
                    text = if (isArabic) "رفض" else "Reject",
                    onClick = { onReject(reviewerNote.trim()) },
                    modifier = Modifier.weight(1f).testTag("reject_review_${item.id}")
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
