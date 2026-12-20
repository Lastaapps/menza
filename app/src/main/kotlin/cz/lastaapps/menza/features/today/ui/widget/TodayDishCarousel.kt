/*
 *    Copyright 2026, Petr Laštovička as Lasta apps, All rights reserved
 *
 *     This file is part of Menza.
 *
 *     Menza is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Menza is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with Menza.  If not, see <https://www.gnu.org/licenses/>.
 */

@file:OptIn(ExperimentalSharedTransitionApi::class)

package cz.lastaapps.menza.features.today.ui.widget

import android.content.res.Configuration
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope.OverlayClip
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.animation.SharedTransitionScope.SharedContentState
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.CarouselState
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.zIndex
import cz.lastaapps.api.core.domain.model.dish.Dish
import cz.lastaapps.api.core.domain.model.dish.DishCategory
import cz.lastaapps.core.util.extensions.mapIf
import cz.lastaapps.menza.features.today.domain.model.TodayUserSettings
import cz.lastaapps.menza.features.today.ui.util.dishContainerKey
import cz.lastaapps.menza.features.today.ui.util.dishImageKey
import cz.lastaapps.menza.features.today.ui.util.dishTitleKey
import cz.lastaapps.menza.features.today.ui.util.key
import cz.lastaapps.menza.ui.components.NoItems
import cz.lastaapps.menza.ui.components.PullToRefreshWrapper
import cz.lastaapps.menza.ui.theme.Padding
import cz.lastaapps.menza.ui.util.AnimationScopes
import cz.lastaapps.menza.ui.util.OverlayParentClip
import cz.lastaapps.menza.ui.util.PreviewWrapper
import cz.lastaapps.menza.ui.util.sharedBounds
import cz.lastaapps.menza.ui.util.sharedContainer
import cz.lastaapps.menza.ui.util.sharedElement
import cz.lastaapps.menza.ui.util.skipToLookaheadSize
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun TodayDishCarousel(
    isLoading: Boolean,
    onRefresh: () -> Unit,
    data: ImmutableList<DishCategory>,
    onNoItems: () -> Unit,
    onDish: (Dish) -> Unit,
    onRating: (Dish) -> Unit,
    userSettings: TodayUserSettings,
    isOnMetered: Boolean,
    header: @Composable (Modifier) -> Unit,
    footer: @Composable (Modifier) -> Unit,
    scroll: LazyListState,
    scopes: AnimationScopes,
    modifier: Modifier = Modifier,
) {
    PullToRefreshWrapper(
        isRefreshing = isLoading,
        onRefresh = onRefresh,
        useAIMode = userSettings.useAIMode,
        modifier = modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            modifier =
                Modifier
                    // required so the individual items are properly clipped
                    .sharedContainer(
                        scopes,
                        "today_dish_list",
                        clipInOverlayDuringTransitionShape = MaterialTheme.shapes.large,
                    ),
        ) {
            DishContent(
                data = data,
                onDish = onDish,
                onNoItems = onNoItems,
                onRating = onRating,
                appSettings = userSettings,
                isOnMetered = isOnMetered,
                scroll = scroll,
                header = header,
                footer = footer,
                scopes = scopes,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:compose:modifier-reused-check")
private fun DishContent(
    data: ImmutableList<DishCategory>,
    onDish: (Dish) -> Unit,
    onNoItems: () -> Unit,
    onRating: (Dish) -> Unit,
    appSettings: TodayUserSettings,
    isOnMetered: Boolean,
    scroll: LazyListState,
    header: @Composable (Modifier) -> Unit,
    footer: @Composable (Modifier) -> Unit,
    scopes: AnimationScopes,
    modifier: Modifier = Modifier,
) {
    var maxWidth by remember { mutableIntStateOf(0) }
    val modifierWithPlacing = modifier.onPlaced { maxWidth = it.size.width }

    // no data handling
    if (data.isEmpty()) {
        NoItems(onNoItems, modifierWithPlacing)
        return
    }

    val preferredItemSize =
        min(
            with(LocalDensity.current) { maxWidth.toDp() } * 7 / 10,
            (196 + 32).dp,
        )

    // Prevents the lazy column from having wrong size before the screen size is resolved
    Box(
        modifier = modifierWithPlacing.fillMaxSize(),
    ) {
        if (maxWidth == 0) {
            return@Box
        }

        // showing items
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(Padding.MidSmall),
            state = scroll,
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "header") {
                header(
                    Modifier,
//                    Modifier.animateItem(),
                )
            }

            data.forEach { category ->
                item(key = category.key() + "_cat_header") {
                    DishHeader(
                        courseType = category,
                        modifier =
                            Modifier
                                .padding(bottom = Padding.Smaller),
//                                .animateItem(),
                    )
                }
                item(key = category.key() + "_content") {
                    if (category.dishList.size == 1) {
                        val dish = category.dishList.first()
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier =
                                Modifier
                                    .fillMaxWidth(),
//                                    .animateItem(),
                        ) {
                            DishItem(
                                dish = dish,
                                onDish = onDish,
                                onRating = onRating,
                                appSettings = appSettings,
                                isOnMetered = isOnMetered,
                                scopes = scopes,
                                size = null,
                                modifier =
                                    Modifier
                                        .height(preferredItemSize),
                            )
                        }
                        return@item
                    }

                    val carouselState =
                        rememberCarouselStateSafe(itemCount = category.dishList.size)

                    HorizontalMultiBrowseCarousel(
                        state = carouselState,
                        preferredItemWidth = preferredItemSize,
                        minSmallItemWidth = 64.dp,
                        maxSmallItemWidth = 128.dp,
                        itemSpacing = Padding.MidSmall,
                        modifier =
                            Modifier
                                .fillMaxWidth(),
//                            .animateItem(),
                    ) { index ->
                        // As the carousel component is broken in almost every way,
                        // higher index from previous dish list is provided to new items
                        // therefore we need to check if the index is valid
                        val dish =
                            category.dishList.getOrNull(index)
                                ?: return@HorizontalMultiBrowseCarousel

                        // outside so the computation is run one only
                        // even if progress is called multiple times
                        val progress by remember {
                            derivedStateOf {
                                carouselItemDrawInfo.let {
                                    // breakpoints
                                    val visible = 0.9f
                                    val hidden = 0.5f

                                    when (val ratio = it.size / it.maxSize) {
                                        in visible..1f -> 1f
                                        in hidden..visible -> (ratio - hidden) / (visible - hidden)
                                        in 0.0f..hidden -> 0f
                                        else -> 1f
                                    }.coerceAtLeast(0f)
                                }
                            }
                        }

                        DishItem(
                            dish = dish,
                            onDish = onDish,
                            onRating = onRating,
                            appSettings = appSettings,
                            isOnMetered = isOnMetered,
                            scopes = scopes,
                            size = { carouselItemDrawInfo.size },
                            progress = { progress },
                            modifier =
                                Modifier
                                    .height(preferredItemSize)
                                    .maskClip(MaterialTheme.shapes.extraLarge),
                        )
                    }
                }
                item(key = category.key() + "_spacer") {
                    Spacer(
                        Modifier
                            .height(Padding.Small),
//                            .animateItem(),
                    )
                }
            }

            item(key = "footer") {
                footer(
                    Modifier,
                )
            }
        }
    }
}

