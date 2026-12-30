package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.BlockedUser
import com.example.data.model.CommunityPost
import com.example.data.model.FollowEdge
import com.example.data.model.NawashefHelpers
import com.example.data.model.PostComment
import com.example.data.model.PublicProfile
import com.example.ui.UiState
import com.example.ui.components.GlassActionButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.components.GlassSkeletonCard
import com.example.ui.components.GlassTextField
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalIsArabic
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NawashefMotion
import com.example.ui.theme.NawashefPalette
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.cinematicImageReveal
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Locale

enum class CommunityFeedFilter { ALL, RECIPES, POSTS_ONLY, FOLLOWING, TRENDING }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
    currentUserId: String,
    postsState: UiState<List<CommunityPost>>,
    publicProfilesState: UiState<List<PublicProfile>>,
    followsState: UiState<List<FollowEdge>>,
    blockedUsersState: UiState<List<BlockedUser>>,
    likedPostIds: Set<String>,
    shortcutSignal: Pair<Long, com.example.ui.components.NavShortcutAction>? = null,
    onRefreshLikes: (List<CommunityPost>) -> Unit,
    onCreatePost: (String, Bitmap?, Int?, List<String>) -> Unit,
    onCreateRecipe: (
        title: String,
        category: String,
        prepMinutes: Int?,
        ingredients: List<String>,
        steps: List<String>,
        notes: String,
        bitmap: Bitmap?,
        calories: Int?,
        tags: List<String>
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onEditPost: (String, String, List<String>) -> Unit,
    onDeletePost: (String) -> Unit,
    onToggleLike: (String) -> Unit,
    observeComments: (String) -> Flow<List<PostComment>>,
    onAddComment: (String, String, String?) -> Unit,
    onToggleFollow: (String, Boolean) -> Unit,
    onBlockUser: (String) -> Unit,
    onSubmitReport: (String, String, String?, String) -> Unit,
    onRepostPost: (CommunityPost) -> Unit = {}
) {
    val glass = LocalGlassColors.current
    val isArabic = LocalIsArabic.current

    var feedFilter by remember { mutableStateOf(CommunityFeedFilter.ALL) }
    var visibleLimit by remember { mutableStateOf(20) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var createDialogRecipeMode by remember { mutableStateOf(false) }
    var editingPost by remember { mutableStateOf<CommunityPost?>(null) }
    var commentsPost by remember { mutableStateOf<CommunityPost?>(null) }
    var selectedProfileUserId by remember { mutableStateOf<String?>(null) }
    var reportTarget by remember { mutableStateOf<Triple<String, String, String?>?>(null) }

    LaunchedEffect(shortcutSignal) {
        when (shortcutSignal?.second) {
            com.example.ui.components.NavShortcutAction.COMMUNITY_CREATE -> showCreateDialog = true
            com.example.ui.components.NavShortcutAction.COMMUNITY_FOLLOWING -> feedFilter = CommunityFeedFilter.FOLLOWING
            com.example.ui.components.NavShortcutAction.COMMUNITY_TRENDING -> feedFilter = CommunityFeedFilter.TRENDING
            else -> Unit
        }
    }

    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val publicProfiles = (publicProfilesState as? UiState.Success)?.data.orEmpty()
    val publicProfilesMap = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
    val follows = (followsState as? UiState.Success)?.data.orEmpty()
    val blockedIds = (blockedUsersState as? UiState.Success)?.data?.map { it.blockedUserId }?.toSet().orEmpty()
    val followingIds = remember(follows, currentUserId) {
        follows.filter { it.followerId == currentUserId }.map { it.targetId }.toSet()
    }
    val myProfile = publicProfilesMap[currentUserId]

    LaunchedEffect(allPosts.size) {
        if (allPosts.isNotEmpty()) onRefreshLikes(allPosts)
    }

    val visiblePosts = remember(allPosts, blockedIds, feedFilter, followingIds, currentUserId) {
        val unblocked = allPosts.filter { it.authorId !in blockedIds }
        when (feedFilter) {
            CommunityFeedFilter.ALL -> unblocked
            CommunityFeedFilter.RECIPES -> unblocked.filter { it.isSharedRecipe }
            CommunityFeedFilter.POSTS_ONLY -> unblocked.filterNot { it.isSharedRecipe }
            CommunityFeedFilter.FOLLOWING -> unblocked.filter { it.authorId in followingIds || it.authorId == currentUserId }
            CommunityFeedFilter.TRENDING -> unblocked.sortedByDescending { it.likesCount * 2 + it.commentsCount * 3 }
        }
    }
    val sharedRecipesCount = remember(allPosts, blockedIds) {
        allPosts.count { it.authorId !in blockedIds && it.isSharedRecipe }
    }
    val pagedPosts = remember(visiblePosts, visibleLimit) { visiblePosts.take(visibleLimit) }
    val showFollowingOnly = feedFilter == CommunityFeedFilter.FOLLOWING

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Calm Editorial Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isArabic) "مجتمع نواشف" else "Nawashef Community",
                            style = MaterialTheme.typography.headlineSmall,
                            color = glass.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) "وصفات ونصائح هادئة من مطابخ الأعضاء" else "Calm recipes & real meals from members",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = glass.accentSoft.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, glass.glassBorderBottom.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = if (isArabic) "$sharedRecipesCount وصفة" else "$sharedRecipesCount recipes",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = glass.accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Quick calm composer card
                GlassCard(
                    elevated = true,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AuthorAvatar(
                            avatarUrl = myProfile?.avatarUrl.orEmpty(),
                            contentDescription = myProfile?.displayName ?: "Profile",
                            sizeDp = 40
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = glass.bgMid.copy(alpha = if (glass.isDark) 0.55f else 0.78f),
                            border = BorderStroke(1.dp, glass.glassBorderBottom.copy(alpha = 0.6f)),
                            onClick = {
                                createDialogRecipeMode = (feedFilter == CommunityFeedFilter.RECIPES)
                                showCreateDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("community_new_post_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isArabic) "شارك طبقك أو وصفتك اليوم..." else "Share your dish or recipe...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = if (isArabic) "نشر" else "Create",
                                    tint = glass.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = NawashefPalette.ChartGreen.copy(alpha = 0.16f),
                            onClick = {
                                createDialogRecipeMode = true
                                showCreateDialog = true
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestaurantMenu,
                                    contentDescription = if (isArabic) "نشر وصفة" else "Share Recipe",
                                    tint = NawashefPalette.ChartGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Calm horizontal filter pills
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    item {
                        CommunityFilterPill(
                            label = if (isArabic) "الكل" else "All",
                            selected = feedFilter == CommunityFeedFilter.ALL,
                            onClick = { feedFilter = CommunityFeedFilter.ALL },
                            testTag = "community_all_posts_chip"
                        )
                    }
                    item {
                        CommunityFilterPill(
                            label = if (isArabic) "وصفات" else "Recipes",
                            selected = feedFilter == CommunityFeedFilter.RECIPES,
                            onClick = { feedFilter = CommunityFeedFilter.RECIPES },
                            testTag = "community_recipes_chip"
                        )
                    }
                    item {
                        CommunityFilterPill(
                            label = if (isArabic) "منشورات" else "Posts",
                            selected = feedFilter == CommunityFeedFilter.POSTS_ONLY,
                            onClick = { feedFilter = CommunityFeedFilter.POSTS_ONLY },
                            testTag = "community_posts_only_chip"
                        )
                    }
                    item {
                        CommunityFilterPill(
                            label = if (isArabic) "الأكثر رواجاً" else "Trending",
                            selected = feedFilter == CommunityFeedFilter.TRENDING,
                            onClick = { feedFilter = CommunityFeedFilter.TRENDING },
                            testTag = "community_trending_chip"
                        )
                    }
                    item {
                        CommunityFilterPill(
                            label = if (isArabic) "متابَعيني (${followingIds.size})" else "Following (${followingIds.size})",
                            selected = feedFilter == CommunityFeedFilter.FOLLOWING,
                            onClick = { feedFilter = CommunityFeedFilter.FOLLOWING },
                            testTag = "community_following_chip"
                        )
                    }
                }
            }
        }

        // 2. Feed Body
        when (postsState) {
            is UiState.Loading -> {
                items(3) { GlassSkeletonCard(height = 172.dp) }
            }
            is UiState.Error -> {
                item {
                    GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = glass.error,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = postsState.message,
                                color = glass.error,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            is UiState.Success -> {
                if (visiblePosts.isEmpty()) {
                    item {
                        GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 26.dp, horizontal = 12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(glass.accentSoft.copy(alpha = 0.6f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (feedFilter == CommunityFeedFilter.RECIPES) {
                                            Icons.Rounded.RestaurantMenu
                                        } else {
                                            Icons.Rounded.Groups
                                        },
                                        contentDescription = null,
                                        tint = glass.accent,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Text(
                                    text = when {
                                        showFollowingOnly && isArabic -> "لا توجد منشورات لمن تتابعهم حالياً"
                                        showFollowingOnly -> "No posts from people you follow yet"
                                        feedFilter == CommunityFeedFilter.RECIPES && isArabic -> "لا توجد وصفات مشاركة بعد"
                                        feedFilter == CommunityFeedFilter.RECIPES -> "No shared recipes yet"
                                        isArabic -> "لا توجد منشورات بعد — كن أول من يشارك!"
                                        else -> "No posts yet — be the first to share!"
                                    },
                                    color = glass.textPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (isArabic) "شارك طبقاً خفيفاً أو وصفة منزلية صحية مع العائلة."
                                    else "Inspire others with a light meal or homemade recipe.",
                                    color = glass.textSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                                if (showFollowingOnly) {
                                    GlassOutlinedButton(
                                        text = if (isArabic) "عرض كل المنشورات" else "Show All Posts",
                                        onClick = { feedFilter = CommunityFeedFilter.ALL },
                                        testTag = "community_reset_filter_button"
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(pagedPosts, key = { it.id }) { post ->
                        val authorProfile = publicProfilesMap[post.authorId]
                        val isAuthorVerified = authorProfile?.subscriptionTier in listOf("MONTHLY", "YEARLY")
                        val authorUsername = authorProfile?.username.orEmpty()
                        CommunityPostCard(
                            post = post,
                            authorUsername = authorUsername,
                            isOwnPost = post.authorId == currentUserId,
                            isAuthorVerified = isAuthorVerified,
                            isLiked = post.id in likedPostIds,
                            isFollowing = post.authorId in followingIds,
                            isArabic = isArabic,
                            onAuthorClick = { selectedProfileUserId = post.authorId },
                            onLikeClick = { onToggleLike(post.id) },
                            onCommentsClick = { commentsPost = post },
                            onRepostClick = { onRepostPost(post) },
                            onFollowClick = { onToggleFollow(post.authorId, post.authorId in followingIds) },
                            onEditClick = { editingPost = post },
                            onDeleteClick = { onDeletePost(post.id) },
                            onReportClick = { reportTarget = Triple("POST", post.id, null) },
                            onBlockClick = { onBlockUser(post.authorId) }
                        )
                    }
                    if (visiblePosts.size > visibleLimit) {
                        item {
                            TextButton(
                                onClick = { visibleLimit += 20 },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("community_load_more_btn")
                            ) {
                                Text(
                                    text = if (isArabic) "عرض المزيد (${visiblePosts.size - visibleLimit})"
                                    else "Load More (${visiblePosts.size - visibleLimit})",
                                    color = glass.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        PostEditorDialog(
            initialContent = "",
            initialTags = emptyList(),
            initialRecipeMode = createDialogRecipeMode,
            isEdit = false,
            isArabic = isArabic,
            onDismiss = { showCreateDialog = false },
            onSubmit = { content, bmp, cals, tags ->
                onCreatePost(content, bmp, cals, tags)
                showCreateDialog = false
            },
            onSubmitRecipe = { title, category, prepMin, ingredients, steps, notes, bmp, cals, tags ->
                onCreateRecipe(title, category, prepMin, ingredients, steps, notes, bmp, cals, tags)
                showCreateDialog = false
            }
        )
    }

    editingPost?.let { post ->
        PostEditorDialog(
            initialContent = post.content,
            initialTags = post.tags,
            isEdit = true,
            isArabic = isArabic,
            onDismiss = { editingPost = null },
            onSubmit = { content, _, _, tags ->
                onEditPost(post.id, content, tags)
                editingPost = null
            }
        )
    }

    commentsPost?.let { post ->
        CommentsBottomSheet(
            post = post,
            isArabic = isArabic,
            commentsFlow = observeComments(post.id),
            onDismiss = { commentsPost = null },
            onSendComment = { text, parentId -> onAddComment(post.id, text, parentId) },
            onReportComment = { commentId -> reportTarget = Triple("COMMENT", commentId, post.id) }
        )
    }

    selectedProfileUserId?.let { targetUid ->
        val profile = publicProfiles.firstOrNull { it.userId == targetUid }
        val followersCount = follows.count { it.targetId == targetUid }
        val followingCount = follows.count { it.followerId == targetUid }
        val postsCount = allPosts.count { it.authorId == targetUid }
        val isFollowing = targetUid in followingIds

        ModalBottomSheet(onDismissRequest = { selectedProfileUserId = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AuthorAvatar(
                    avatarUrl = profile?.avatarUrl.orEmpty(),
                    contentDescription = profile?.displayName ?: "Member",
                    sizeDp = 76
                )
                Spacer(Modifier.height(12.dp))
                val sheetAuthorVerified = profile?.subscriptionTier in listOf("MONTHLY", "YEARLY")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = profile?.displayName ?: if (isArabic) "عضو نواشف" else "Nawashef Member",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = glass.textPrimary
                    )
                    if (sheetAuthorVerified) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = if (isArabic) "عضو موثق" else "Verified member",
                            tint = SkyBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (profile != null && profile.username.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "@${profile.username}",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.accent,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (profile != null && profile.bio.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(18.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = glass.accentSoft.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, glass.glassBorderBottom.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStatMini(if (isArabic) "منشور" else "Posts", postsCount)
                        ProfileStatMini(if (isArabic) "متابِع" else "Followers", followersCount)
                        ProfileStatMini(if (isArabic) "متابَعة" else "Following", followingCount)
                    }
                }
                Spacer(Modifier.height(18.dp))
                if (targetUid != currentUserId) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassActionButton(
                            text = if (isFollowing) (if (isArabic) "إلغاء المتابعة" else "Unfollow")
                            else (if (isArabic) "متابعة" else "Follow"),
                            onClick = { onToggleFollow(targetUid, isFollowing) },
                            modifier = Modifier.weight(1f)
                        )
                        GlassOutlinedButton(
                            text = if (isArabic) "حظر" else "Block",
                            icon = Icons.Rounded.Block,
                            onClick = {
                                onBlockUser(targetUid)
                                selectedProfileUserId = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    reportTarget?.let { (type, targetId, postId) ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            title = { Text(if (isArabic) "إبلاغ عن محتوى" else "Report Content") },
            text = {
                GlassTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = if (isArabic) "سبب البلاغ" else "Reason",
                    singleLine = false,
                    maxLines = 3
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSubmitReport(type, targetId, postId, reason.ifBlank { "Inappropriate content" })
                        reportTarget = null
                    }
                ) {
                    Text(if (isArabic) "إرسال البلاغ" else "Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun AuthorAvatar(
    avatarUrl: String,
    contentDescription: String,
    sizeDp: Int
) {
    val glass = LocalGlassColors.current
    Box(
        modifier = Modifier
            .size((sizeDp + 4).dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        glass.accent.copy(alpha = 0.72f),
                        NawashefPalette.ChartGreen.copy(alpha = 0.72f)
                    )
                )
            )
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        if (avatarUrl.isNotBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = contentDescription,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(glass.glassSurfaceElevated),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(glass.glassSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = contentDescription,
                    tint = glass.accent,
                    modifier = Modifier.size((sizeDp * 0.52f).dp)
                )
            }
        }
    }
}

@Composable
private fun CommunityFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val glass = LocalGlassColors.current
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) PrimaryBlue else glass.glassSurface.copy(alpha = 0.72f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) PrimaryBlue else glass.glassBorderBottom.copy(alpha = 0.65f)
        ),
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) PureWhite else glass.textPrimary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun RecipeMetaChip(
    icon: ImageVector,
    label: String,
    tint: Color
) {
    val glass = LocalGlassColors.current
    Surface(
        shape = RoundedCornerShape(50),
        color = tint.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = glass.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProfileStatMini(label: String, count: Int) {
    val glass = LocalGlassColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = glass.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = glass.textSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommunityPostCard(
    post: CommunityPost,
    authorUsername: String,
    isOwnPost: Boolean,
    isAuthorVerified: Boolean,
    isLiked: Boolean,
    isFollowing: Boolean,
    isArabic: Boolean,
    onAuthorClick: () -> Unit,
    onLikeClick: () -> Unit,
    onCommentsClick: () -> Unit,
    onRepostClick: () -> Unit = {},
    onFollowClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onReportClick: () -> Unit,
    onBlockClick: () -> Unit
) {
    val glass = LocalGlassColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    val dateLabel = remember(post.createdAt) {
        post.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM • HH:mm", Locale.getDefault()).format(it)
        } ?: ""
    }
    val subline = remember(authorUsername, dateLabel) {
        listOfNotNull(
            authorUsername.takeIf { it.isNotBlank() }?.let { "@$it" },
            dateLabel.takeIf { it.isNotBlank() }
        ).joinToString(" • ")
    }

    GlassCard(
        elevated = true,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Author header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onAuthorClick)
            ) {
                AuthorAvatar(
                    avatarUrl = post.authorAvatarUrl,
                    contentDescription = post.authorName,
                    sizeDp = 42
                )
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isAuthorVerified) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = if (isArabic) "عضو موثق" else "Verified member",
                                tint = SkyBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (subline.isNotBlank()) {
                        Text(
                            text = subline,
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isOwnPost) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isFollowing) glass.accentSoft.copy(alpha = 0.7f) else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (isFollowing) glass.accent.copy(alpha = 0.35f) else glass.accent.copy(alpha = 0.65f)
                        ),
                        onClick = onFollowClick,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = if (isFollowing) (if (isArabic) "متابَع" else "Following")
                            else (if (isArabic) "متابعة" else "Follow"),
                            color = glass.accent,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = if (isArabic) "خيارات المنشور" else "Post menu",
                            tint = glass.textSecondary
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        if (isOwnPost) {
                            DropdownMenuItem(
                                text = { Text(if (isArabic) "تعديل" else "Edit") },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = { menuExpanded = false; onEditClick() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isArabic) "حذف" else "Delete") },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                                onClick = { menuExpanded = false; onDeleteClick() }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text(if (isArabic) "إبلاغ عن المنشور" else "Report post") },
                                leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                                onClick = { menuExpanded = false; onReportClick() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isArabic) "حظر المستخدم" else "Block user") },
                                leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                                onClick = { menuExpanded = false; onBlockClick() }
                            )
                        }
                    }
                }
            }
        }

        // Repost attribution badge
        if (post.repostOfPostId.isNotBlank() && post.repostOriginalAuthorName.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(glass.accentSoft.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Repeat, contentDescription = null, tint = glass.accent, modifier = Modifier.size(14.dp))
                Text(
                    text = if (isArabic) "أعاد النشر من ${post.repostOriginalAuthorName}"
                    else "Reposted from ${post.repostOriginalAuthorName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Content body (editorial recipe card OR calm text post)
        if (post.isSharedRecipe) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(glass.accentSoft.copy(alpha = if (glass.isDark) 0.30f else 0.48f))
                    .border(1.dp, NawashefPalette.ChartGreen.copy(alpha = 0.34f), RoundedCornerShape(18.dp))
                    .testTag("community_recipe_card_${post.id}")
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(112.dp)
                        .align(Alignment.CenterVertically)
                        .background(NawashefPalette.ChartGreen.copy(alpha = 0.85f))
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isArabic) "وصفة منزلية مشاركة" else "Shared Home Recipe",
                        style = MaterialTheme.typography.labelSmall,
                        color = NawashefPalette.ChartGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = post.recipeTitle.ifBlank { post.content.take(80) },
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (post.recipeCategory.isNotBlank()) {
                            RecipeMetaChip(Icons.Rounded.RestaurantMenu, post.recipeCategory, glass.accent)
                        }
                        post.prepMinutes?.takeIf { it > 0 }?.let { mins ->
                            RecipeMetaChip(
                                Icons.Rounded.Schedule,
                                if (isArabic) "$mins د" else "${mins} min",
                                NawashefPalette.ChartGreen
                            )
                        }
                        post.mealCalories?.let { kcal ->
                            RecipeMetaChip(Icons.Rounded.LocalFireDepartment, "$kcal kcal", glass.gold)
                        }
                    }
                    if (post.ingredients.isNotEmpty()) {
                        Text(
                            text = (if (isArabic) "المكونات: " else "Ingredients: ") +
                                post.ingredients.take(6).joinToString(if (isArabic) "، " else ", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textPrimary,
                            lineHeight = 20.sp
                        )
                    }
                    if (post.prepSteps.isNotEmpty()) {
                        Text(
                            text = (if (isArabic) "الخطوات: " else "Steps: ") +
                                post.prepSteps.take(3).joinToString(" ← "),
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
            if (post.content.isNotBlank() && post.content != post.recipeTitle) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = post.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textPrimary,
                    lineHeight = 22.sp
                )
            }
        } else {
            Text(
                text = post.content,
                style = MaterialTheme.typography.bodyLarge,
                color = glass.textPrimary,
                lineHeight = 24.sp
            )
        }

        // Photo
        if (post.imageUrl.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            AsyncImage(
                model = post.imageUrl,
                contentDescription = if (isArabic) "صورة المنشور" else "Post photo",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .cinematicImageReveal(key = post.imageUrl, initialScale = 1.04f),
                contentScale = ContentScale.Crop
            )
        }

        // Calm metadata chips (kcal + #tags)
        if ((!post.isSharedRecipe && post.mealCalories != null) || post.tags.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!post.isSharedRecipe && post.mealCalories != null) {
                    RecipeMetaChip(Icons.Rounded.LocalFireDepartment, "${post.mealCalories} kcal", glass.gold)
                }
                post.tags.take(6).forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = glass.bgMid.copy(alpha = if (glass.isDark) 0.55f else 0.7f)
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.45f))
        Spacer(Modifier.height(4.dp))

        // Action row (48.dp touch targets everywhere)
        val context = LocalContext.current
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val reducedMotion = LocalReducedMotion.current
                val likeScale = remember(post.id) { Animatable(1f) }
                LaunchedEffect(isLiked) {
                    if (!reducedMotion && isLiked) {
                        likeScale.snapTo(0.84f)
                        likeScale.animateTo(
                            targetValue = 1.24f,
                            animationSpec = NawashefMotion.reactionSpringSpec(reducedMotion)
                        )
                        likeScale.animateTo(
                            targetValue = 1f,
                            animationSpec = NawashefMotion.calmSpring(reducedMotion)
                        )
                    } else if (!isLiked) {
                        likeScale.snapTo(1f)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onLikeClick)
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("community_like_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isArabic) "إعجاب" else "Like",
                        tint = if (isLiked) glass.error else glass.textSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                scaleX = likeScale.value
                                scaleY = likeScale.value
                            }
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("${post.likesCount}", color = glass.textPrimary, style = MaterialTheme.typography.labelLarge)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onCommentsClick)
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("community_comments_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Comment,
                        contentDescription = if (isArabic) "تعليقات" else "Comments",
                        tint = glass.accent,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("${post.commentsCount}", color = glass.textPrimary, style = MaterialTheme.typography.labelLarge)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(glass.accentSoft.copy(alpha = 0.42f))
                        .clickable(onClick = onRepostClick)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("community_repost_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = if (isArabic) "إعادة النشر" else "Repost",
                        tint = glass.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (post.repostsCount > 0) "${post.repostsCount}" else if (isArabic) "إعادة" else "Repost",
                        color = glass.textPrimary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            IconButton(
                onClick = {
                    val shareText = "${post.authorName}: ${post.content}"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, if (isArabic) "مشاركة المنشور" else "Share Post"))
                },
                modifier = Modifier.testTag("community_share_${post.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = if (isArabic) "مشاركة" else "Share",
                    tint = glass.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PostEditorDialog(
    initialContent: String,
    initialTags: List<String>,
    isEdit: Boolean,
    isArabic: Boolean,
    initialRecipeMode: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (String, Bitmap?, Int?, List<String>) -> Unit,
    onSubmitRecipe: (
        title: String,
        category: String,
        prepMinutes: Int?,
        ingredients: List<String>,
        steps: List<String>,
        notes: String,
        bitmap: Bitmap?,
        calories: Int?,
        tags: List<String>
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    var isRecipeMode by remember { mutableStateOf(initialRecipeMode && !isEdit) }
    var content by remember { mutableStateOf(initialContent) }
    var recipeTitle by remember { mutableStateOf("") }
    var recipeCategory by remember { mutableStateOf("") }
    var prepMinutesText by remember { mutableStateOf("") }
    var ingredientsText by remember { mutableStateOf("") }
    var stepsText by remember { mutableStateOf("") }
    var caloriesText by remember { mutableStateOf("") }
    var tagsText by remember { mutableStateOf(initialTags.joinToString(", ")) }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedBitmap = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            } catch (_: Exception) { null }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    isEdit -> if (isArabic) "تعديل المنشور" else "Edit Post"
                    isRecipeMode -> if (isArabic) "مشاركة وصفة جديدة" else "Share New Recipe"
                    else -> if (isArabic) "منشور عام جديد" else "New Public Post"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isEdit) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassChip(
                            label = if (isArabic) "منشور" else "Post",
                            selected = !isRecipeMode,
                            onClick = { isRecipeMode = false }
                        )
                        GlassChip(
                            label = if (isArabic) "وصفة" else "Recipe",
                            selected = isRecipeMode,
                            onClick = { isRecipeMode = true }
                        )
                    }
                }
                if (isRecipeMode) {
                    GlassTextField(
                        value = recipeTitle,
                        onValueChange = { recipeTitle = it },
                        label = if (isArabic) "اسم الوصفة" else "Recipe title",
                        testTag = "recipe_composer_title"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassTextField(
                            value = recipeCategory,
                            onValueChange = { recipeCategory = it },
                            label = if (isArabic) "التصنيف" else "Category",
                            modifier = Modifier.weight(1f)
                        )
                        GlassTextField(
                            value = prepMinutesText,
                            onValueChange = { prepMinutesText = NawashefHelpers.sanitizeIntegerInput(it, 3) },
                            label = if (isArabic) "الوقت (د)" else "Prep min",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                    GlassTextField(
                        value = ingredientsText,
                        onValueChange = { ingredientsText = it },
                        label = if (isArabic) "المكونات (كل مكون بسطر)" else "Ingredients (one per line)",
                        singleLine = false,
                        maxLines = 3
                    )
                    GlassTextField(
                        value = stepsText,
                        onValueChange = { stepsText = it },
                        label = if (isArabic) "خطوات التحضير (كل خطوة بسطر)" else "Prep steps (one per line)",
                        singleLine = false,
                        maxLines = 3
                    )
                }
                GlassTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = if (isRecipeMode) {
                        if (isArabic) "ملاحظات إضافية (اختياري)" else "Notes (optional)"
                    } else {
                        if (isArabic) "شارك وجبتك أو نصيحتك" else "Share your meal or tip"
                    },
                    singleLine = false,
                    maxLines = 3
                )
                if (!isEdit) {
                    GlassTextField(
                        value = caloriesText,
                        onValueChange = { caloriesText = NawashefHelpers.sanitizeIntegerInput(it, 5) },
                        label = if (isArabic) "السعرات (اختياري)" else "Calories (optional)",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        )
                    )
                    GlassOutlinedButton(
                        text = if (pickedBitmap != null) (if (isArabic) "تم اختيار صورة" else "Photo selected")
                        else (if (isArabic) "إرفاق صورة (اختياري)" else "Attach photo (optional)"),
                        icon = Icons.Rounded.Image,
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    pickedBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                GlassTextField(
                    value = tagsText,
                    onValueChange = { tagsText = it },
                    label = if (isArabic) "وسوم مفصولة بفاصلة" else "Comma-separated tags"
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val tags = tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(10)
                    val calories = NawashefHelpers.parseNormalizedInt(caloriesText)
                    if (isRecipeMode) {
                        if (recipeTitle.isNotBlank()) {
                            val ings = ingredientsText.lines().map { it.trim() }.filter { it.isNotBlank() }.take(30)
                            val stps = stepsText.lines().map { it.trim() }.filter { it.isNotBlank() }.take(30)
                            val prepMin = NawashefHelpers.parseNormalizedInt(prepMinutesText)
                            onSubmitRecipe(
                                recipeTitle.trim(),
                                recipeCategory.trim(),
                                prepMin,
                                ings,
                                stps,
                                content.trim(),
                                pickedBitmap,
                                calories,
                                tags
                            )
                        }
                    } else if (content.isNotBlank()) {
                        onSubmit(content.trim(), pickedBitmap, calories, tags)
                    }
                }
            ) {
                Text(if (isEdit) (if (isArabic) "حفظ" else "Save") else (if (isArabic) "نشر" else "Publish"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsBottomSheet(
    post: CommunityPost,
    isArabic: Boolean,
    commentsFlow: Flow<List<PostComment>>,
    onDismiss: () -> Unit,
    onSendComment: (String, String?) -> Unit,
    onReportComment: (String) -> Unit
) {
    val glass = LocalGlassColors.current
    val comments by commentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var commentText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<PostComment?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (isArabic) "التعليقات (${comments.size})" else "Comments (${comments.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(comments, key = { it.id }) { comment ->
                    val isReply = comment.parentCommentId.isNotBlank()
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = if (isReply) 20.dp else 0.dp),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = comment.authorName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = glass.textPrimary
                            )
                            Row {
                                IconButton(onClick = { replyingTo = comment }) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Reply,
                                        contentDescription = if (isArabic) "رد" else "Reply",
                                        tint = glass.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onReportComment(comment.id) }) {
                                    Icon(
                                        Icons.Rounded.Flag,
                                        contentDescription = if (isArabic) "إبلاغ" else "Report",
                                        tint = glass.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Text(comment.text, style = MaterialTheme.typography.bodyMedium, color = glass.textPrimary)
                    }
                }
            }

            replyingTo?.let { target ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = (if (isArabic) "رد على " else "Replying to ") + target.authorName,
                        color = glass.accent,
                        style = MaterialTheme.typography.labelSmall
                    )
                    TextButton(onClick = { replyingTo = null }) {
                        Text(if (isArabic) "إلغاء" else "Cancel")
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    label = if (isArabic) "أضف تعليقاً..." else "Add a comment...",
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            onSendComment(commentText.trim(), replyingTo?.id)
                            commentText = ""
                            replyingTo = null
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(PrimaryBlue)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = if (isArabic) "إرسال التعليق" else "Send comment", tint = PureWhite)
                }
            }
        }
    }
}
