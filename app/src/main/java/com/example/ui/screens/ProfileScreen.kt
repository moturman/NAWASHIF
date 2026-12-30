package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import com.example.ui.components.ProfileDrawerAction
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.firebase.AdminDashboardStats
import com.example.data.firebase.PayTabsCheckoutResponse
import com.example.data.model.AdminRole
import com.example.data.model.AppLanguage
import com.example.data.model.AuditLog
import com.example.data.model.CommunityPost
import com.example.data.model.DietaryStyleOption
import com.example.data.model.DiscoveryRecipe
import com.example.data.model.FavoritesAnalysisSummary
import com.example.data.model.FollowEdge
import com.example.data.model.MealEntry
import com.example.data.model.ModerationReport
import com.example.data.model.NawashefHelpers
import com.example.data.model.NutritionGoal
import com.example.data.model.PaymentTransaction
import com.example.data.model.PublicProfile
import com.example.data.model.RecipeCookingHelp
import com.example.data.model.SavedRecipe
import com.example.data.model.SubscriptionRecord
import com.example.data.model.ThemeMode
import com.example.data.model.UserAccount
import com.example.data.model.toDiscoveryRecipe
import com.example.ui.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.components.GlassSkeletonCard
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalIsArabic
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NawashefMotion
import com.example.ui.theme.NawashefPalette
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.cinematicCardExpand
import com.example.ui.theme.scrollParallax

