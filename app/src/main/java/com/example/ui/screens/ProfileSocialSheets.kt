package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CommunityPost
import com.example.data.model.FollowEdge
import com.example.data.model.PublicProfile
import com.example.ui.UiState
import com.example.ui.components.GlassActionButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassOutlinedButton
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import com.example.data.model.NawashefHelpers
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.NawashefPalette
import com.example.ui.theme.NavyBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.TurquoiseAccent
import com.example.ui.theme.TurquoiseBright

private const val SOCIAL_PAGE_SIZE = 15

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FollowersFollowingSheet(
    targetUserId: String,
    initialTab: Int, // 0 = Followers, 1 = Following
    currentUserId: String,
    followsState: UiState<List<FollowEdge>>,
    publicProfilesState: UiState<List<PublicProfile>>,
    postsState: UiState<List<CommunityPost>>,
    isArabic: Boolean,
    onToggleFollow: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalGlassColors.current
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var visibleLimit by remember(activeTab) { mutableIntStateOf(SOCIAL_PAGE_SIZE) }
    var inspectingProfileId by remember { mutableStateOf<String?>(null) }

    val follows = (followsState as? UiState.Success)?.data.orEmpty()
    val profiles = (publicProfilesState as? UiState.Success)?.data.orEmpty()
    val profilesById = remember(profiles) { profiles.associateBy { it.userId } }
    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()

    val myFollowingIds = remember(follows, currentUserId) {
        follows.filter { it.followerId == currentUserId }.map { it.targetId }.toSet()
    }
    val followerIds = remember(follows, targetUserId) {
        follows.filter { it.targetId == targetUserId }.map { it.followerId }.distinct()
    }
    val followingIds = remember(follows, targetUserId) {
        follows.filter { it.followerId == targetUserId }.map { it.targetId }.distinct()
    }
    val currentIds = if (activeTab == 0) followerIds else followingIds
    val pageIds = currentIds.take(visibleLimit)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("followers_following_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(glass.glassSurface)
                    .border(1.dp, glass.glassBorderBottom, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SocialSheetTabPill(
                    label = if (isArabic) "المتابعون (${followerIds.size})" else "Followers (${followerIds.size})",
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    testTag = "social_sheet_tab_followers",
                    modifier = Modifier.weight(1f)
                )
                SocialSheetTabPill(
                    label = if (isArabic) "المتابَعة (${followingIds.size})" else "Following (${followingIds.size})",
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    testTag = "social_sheet_tab_following",
                    modifier = Modifier.weight(1f)
                )
            }

            when {
                followsState is UiState.Loading || publicProfilesState is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = TurquoiseBright)
                    }
                }
                followsState is UiState.Error -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = followsState.message,
                            color = glass.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                publicProfilesState is UiState.Error -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = publicProfilesState.message,
                            color = glass.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                currentIds.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Group, contentDescription = null, tint = glass.accent, modifier = Modifier.size(38.dp))
                        Text(
                            text = if (activeTab == 0) {
                                if (isArabic) "لا يوجد متابعون حتى الآن." else "No followers yet."
                            } else {
                                if (isArabic) "لا تتابع أي مستخدم حالياً." else "Not following anyone yet."
                            },
                            color = glass.textSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(pageIds, key = { it }) { uid ->
                            val profile = profilesById[uid]
                            val isSelf = uid == currentUserId
                            val isFollowingThis = uid in myFollowingIds
                            val isVerified = profile?.subscriptionTier in listOf("MONTHLY", "YEARLY")
                            GlassCard(
                                onClick = { inspectingProfileId = uid },
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("social_user_row_$uid")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (profile != null && profile.avatarUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = profile.avatarUrl,
                                                contentDescription = profile.displayName,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(glass.accentSoft),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Person, contentDescription = null, tint = glass.accent)
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = profile?.displayName?.ifBlank { null }
                                                        ?: if (isArabic) "عضو نواشف" else "Nawashef Member",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = glass.textPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (isVerified) {
                                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                            if (profile != null && profile.bio.isNotBlank()) {
                                                Text(
                                                    text = profile.bio,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = glass.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (!isSelf) {
                                        Spacer(Modifier.width(8.dp))
                                        if (isFollowingThis) {
                                            GlassOutlinedButton(
                                                text = if (isArabic) "متابَع" else "Following",
                                                onClick = { onToggleFollow(uid, true) },
                                                testTag = "social_unfollow_$uid"
                                            )
                                        } else {
                                            GlassActionButton(
                                                text = if (isArabic) "متابعة" else "Follow",
                                                onClick = { onToggleFollow(uid, false) },
                                                testTag = "social_follow_$uid"
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (currentIds.size > visibleLimit) {
                            item {
                                TextButton(
                                    onClick = { visibleLimit += SOCIAL_PAGE_SIZE },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("social_load_more_btn")
                                ) {
                                    Text(
                                        text = if (isArabic) "تحميل المزيد (${currentIds.size - visibleLimit})" else "Load More (${currentIds.size - visibleLimit})",
                                        color = TurquoiseBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }

    inspectingProfileId?.let { uid ->
        PublicUserPreviewSheet(
            targetUserId = uid,
            currentUserId = currentUserId,
            profile = profilesById[uid],
            follows = follows,
            allPosts = allPosts,
            isFollowing = uid in myFollowingIds,
            isArabic = isArabic,
            onToggleFollow = { onToggleFollow(uid, uid in myFollowingIds) },
            onDismiss = { inspectingProfileId = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicUserPreviewSheet(
    targetUserId: String,
    currentUserId: String,
    profile: PublicProfile?,
    follows: List<FollowEdge>,
    allPosts: List<CommunityPost>,
    isFollowing: Boolean,
    isArabic: Boolean,
    onToggleFollow: () -> Unit,
    onViewInCommunity: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val glass = LocalGlassColors.current
    val followersCount = follows.count { it.targetId == targetUserId }
    val followingCount = follows.count { it.followerId == targetUserId }
    val userItems = remember(allPosts, targetUserId) { allPosts.filter { it.authorId == targetUserId } }
    val userRecipes = remember(userItems) { userItems.filter { it.isSharedRecipe } }
    val userPosts = remember(userItems) { userItems.filterNot { it.isSharedRecipe } }
    val userPhotos = remember(userItems) { userItems.filter { it.imageUrl.isNotBlank() } }
    val isVerified = profile?.subscriptionTier in listOf("MONTHLY", "YEARLY")
    val customUsername = NawashefHelpers.normalizeUsername(profile?.username.orEmpty())
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Posts, 1 = Recipes, 2 = Photos

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("public_user_preview_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Instagram-Style Account Card (Strictly NO private health data)
            GlassCard(
                elevated = true,
                selectedGlow = isVerified,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Cover Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                            .background(Brush.horizontalGradient(listOf(DeepNavy, NavyBlue, PrimaryBlue)))
                    ) {
                        val coverUrl = profile?.coverUrl.orEmpty()
                        if (coverUrl.isNotBlank()) {
                            AsyncImage(
                                model = coverUrl,
                                contentDescription = if (isArabic) "غلاف الحساب" else "Account banner",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(DeepNavy.copy(alpha = 0.22f), DeepNavy.copy(alpha = 0.40f))
                                    )
                                )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        // Avatar beside 4 real counters (Instagram layout)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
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
                                if (profile != null && profile.avatarUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = profile.avatarUrl,
                                        contentDescription = profile.displayName,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = glass.accent,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PublicStatCol(if (isArabic) "منشورات" else "Posts", userPosts.size)
                                PublicStatCol(if (isArabic) "وصفات" else "Recipes", userRecipes.size)
                                PublicStatCol(if (isArabic) "متابِع" else "Followers", followersCount)
                                PublicStatCol(if (isArabic) "متابَعة" else "Following", followingCount)
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = profile?.displayName?.ifBlank { null }
                                    ?: if (isArabic) "عضو نواشف" else "Nawashef Member",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (isVerified) {
                                Icon(
                                    Icons.Rounded.Verified,
                                    contentDescription = if (isArabic) "عضو مميز موثق" else "Verified",
                                    tint = SkyBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (customUsername.isNotBlank()) {
                            Text(
                                text = "@$customUsername",
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.accent
                            )
                        }

                        if (profile != null && profile.bio.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = profile.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (targetUserId != currentUserId) {
                                if (isFollowing) {
                                    GlassOutlinedButton(
                                        text = if (isArabic) "متابَع" else "Following",
                                        onClick = onToggleFollow,
                                        testTag = "public_preview_follow_toggle",
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    GlassActionButton(
                                        text = if (isArabic) "متابعة" else "Follow",
                                        onClick = onToggleFollow,
                                        testTag = "public_preview_follow_toggle",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (onViewInCommunity != null) {
                                GlassOutlinedButton(
                                    text = if (isArabic) "المجتمع" else "Community",
                                    onClick = onViewInCommunity,
                                    testTag = "public_preview_open_community",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 3-Tab Instagram Grid Showcase (Posts / Recipes / Photos)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    PublicProfileTabIconButton(
                        label = if (isArabic) "المنشورات" else "Posts",
                        icon = Icons.Rounded.GridView,
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    PublicProfileTabIconButton(
                        label = if (isArabic) "الوصفات" else "Recipes",
                        icon = Icons.Rounded.Restaurant,
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                    PublicProfileTabIconButton(
                        label = if (isArabic) "الصور" else "Photos",
                        icon = Icons.Rounded.PhotoLibrary,
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.4f))
                Spacer(Modifier.height(8.dp))

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "publicUserGridTab"
                ) { tab ->
                    val items = when (tab) {
                        0 -> userPosts
                        1 -> userRecipes
                        else -> userPhotos
                    }
                    if (items.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (tab) {
                                    0 -> if (isArabic) "لا توجد منشورات بعد" else "No posts yet"
                                    1 -> if (isArabic) "لا توجد وصفات مشاركة بعد" else "No shared recipes yet"
                                    else -> if (isArabic) "لا توجد صور بعد" else "No photos yet"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items.take(12).chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (tab == 1) NawashefPalette.ChartGreen.copy(alpha = 0.16f)
                                                    else glass.accentSoft.copy(alpha = 0.45f)
                                                )
                                        ) {
                                            if (item.imageUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = item.imageUrl,
                                                    contentDescription = item.recipeTitle.ifBlank { item.content.take(32) },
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
                                            if (tab != 2 || item.imageUrl.isBlank()) {
                                                Column(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(6.dp)
                                                ) {
                                                    Text(
                                                        text = if (tab == 1) item.recipeTitle.ifBlank { item.content.take(26) }
                                                        else item.content.take(26),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.sp,
                                                        color = if (item.imageUrl.isNotBlank()) PureWhite else glass.textPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun PublicProfileTabIconButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassColors.current
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) glass.accent else glass.textSecondary,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) glass.textPrimary else glass.textSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(if (selected) 0.58f else 0f)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(PrimaryBlue)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserContentListSheet(
    title: String,
    items: List<CommunityPost>,
    isRecipeMode: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    isArabic: Boolean,
    onOpenCommunity: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalGlassColors.current
    var visibleLimit by remember { mutableIntStateOf(SOCIAL_PAGE_SIZE) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag(if (isRecipeMode) "shared_recipes_sheet" else "public_posts_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (isRecipeMode) Icons.Rounded.RestaurantMenu else Icons.AutoMirrored.Rounded.Article,
                        contentDescription = null,
                        tint = TurquoiseBright
                    )
                    Text(title, style = MaterialTheme.typography.titleLarge, color = glass.textPrimary, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { onDismiss(); onOpenCommunity() }) {
                    Text(if (isArabic) "المجتمع" else "Community", color = glass.accent)
                }
            }

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = TurquoiseBright)
                    }
                }
                !errorMessage.isNullOrBlank() -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(errorMessage, color = glass.error, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                items.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isRecipeMode) {
                                if (isArabic) "لم تشارك أي وصفات عامة بعد." else "No shared recipes yet."
                            } else {
                                if (isArabic) "لم تنشر أي منشورات عامة بعد." else "No public posts yet."
                            },
                            color = glass.textSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        GlassOutlinedButton(
                            text = if (isRecipeMode) {
                                if (isArabic) "شارك وصفة جديدة" else "Share a Recipe"
                            } else {
                                if (isArabic) "اكتب منشوراً" else "Create Post"
                            },
                            onClick = { onDismiss(); onOpenCommunity() }
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(items.take(visibleLimit), key = { it.id }) { item ->
                            GlassCard(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (isRecipeMode) item.recipeTitle.ifBlank { item.content.take(60) } else item.content,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = glass.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                if (isRecipeMode) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (item.prepMinutes != null && item.prepMinutes > 0) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = glass.accent, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text(if (isArabic) "${item.prepMinutes} د" else "${item.prepMinutes}m", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                                            }
                                        }
                                        if (item.ingredients.isNotEmpty()) {
                                            Text(
                                                if (isArabic) "${item.ingredients.size} مكونات" else "${item.ingredients.size} ingredients",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TurquoiseBright
                                            )
                                        }
                                        if (item.mealCalories != null) {
                                            Text("${item.mealCalories} kcal", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                                        }
                                    }
                                } else {
                                    Text(
                                        "${item.likesCount} ♥  •  ${item.commentsCount} 💬",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.accent
                                    )
                                }
                            }
                        }
                        if (items.size > visibleLimit) {
                            item {
                                TextButton(
                                    onClick = { visibleLimit += SOCIAL_PAGE_SIZE },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        if (isArabic) "تحميل المزيد" else "Load More",
                                        color = TurquoiseBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SocialSheetTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) TurquoiseAccent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) PureWhite else glass.textSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun PublicStatCol(label: String, value: Int) {
    val glass = LocalGlassColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), style = MaterialTheme.typography.titleMedium, color = glass.textPrimary, fontWeight = FontWeight.ExtraBold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
    }
}
