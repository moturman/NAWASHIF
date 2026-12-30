package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PromoDashboardData
import com.example.ui.components.GlassActionButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.components.GlassTextField
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber

@Composable
fun AdminPromosTab(
    promoData: PromoDashboardData?,
    isArabic: Boolean,
    onRefreshPromos: (String) -> Unit,
    onCreatePromoCode: (code: String, campaignName: String, durationDays: Int, maxRedemptions: Int) -> Unit,
    onCreateBatchPromoCodes: (prefix: String, count: Int, campaignName: String, durationDays: Int) -> Unit,
    onTogglePromoActive: (code: String, active: Boolean) -> Unit,
    onExportPromoCsv: (String) -> Unit
) {
    val glass = LocalGlassColors.current
    var searchQuery by remember { mutableStateOf("") }
    var newCode by remember { mutableStateOf("NAWASHEF2M") }
    var campaignName by remember { mutableStateOf("NAWASHEF Launch 60d") }
    var durationDaysText by remember { mutableStateOf("60") }
    var maxRedemptionsText by remember { mutableStateOf("500") }
    var batchPrefix by remember { mutableStateOf("NW60") }
    var batchCountText by remember { mutableStateOf("10") }

    val stats = promoData?.stats
    val codes = promoData?.codes.orEmpty()
    val redemptions = promoData?.redemptions.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_promos_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Campaign Summary KPIs
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ConfirmationNumber,
                                contentDescription = null,
                                tint = glass.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isArabic) "إدارة الأكواد الترويجية" else "Promo Campaigns",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onExportPromoCsv(searchQuery) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_promos_export_csv_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = if (isArabic) "تصدير CSV" else "Export CSV",
                                    tint = glass.accent
                                )
                            }
                            IconButton(
                                onClick = { onRefreshPromos(searchQuery) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_promos_refresh_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = if (isArabic) "تحديث" else "Refresh",
                                    tint = glass.textSecondary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PromoKpiCell(
                            label = if (isArabic) "الأكواد" else "Codes",
                            value = (stats?.totalCodes ?: 0).toString()
                        )
                        PromoKpiCell(
                            label = if (isArabic) "مفعّلة" else "Active",
                            value = (stats?.activeCodes ?: 0).toString(),
                            valueColor = SuccessMint
                        )
                        PromoKpiCell(
                            label = if (isArabic) "معطّلة" else "Inactive",
                            value = (stats?.inactiveCodes ?: 0).toString(),
                            valueColor = WarningAmber
                        )
                        PromoKpiCell(
                            label = if (isArabic) "التفعيلات" else "Redemptions",
                            value = (stats?.totalRedemptions ?: 0).toString(),
                            valueColor = glass.accent
                        )
                    }
                }
            }
        }

        // Create Custom Promo Code
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isArabic) "إنشاء كود مخصص" else "Create Custom Code",
                        style = MaterialTheme.typography.titleSmall,
                        color = glass.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    GlassTextField(
                        value = newCode,
                        onValueChange = { newCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' } },
                        label = if (isArabic) "الكود (مثال: NAWASHEF2M)" else "Code (e.g. NAWASHEF2M)",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_promo_code_input")
                    )
                    GlassTextField(
                        value = campaignName,
                        onValueChange = { campaignName = it },
                        label = if (isArabic) "اسم الحملة" else "Campaign name",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_promo_campaign_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassTextField(
                            value = durationDaysText,
                            onValueChange = { durationDaysText = it.filter(Char::isDigit).take(3) },
                            label = if (isArabic) "المدة (أيام)" else "Duration (days)",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_promo_duration_input")
                        )
                        GlassTextField(
                            value = maxRedemptionsText,
                            onValueChange = { maxRedemptionsText = it.filter(Char::isDigit).take(6) },
                            label = if (isArabic) "الحد الأقصى (0=غير محدود)" else "Max uses (0=unlimited)",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_promo_max_uses_input")
                        )
                    }
                    GlassActionButton(
                        text = if (isArabic) "إنشاء وتفعيل الكود" else "Create & Activate Code",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            val days = durationDaysText.toIntOrNull()?.coerceIn(1, 365) ?: 60
                            val maxUses = maxRedemptionsText.toIntOrNull()?.coerceAtLeast(0) ?: 0
                            if (newCode.length >= 4) {
                                onCreatePromoCode(newCode, campaignName, days, maxUses)
                            }
                        },
                        testTag = "admin_promo_create_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Batch Generate Codes
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isArabic) "توليد دفعة أكواد عشوائية" else "Generate Batch Codes",
                        style = MaterialTheme.typography.titleSmall,
                        color = glass.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassTextField(
                            value = batchPrefix,
                            onValueChange = { batchPrefix = it.uppercase().filter(Char::isLetterOrDigit).take(12) },
                            label = if (isArabic) "البادئة" else "Prefix",
                            modifier = Modifier.weight(1f)
                        )
                        GlassTextField(
                            value = batchCountText,
                            onValueChange = { batchCountText = it.filter(Char::isDigit).take(3) },
                            label = if (isArabic) "العدد (1-100)" else "Count (1-100)",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    GlassOutlinedButton(
                        text = if (isArabic) "توليد دفعة" else "Generate Batch",
                        onClick = {
                            val count = batchCountText.toIntOrNull()?.coerceIn(1, 100) ?: 10
                            val days = durationDaysText.toIntOrNull()?.coerceIn(1, 365) ?: 60
                            onCreateBatchPromoCodes(batchPrefix, count, campaignName, days)
                        },
                        testTag = "admin_promo_batch_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Existing Codes
        item {
            Text(
                text = if (isArabic) "الأكواد المسجلة (${codes.size})" else "Promo Codes (${codes.size})",
                style = MaterialTheme.typography.titleSmall,
                color = glass.textPrimary,
                fontWeight = FontWeight.Bold
            )
        }
        if (codes.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isArabic) "لا توجد أكواد ترويجية محمّلة بعد. اضغط تحديث أو أنشئ كوداً جديداً." else "No promo codes loaded yet. Refresh or create your first code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                }
            }
        } else {
            items(codes, key = { it.code }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = glass.card,
                    border = BorderStroke(1.dp, glass.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.code,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (item.active) glass.accent else glass.textSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${item.campaignName} • ${item.durationDays}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val capText = if (item.maxRedemptions > 0) "${item.currentRedemptions}/${item.maxRedemptions}" else "${item.currentRedemptions}/∞"
                            Text(
                                text = if (isArabic) "الاستخدام: $capText" else "Uses: $capText",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textPrimary
                            )
                        }
                        Switch(
                            checked = item.active,
                            onCheckedChange = { checked -> onTogglePromoActive(item.code, checked) },
                            modifier = Modifier.testTag("admin_promo_toggle_${item.code}")
                        )
                    }
                }
            }
        }

        // Redemption Search & History
        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (isArabic) "سجل التفعيلات (${redemptions.size})" else "Redemption History (${redemptions.size})",
                style = MaterialTheme.typography.titleSmall,
                color = glass.textPrimary,
                fontWeight = FontWeight.Bold
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = if (isArabic) "ابحث بالكود أو البريد أو المعرف" else "Search by code, email, or UID",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_promo_search_input")
                )
                IconButton(
                    onClick = { onRefreshPromos(searchQuery) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_promo_search_button")
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = if (isArabic) "بحث" else "Search",
                        tint = glass.accent
                    )
                }
            }
        }
        items(redemptions, key = { it.id }) { red ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = glass.bgTop.copy(alpha = 0.55f),
                border = BorderStroke(0.8.dp, glass.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = red.code,
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = red.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (red.status.equals("ACTIVE", true)) SuccessMint else ErrorCoral
                        )
                    }
                    Text(
                        text = red.userEmail.ifBlank { red.userId },
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${red.durationDays}d • ${red.redeemedAtIso.take(10)} → ${red.expiresAtIso.take(10)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PromoKpiCell(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color? = null
) {
    val glass = LocalGlassColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = valueColor ?: glass.textPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = glass.textSecondary
        )
    }
}