// TODO remove once the bug is fixed
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:compose:param-order-check")
private fun rememberCarouselStateSafe(
    initialItem: Int = 0,
    itemCount: Int,
): CarouselState =
    rememberSaveable(itemCount, saver = CarouselState.Saver) {
        CarouselState(
            currentItem = initialItem,
            currentItemOffsetFraction = 0F,
            itemCount = { itemCount },
        )
    }

@Composable
private fun DishItem(
    dish: Dish,
    onDish: (Dish) -> Unit,
    onRating: (Dish) -> Unit,
    appSettings: TodayUserSettings,
    isOnMetered: Boolean,
    scopes: AnimationScopes,
    size: (() -> Float)?,
    modifier: Modifier = Modifier,
    progress: () -> Float = { 1f },
) {
    val componentsGraphics: GraphicsLayerScope.(Alignment.Vertical) -> Unit = { alignment ->
        val translationFactor =
            when (alignment) {
                Alignment.Top -> -1f
                Alignment.Bottom -> 1f
                else -> error("Not supported")
            }
        val prog = progress()
        // hides other surface components when they are not in foreground
        alpha = prog
        translationY = 56.dp.toPx() * (1f - prog) * translationFactor
        scaleX = prog / 2f + 0.5f
        scaleY = prog / 2f + 0.5f
    }

    val shape = MaterialTheme.shapes.extraLarge
    Box(
        modifier =
            modifier
                .clickable { onDish(dish) }
                .dishItemSemantics(dish, appSettings)
                .also {
                    // this is ignored for now
                    it
                        .sharedContainer(
                            scopes,
                            dishContainerKey(dish.id),
                            // resizeMode = ResizeMode.RemeasureToBounds,
                            resizeMode =
                                ResizeMode.scaleToBounds(
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.CenterStart,
                                ),
                            clipInOverlayDuringTransition =
                                object : OverlayClip {
                                    override fun getClipPath(
                                        sharedContentState: SharedContentState,
                                        bounds: Rect,
                                        layoutDirection: LayoutDirection,
                                        density: Density,
                                    ): Path? {
                                        val newRect =
                                            size?.let {
                                                bounds.copy(
                                                    left = bounds.center.x - size() / 2f,
                                                    right = bounds.center.x + size() / 2f,
                                                )
                                                bounds.copy(
                                                    right = bounds.left + size(),
                                                )
                                            } ?: bounds
                                        return OverlayParentClip(shape)
                                            .getClipPath(
                                                sharedContentState,
                                                newRect,
                                                layoutDirection,
                                                density,
                                            )
                                    }
                                },
                        ).sharedElement(scopes, key = dishImageKey(dish.id))
                },
    ) {
        DishImageOrSupplement(
            dish,
            loadImmediately = loadImmediately(appSettings.downloadOnMetered, isOnMetered),
            ratio = null,
            modifier =
                Modifier
                    .fillMaxSize(),
            // .sharedElement(scopes, key = dishImageKey(dish.id)),
            // zoom in effect
            // the carousel does not render correctly
//                    .graphicsLayer {
//                        val max = 0.1f
//                        val scale = 1f + (1f - progress()) * max
//                        scaleX = scale
//                        scaleY = scale
//                    },
        )

        val useGradient = dish.photoLink != null
        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .graphicsLayer { componentsGraphics(Alignment.Bottom) },
            verticalArrangement = Arrangement.spacedBy(Padding.Small * -1),
        ) {
            DishBadgesColumn(
                dish,
                onRating = onRating,
                priceType = appSettings.priceType,
                currency = appSettings.currency,
                modifier =
                    Modifier
                        .zIndex(2f)
                        .align(Alignment.End)
                        .padding(horizontal = Padding.MidSmall),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .mapIf(useGradient) { it.gradient() },
            ) {
                // used to reset the marquee effect
                val isVisible by remember { derivedStateOf { progress() > 0.2f } }
                if (!isVisible) {
                    @Suppress("LABEL_NAME_CLASH")
                    return@Box
                }

                Text(
                    dish.name,
                    modifier =
                        Modifier
                            .padding(Padding.MidSmall)
                            .basicMarquee(
                                initialDelayMillis = 800,
                                repeatDelayMillis = 800,
                                iterations = Int.MAX_VALUE,
                                velocity = 69.dp, // default: 30.dp
                                spacing = MarqueeSpacing.fractionOfContainer(1f / 5f),
                            ).also {
                                it
                                    .sharedBounds(scopes, dishTitleKey(dish.id))
                                    .skipToLookaheadSize(scopes)
                            },
                    maxLines = 1,
                    color =
                        TodayDishCarouselTokens.gradientForeground.takeIf { useGradient }
                            ?: Color.Unspecified,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        remember(dish.amount, dish.allergens) {
            listOfNotNull(
                dish.amount,
                dish.allergens
                    ?.takeIf { it.isNotEmpty() }
                    ?.joinToString(","),
            ).joinToString(" • ").takeUnless { it.isBlank() }
        }?.let { text ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(Padding.MidSmall)
                        .graphicsLayer { componentsGraphics(Alignment.Top) },
            ) {
                Text(
                    text = text,
                    modifier = Modifier.padding(Padding.Small),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

private object TodayDishCarouselTokens {
    val gradientBackground = Color.DarkGray
    val gradientForeground = Color.White
}

private fun Modifier.gradient(color: Color = TodayDishCarouselTokens.gradientBackground) =
    background(
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.3f to color.copy(alpha = 0.5f),
            0.7f to color.copy(alpha = 0.8f),
            1.0f to color,
        ),
    )

@Preview(uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GradientTesting() =
    PreviewWrapper {
        Box(
            Modifier
                .background(Color.Magenta)
                .gradient(MaterialTheme.colorScheme.primary)
                .size(100.dp, 50.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Example", color = Color.White)
        }
    }
