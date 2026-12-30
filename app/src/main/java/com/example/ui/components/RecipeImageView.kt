package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.model.DiscoveryRecipe
import com.example.ui.theme.LocalGlassColors

/**
 * Decodes bundled drawable resources off the main thread via Coil and downsamples
 * them to the target layout bounds, preventing SurfaceSyncGroup / UI-thread frame stalls.
 * Falls back to [painterResource] in Compose Previews ([LocalInspectionMode]).
 */
@Composable
fun BundledAsyncImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (LocalInspectionMode.current) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        val context = LocalContext.current
        val request = remember(context, resId) {
            ImageRequest.Builder(context)
                .data(resId)
                .crossfade(false)
                .allowHardware(true)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

/**
 * Unified recipe photography component for Nawashef 3.0.
 *
 * - Prefers validated remote [imageUrl] when available with Coil crossfade & center-crop
 * - Falls back cleanly to the bundled studio drawable [fallbackResId] decoded off-thread
 *   via Coil so containers are never blank, stretched, or stalling the UI thread
 * - Uses consistent rounded corners & theme-aware surface behind loading transitions
 */
@Composable
fun RecipeImageView(
    imageUrl: String,
    @DrawableRes fallbackResId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    contentScale: ContentScale = ContentScale.Crop
) {
    val glass = LocalGlassColors.current
    val context = LocalContext.current

    Box(
        modifier = modifier
            .clip(shape)
            .background(glass.glassSurfaceElevated)
    ) {
        if (imageUrl.isNotBlank() && imageUrl.startsWith("https://", ignoreCase = true)) {
            val request = remember(context, imageUrl) {
                ImageRequest.Builder(context)
                    .data(imageUrl)
                    .crossfade(true)
                    .build()
            }
            SubcomposeAsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    BundledAsyncImage(
                        resId = fallbackResId,
                        contentDescription = contentDescription,
                        contentScale = contentScale,
                        modifier = Modifier.fillMaxSize()
                    )
                },
                error = {
                    BundledAsyncImage(
                        resId = fallbackResId,
                        contentDescription = contentDescription,
                        contentScale = contentScale,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            )
        } else {
            BundledAsyncImage(
                resId = fallbackResId,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun RecipeImageView(
    recipe: DiscoveryRecipe,
    isArabic: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    contentScale: ContentScale = ContentScale.Crop
) {
    RecipeImageView(
        imageUrl = recipe.imageUrl,
        fallbackResId = recipe.imageResId,
        contentDescription = recipe.title(isArabic),
        modifier = modifier,
        shape = shape,
        contentScale = contentScale
    )
}