@Composable
fun ProfileScreen(
    currentUserId: String,
    userState: UiState<UserAccount?>,
    mealsState: UiState<List<MealEntry>> = UiState.Success(emptyList()),
    savedRecipesState: UiState<List<SavedRecipe>> = UiState.Success(emptyList()),
    followsState: UiState<List<FollowEdge>>,
    publicProfilesState: UiState<List<PublicProfile>> = UiState.Success(emptyList()),
    postsState: UiState<List<CommunityPost>>,
    subscriptionState: UiState<SubscriptionRecord?>,
    onToggleFollow: (String, Boolean) -> Unit = { _, _ -> },
    paymentTransactionsState: UiState<List<PaymentTransaction>> = UiState.Success(emptyList()),
    favoritesAnalysisState: UiState<FavoritesAnalysisSummary>? = null,
    themeMode: ThemeMode,
    language: AppLanguage,
    reducedMotion: Boolean,
    isAdmin: Boolean,
    adminStats: AdminDashboardStats?,
    adminReports: List<ModerationReport>,
    adminAuditLogs: List<AuditLog>,
    adminTransactions: List<PaymentTransaction>,
    payTabsCheckout: PayTabsCheckoutResponse? = null,
    exportedJson: String?,
    shortcutSignal: Pair<Long, com.example.ui.components.NavShortcutAction>? = null,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onSaveProfile: (UserAccount) -> Unit,
    onUploadProfileImage: (Bitmap, Boolean, UserAccount) -> Unit,
    onDeleteSavedRecipe: (String) -> Unit = {},
    onLogRecipeAsMeal: (SavedRecipe) -> Unit = {},
    onRunFavoritesAnalysis: (UserAccount, List<SavedRecipe>) -> Unit = { _, _ -> },
    onOpenFavoritesAnalysis: () -> Unit = {},
    onOpenSubscriptionScreen: () -> Unit = {},
    onOpenPerformance: () -> Unit = {},
    onOpenEditPreferences: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenCommunity: () -> Unit = {},
    onExportData: () -> Unit,
    onClearExport: () -> Unit,
    onDeleteAccount: () -> Unit,
    onStartCheckout: (String) -> Unit = {},
    onVerifyPayment: (String) -> Unit = {},
    onCancelSubscription: () -> Unit = {},
    onClearCheckout: () -> Unit = {},
    onLoadAdminPanel: () -> Unit,
    onResolveReport: (ModerationReport, Boolean, String) -> Unit,
    adminRole: AdminRole = if (isAdmin) AdminRole.ADMIN else AdminRole.MEMBER,
    onOpenAdminCenter: () -> Unit = {},
    recipeHelpState: UiState<RecipeCookingHelp>? = null,
    onLoadRecipeHelp: (DiscoveryRecipe) -> Unit = {},
    onClearRecipeHelp: () -> Unit = {},
    onAskShifoAboutRecipe: ((DiscoveryRecipe) -> Unit)? = null,
    onCheckUsername: (suspend (String) -> Result<Boolean>)? = null,
    drawerActionSignal: Pair<Long, ProfileDrawerAction>? = null
) {
    val context = LocalContext.current
    val glass = LocalGlassColors.current
    val isArabic = LocalIsArabic.current

    val account = (userState as? UiState.Success)?.data
    val subscription = (subscriptionState as? UiState.Success)?.data
    val follows = (followsState as? UiState.Success)?.data.orEmpty()
    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    val meals = (mealsState as? UiState.Success)?.data.orEmpty()
    val savedRecipes = (savedRecipesState as? UiState.Success)?.data.orEmpty()

    val followersCount = follows.count { it.targetId == currentUserId }
    val followingCount = follows.count { it.followerId == currentUserId }
    val myAllItems = remember(posts, currentUserId) { posts.filter { it.authorId == currentUserId } }
    val mySharedRecipes = remember(myAllItems) { myAllItems.filter { it.isSharedRecipe } }
    val myPublicPosts = remember(myAllItems) { myAllItems.filterNot { it.isSharedRecipe } }
    val myPhotoPosts = remember(myAllItems) { myAllItems.filter { it.imageUrl.isNotBlank() } }
    val myPostsCount = myPublicPosts.size
    val mySharedRecipesCount = mySharedRecipes.size
    val savedRecipesCount = savedRecipes.size

    var selectedProfileTab by remember { mutableIntStateOf(0) } // 0 = Posts, 1 = Shared Recipes, 2 = Photos
    var socialSheetInitialTab by remember { mutableStateOf<Int?>(null) } // 0 = Followers, 1 = Following
    var contentSheetMode by remember { mutableStateOf<String?>(null) } // "POSTS" | "RECIPES"
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showSavedRecipesSheet by remember { mutableStateOf(false) }
    var showMealHistorySheet by remember { mutableStateOf(false) }
    var showLegalSheet by remember { mutableStateOf(false) }
    var showAdminSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pendingUploadIsCover by remember { mutableStateOf(false) }
    var pendingPreviewUpload by remember { mutableStateOf<Pair<Bitmap, Boolean>?>(null) }
    var selectedSavedRecipeForSheet by remember { mutableStateOf<SavedRecipe?>(null) }

    androidx.compose.runtime.LaunchedEffect(shortcutSignal) {
        when (shortcutSignal?.second) {
            com.example.ui.components.NavShortcutAction.PROFILE_EDIT -> showEditProfileDialog = true
            com.example.ui.components.NavShortcutAction.PROFILE_PREFERENCES -> onOpenEditPreferences()
            com.example.ui.components.NavShortcutAction.PROFILE_SUBSCRIPTION -> onOpenSubscriptionScreen()
            else -> Unit
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val bmp = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            } catch (_: Exception) { null }
            if (bmp != null) {
                pendingPreviewUpload = bmp to pendingUploadIsCover
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(drawerActionSignal) {
        when (drawerActionSignal?.second) {
            ProfileDrawerAction.EDIT_PROFILE -> showEditProfileDialog = true
            ProfileDrawerAction.CHANGE_AVATAR -> {
                pendingUploadIsCover = false
                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            ProfileDrawerAction.CHANGE_COVER -> {
                pendingUploadIsCover = true
                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            ProfileDrawerAction.OPEN_LEGAL -> showLegalSheet = true
            ProfileDrawerAction.OPEN_NUTRITION_GOALS -> onOpenEditPreferences()
            null -> Unit
        }
    }

    val listState = rememberLazyListState()
    val coverScrollPx: () -> Float = {
        if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 360f
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (userState is UiState.Loading) {
            item { GlassSkeletonCard(height = 220.dp) }
        } else if (account != null) {
            val isPremium = (subscription?.status ?: account.subscriptionStatus) == "ACTIVE"
            val customUsername = NawashefHelpers.normalizeUsername(account.username)
            val goal = NutritionGoal.fromRaw(account.nutritionGoal)
            val dietStyle = DietaryStyleOption.fromRaw(account.dietaryStyle)

            // 1. Instagram-Style Profile Header with Changeable Banner + Avatar Row beside 4 Counters
            item {
                GlassCard(
                    elevated = true,
                    selectedGlow = isPremium,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Changeable Banner / Cover Photo
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp)
                                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                                .background(Brush.horizontalGradient(listOf(DeepNavy, NavyBlue, PrimaryBlue)))
                                .clickable {
                                    pendingUploadIsCover = true
                                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                        ) {
                            if (account.coverUrl.isNotBlank()) {
                                AsyncImage(
                                    model = account.coverUrl,
                                    contentDescription = if (isArabic) "صورة الغلاف" else "Cover photo",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .scrollParallax(scrollOffsetPx = coverScrollPx, factor = 0.25f, maxShiftPx = 42f),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                DeepNavy.copy(alpha = 0.32f),
                                                DeepNavy.copy(alpha = 0.14f),
                                                DeepNavy.copy(alpha = 0.42f)
                                            )
                                        )
                                    )
                            )
                            IconButton(
                                onClick = onOpenDrawer,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(DeepNavy.copy(alpha = 0.72f))
                                    .border(1.dp, PureWhite.copy(alpha = 0.22f), CircleShape)
                                    .testTag("profile_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = if (isArabic) "القائمة الجانبية" else "Open menu",
                                    tint = PureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Instagram Row: Avatar (start) beside 4 Counters (end)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Avatar with Instagram gradient ring + camera badge
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .graphicsLayer {
                                            if (!reducedMotion) {
                                                val shift = (coverScrollPx() / 280f).coerceIn(0f, 1f)
                                                val s = 1f - shift * 0.06f
                                                scaleX = s
                                                scaleY = s
                                            }
                                        }
                                        .clickable {
                                            pendingUploadIsCover = false
                                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        }
                                        .testTag("change_avatar_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(glass.accent, NawashefPalette.ChartGreen, glass.gold)
                                                )
                                            )
                                            .padding(3.dp)
                                            .clip(CircleShape)
                                            .background(glass.glassSurfaceElevated)
                                            .border(2.dp, glass.glassSurfaceElevated, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (account.photoUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = account.photoUrl,
                                                contentDescription = account.displayName,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Icon(
                                                Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = glass.accent,
                                                modifier = Modifier.size(38.dp)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(PrimaryBlue)
                                            .border(2.dp, glass.glassSurfaceElevated, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.CameraAlt,
                                            contentDescription = if (isArabic) "تغيير الصورة الشخصية" else "Change avatar",
                                            tint = PureWhite,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }

                                // 3 Real Counters aligned beside avatar (Posts, Followers, Following)
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProfileMetric(
                                        label = if (isArabic) "منشورات" else "Posts",
                                        value = myPostsCount,
                                        testTag = "profile_metric_posts",
                                        onClick = { contentSheetMode = "POSTS" }
                                    )
                                    ProfileMetric(
                                        label = if (isArabic) "متابِع" else "Followers",
                                        value = followersCount,
                                        testTag = "profile_metric_followers",
                                        onClick = { socialSheetInitialTab = 0 }
                                    )
                                    ProfileMetric(
                                        label = if (isArabic) "متابَعة" else "Following",
                                        value = followingCount,
                                        testTag = "profile_metric_following",
                                        onClick = { socialSheetInitialTab = 1 }
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Start-aligned Instagram Bio Block (NO email fallback handle ever shown!)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = account.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isPremium) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = if (isArabic) "عضو مميز موثق" else "Verified Premium Member",
                                        tint = SkyBlue,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .testTag("profile_verified_badge")
                                    )
                                }
                            }

                            if (customUsername.isNotBlank()) {
                                Text(
                                    text = "@$customUsername",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = glass.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                TextButton(
                                    onClick = { showEditProfileDialog = true },
                                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("profile_add_username_prompt")
                                ) {
                                    Text(
                                        text = if (isArabic) "+ أضف اسم مستخدم خاص (@username)" else "+ Claim a unique @username",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.accent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Text(
                                text = if (isArabic) "${goal.arLabel} • ${dietStyle.arLabel}" else "${goal.enLabel} • ${dietStyle.enLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )

                            Spacer(Modifier.height(10.dp))

                            // Upgrade / Active Premium sleek badge (edit profile & cover live cleanly in side menu)
                            GlassChip(
                                label = if (isPremium) {
                                    "Nawashef Premium 👑"
                                } else {
                                    if (isArabic) "الباقة المجانية • ترقية لبريميوم" else "Free Plan • Upgrade to Premium"
                                },
                                selected = isPremium,
                                onClick = onOpenSubscriptionScreen,
                                modifier = Modifier.testTag("profile_subscription_chip")
                            )
                        }
                    }
                }
            }

            // 2. Instagram-Style 3-Tab Showcase Grid (Posts / Recipes / Photos)
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .cinematicCardExpand(),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileShowcaseTabButton(
                            label = if (isArabic) "المنشورات" else "Posts",
                            icon = Icons.Rounded.GridView,
                            selected = selectedProfileTab == 0,
                            onClick = { selectedProfileTab = 0 },
                            testTag = "profile_tab_posts",
                            modifier = Modifier.weight(1f)
                        )
                        ProfileShowcaseTabButton(
                            label = if (isArabic) "الوصفات" else "Recipes",
                            icon = Icons.Rounded.Restaurant,
                            selected = selectedProfileTab == 1,
                            onClick = { selectedProfileTab = 1 },
                            testTag = "profile_tab_recipes",
                            modifier = Modifier.weight(1f)
                        )
                        ProfileShowcaseTabButton(
                            label = if (isArabic) "الصور" else "Photos",
                            icon = Icons.Rounded.PhotoLibrary,
                            selected = selectedProfileTab == 2,
                            onClick = { selectedProfileTab = 2 },
                            testTag = "profile_tab_photos",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f))
                    Spacer(Modifier.height(8.dp))

                    AnimatedContent(
                        targetState = selectedProfileTab,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                val dir = if (targetState > initialState) 1 else -1
                                (fadeIn(tween(NawashefMotion.NAV_MS, easing = NawashefMotion.CinematicEaseOut)) +
                                    slideInHorizontally(tween(NawashefMotion.NAV_MS, easing = NawashefMotion.CinematicEaseOut)) {
                                        (it * 0.14f * dir).toInt()
                                    }) togetherWith
                                    (fadeOut(tween(NawashefMotion.MICRO_MS)) +
                                        slideOutHorizontally(tween(NawashefMotion.MICRO_MS)) {
                                            (-it * 0.08f * dir).toInt()
                                        })
                            }
                        },
                        label = "profileShowcaseTab"
                    ) { tab ->
                        if (tab == 0) {
                            if (myPublicPosts.isEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.GridView, contentDescription = null, tint = glass.accent, modifier = Modifier.size(34.dp))
                                    Text(
                                        text = if (isArabic) "لا توجد منشورات عامة بعد" else "No public posts yet",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = glass.textSecondary
                                    )
                                    GlassOutlinedButton(
                                        text = if (isArabic) "استكشاف المجتمع" else "Explore Community",
                                        onClick = onOpenCommunity
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    myPublicPosts.take(12).chunked(3).forEach { rowItems ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            rowItems.forEach { post ->
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(glass.accentSoft.copy(alpha = 0.50f))
                                                        .border(1.dp, glass.glassBorderBottom.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                                        .clickable { contentSheetMode = "POSTS" }
                                                ) {
                                                    if (post.imageUrl.isNotBlank()) {
                                                        AsyncImage(
                                                            model = post.imageUrl,
                                                            contentDescription = post.content.take(40),
                                                            modifier = Modifier.fillMaxSize(),
                                                            contentScale = ContentScale.Crop
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(
                                                                    Brush.verticalGradient(
                                                                        listOf(DeepNavy.copy(alpha = 0f), DeepNavy.copy(alpha = 0.65f))
                                                                    )
                                                                )
                                                        )
                                                    }
                                                    Column(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .padding(7.dp)
                                                    ) {
                                                        Text(
                                                            text = post.content.take(28),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 11.sp,
                                                            color = if (post.imageUrl.isNotBlank()) PureWhite else glass.textPrimary,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "♥ ${post.likesCount}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 10.sp,
                                                            color = if (post.imageUrl.isNotBlank()) PureWhite.copy(alpha = 0.9f) else glass.accent
                                                        )
                                                    }
                                                }
                                            }
                                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }
                                }
                            }
                        } else if (tab == 1) {
                            if (mySharedRecipes.isEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = glass.accent, modifier = Modifier.size(34.dp))
                                    Text(
                                        text = if (isArabic) "لم تشارك أي وصفات عامة بعد" else "No shared recipes yet",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = glass.textSecondary
                                    )
                                    GlassOutlinedButton(
                                        text = if (isArabic) "شارك وصفة" else "Share Recipe",
                                        onClick = onOpenCommunity
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    mySharedRecipes.take(12).chunked(3).forEach { rowItems ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            rowItems.forEach { rec ->
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(NawashefPalette.ChartGreen.copy(alpha = 0.16f))
                                                        .border(1.dp, NawashefPalette.ChartGreen.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                                        .clickable { contentSheetMode = "RECIPES" }
                                                ) {
                                                    if (rec.imageUrl.isNotBlank()) {
                                                        AsyncImage(
                                                            model = rec.imageUrl,
                                                            contentDescription = rec.recipeTitle,
                                                            modifier = Modifier.fillMaxSize(),
                                                            contentScale = ContentScale.Crop
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(
                                                                    Brush.verticalGradient(
                                                                        listOf(DeepNavy.copy(alpha = 0f), DeepNavy.copy(alpha = 0.7f))
                                                                    )
                                                                )
                                                        )
                                                    }
                                                    Column(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .padding(7.dp)
                                                    ) {
                                                        Text(
                                                            text = rec.recipeTitle.ifBlank { rec.content.take(28) },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 11.sp,
                                                            color = if (rec.imageUrl.isNotBlank()) PureWhite else glass.textPrimary,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = rec.mealCalories?.let { "$it kcal" } ?: if (isArabic) "وصفة" else "Recipe",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 10.sp,
                                                            color = if (rec.imageUrl.isNotBlank()) PureWhite.copy(alpha = 0.9f) else NawashefPalette.ChartGreen
                                                        )
                                                    }
                                                }
                                            }
                                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }
                                }
                            }
                        } else {
                            if (myPhotoPosts.isEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = glass.accent, modifier = Modifier.size(34.dp))
                                    Text(
                                        text = if (isArabic) "لا توجد صور وجبات منشورة بعد" else "No uploaded meal photos yet",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = glass.textSecondary
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    myPhotoPosts.take(15).chunked(3).forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            rowItems.forEach { post ->
                                                AsyncImage(
                                                    model = post.imageUrl,
                                                    contentDescription = post.content.take(40),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { contentSheetMode = "POSTS" },
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Account settings, edit profile, banner/avatar actions, preferences, privacy & info live inside the side menu (hamburger icon).
        }
    }

    pendingPreviewUpload?.let { (bitmap, isCover) ->
        AlertDialog(
            onDismissRequest = { pendingPreviewUpload = null },
            title = {
                Text(
                    if (isCover) {
                        if (isArabic) "معاينة صورة الغلاف" else "Preview Cover Photo"
                    } else {
                        if (isArabic) "معاينة الصورة الشخصية" else "Preview Profile Avatar"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Upload Preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Text(
                        text = if (isArabic) {
                            "يتم التحقق من الصورة وإزالة بيانات الموقع (EXIF) على الخادم قبل الحفظ."
                        } else {
                            "Image dimensions are validated and EXIF metadata is stripped server-side before saving."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (account != null) {
                            onUploadProfileImage(bitmap, isCover, account)
                        }
                        pendingPreviewUpload = null
                    }
                ) {
                    Text(if (isArabic) "رفع وحفظ" else "Confirm Upload")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPreviewUpload = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    if (showEditProfileDialog && account != null) {
        EditProfileDialog(
            account = account,
            isArabic = isArabic,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                onSaveProfile(updated)
                showEditProfileDialog = false
            },
            onCheckUsername = onCheckUsername
        )
    }

    if (showSavedRecipesSheet) {
        SavedRecipesBottomSheet(
            recipes = savedRecipes,
            isArabic = isArabic,
            onLogRecipeAsMeal = { recipe ->
                onLogRecipeAsMeal(recipe)
                showSavedRecipesSheet = false
            },
            onDeleteRecipe = onDeleteSavedRecipe,
            onSelectRecipe = { recipe ->
                showSavedRecipesSheet = false
                selectedSavedRecipeForSheet = recipe
            },
            onDismiss = { showSavedRecipesSheet = false }
        )
    }

    selectedSavedRecipeForSheet?.let { saved ->
        RecipeDetailsBottomSheet(
            recipe = saved.toDiscoveryRecipe(isArabic),
            userAllergies = account?.allergies.orEmpty(),
            recipeHelpState = recipeHelpState,
            isArabic = isArabic,
            isGuest = account == null,
            isSaved = true,
            onSave = {
                onClearRecipeHelp()
                selectedSavedRecipeForSheet = null
            },
            onLogAsMeal = {
                onLogRecipeAsMeal(saved)
                onClearRecipeHelp()
                selectedSavedRecipeForSheet = null
            },
            onLoadRecipeHelp = onLoadRecipeHelp,
            onAskShifoAboutRecipe = if (onAskShifoAboutRecipe != null) {
                { rec ->
                    onClearRecipeHelp()
                    selectedSavedRecipeForSheet = null
                    onAskShifoAboutRecipe(rec)
                }
            } else null,
            onDismiss = {
                onClearRecipeHelp()
                selectedSavedRecipeForSheet = null
            }
        )
    }

    if (showMealHistorySheet) {
        MealHistoryBottomSheet(
            meals = meals,
            isArabic = isArabic,
            onDismiss = { showMealHistorySheet = false }
        )
    }

    if (showLegalSheet) {
        LegalAndPrivacyBottomSheet(isArabic = isArabic, onDismiss = { showLegalSheet = false })
    }

    if (showAdminSheet && isAdmin) {
        AdminDashboardSheet(
            isArabic = isArabic,
            stats = adminStats,
            reports = adminReports,
            auditLogs = adminAuditLogs,
            transactions = adminTransactions,
            onLoadData = onLoadAdminPanel,
            onResolveReport = onResolveReport,
            onDismiss = { showAdminSheet = false }
        )
    }

    if (!exportedJson.isNullOrBlank()) {
        ExportedDataDialog(jsonText = exportedJson, isArabic = isArabic, onDismiss = onClearExport)
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (isArabic) "تأكيد حذف الحساب" else "Confirm Account Deletion") },
            text = {
                Text(
                    if (isArabic) {
                        "سيتم حذف ملفك الشخصي ووجباتك وسجلاتك ووصفاتك ومنشوراتك بشكل دائم عبر الخادم."
                    } else {
                        "Your profile, meals, hydration logs, recipes, and posts will be permanently deleted server-side."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    }
                ) {
                    Text(if (isArabic) "حذف نهائي" else "Delete", color = glass.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    socialSheetInitialTab?.let { initialTab ->
        FollowersFollowingSheet(
            targetUserId = currentUserId,
            initialTab = initialTab,
            currentUserId = currentUserId,
            followsState = followsState,
            publicProfilesState = publicProfilesState,
            postsState = postsState,
            isArabic = isArabic,
            onToggleFollow = onToggleFollow,
            onDismiss = { socialSheetInitialTab = null }
        )
    }

    contentSheetMode?.let { mode ->
        val isRecipeMode = mode == "RECIPES"
        UserContentListSheet(
            title = if (isRecipeMode) {
                if (isArabic) "وصفاتي المشاركة (${mySharedRecipes.size})" else "Shared Recipes (${mySharedRecipes.size})"
            } else {
                if (isArabic) "منشوراتي العامة (${myPublicPosts.size})" else "Public Posts (${myPublicPosts.size})"
            },
            items = if (isRecipeMode) mySharedRecipes else myPublicPosts,
            isRecipeMode = isRecipeMode,
            isLoading = postsState is UiState.Loading,
            errorMessage = (postsState as? UiState.Error)?.message,
            isArabic = isArabic,
            onOpenCommunity = onOpenCommunity,
            onDismiss = { contentSheetMode = null }
        )
    }
}

@Composable
private fun ProfileMetric(
    label: String,
    value: Int,
    testTag: String = "",
    onClick: (() -> Unit)? = null
) {
    val glass = LocalGlassColors.current
    val reducedMotion = LocalReducedMotion.current
    val animatedValue by animateIntAsState(
        targetValue = value,
        animationSpec = NawashefMotion.progressSpec(reducedMotion),
        label = "profileMetric_$label"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    ) {
        Text(
            text = animatedValue.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = glass.textPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            color = glass.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileHubRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val glass = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(glass.accentSoft.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = glass.accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = glass.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = glass.textSecondary
        )
    }
}

@Composable
private fun ProfileShowcaseTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val glass = LocalGlassColors.current
    val reducedMotion = LocalReducedMotion.current
    val indicatorFraction by animateFloatAsState(
        targetValue = if (selected) 0.62f else 0f,
        animationSpec = NawashefMotion.liquidMorphSpec(reducedMotion),
        label = "profileTabBar_$label"
    )
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) glass.accent else glass.textSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) glass.textPrimary else glass.textSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(indicatorFraction)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(PrimaryBlue)
        )
    }
}

