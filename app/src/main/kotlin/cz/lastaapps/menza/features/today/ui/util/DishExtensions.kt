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

package cz.lastaapps.menza.features.today.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import cz.lastaapps.api.core.domain.model.WeekDish
import cz.lastaapps.api.core.domain.model.dish.Dish
import cz.lastaapps.api.core.domain.model.dish.DishCategory
import cz.lastaapps.api.core.domain.model.rating.RatingCategory
import cz.lastaapps.api.core.domain.model.rating.RatingCategory.PORTION_SIZE
import cz.lastaapps.api.core.domain.model.rating.RatingCategory.TASTE
import cz.lastaapps.api.core.domain.model.rating.RatingCategory.WORTHINESS
import cz.lastaapps.menza.R
import cz.lastaapps.menza.features.settings.domain.model.Currency
import cz.lastaapps.menza.features.settings.domain.model.PriceType
import cz.lastaapps.menza.features.settings.domain.model.PriceType.Discounted
import cz.lastaapps.menza.features.settings.domain.model.PriceType.Normal
import cz.lastaapps.menza.features.settings.domain.model.PriceType.Unset

const val RADEGAST_12_PRICE = 52f

@Suppress("NOTHING_TO_INLINE")
inline fun DishCategory.key() =
    buildString {
        append(nameShort)
        append(name)
    }

@Suppress("NOTHING_TO_INLINE")
inline fun Dish.key(category: DishCategory?) =
    buildString {
        category?.let { append(it.someName) }
        append(name)
        append(amount)
        append(priceNormal)
        append(priceDiscounted)
    }

fun Dish.getPrice(
    type: PriceType,
    currency: Currency,
) = when (type) {
    Discounted -> priceDiscounted ?: priceNormal
    Normal -> priceNormal
    Unset -> priceNormal
}?.applyExchangeRate(currency)
    ?.formatPrice()

fun WeekDish.getPrice(
    type: PriceType,
    currency: Currency,
) = when (type) {
    Discounted -> priceDiscounted ?: priceNormal
    Normal -> priceNormal
    Unset -> priceNormal
}?.applyExchangeRate(currency)?.formatPrice()

fun Float.applyExchangeRate(currency: Currency) =
    when (currency) {
        Currency.NONE -> null

        Currency.CZK -> this

        // based on Strahov Bar 10 - check for price change needed at least once a week
        // last updated 29th September
        // Sep 29th 2025 -> 49 Kč
        // Oct  7th 2026 -> 52 Kč
        Currency.BEER -> this / RADEGAST_12_PRICE

        // TODO update me every year
        // based on Czech National Bank: https://www.kurzy.cz/kurzy-men/jednotny-kurz/
        // data from 2025
        Currency.EUR -> this / 24.660f

        Currency.USD -> this / 21.840f
    }

fun Float.formatPrice() =
    if (this.mod(1f) == 0f) {
        "%.0f".format(this)
    } else {
        "%.2f".format(this)
    }

@Composable
fun Currency.shortName() =
    when (this) {
        Currency.NONE -> ""
        Currency.CZK -> stringResource(id = R.string.currency_name_short_czech)
        Currency.BEER -> stringResource(id = R.string.currency_name_short_beer)
        Currency.EUR -> stringResource(id = R.string.currency_name_short_eur)
        Currency.USD -> stringResource(id = R.string.currency_name_short_usd)
    }

@Composable
fun allergenForId(id: Int): Pair<String, String>? {
    val labels = stringArrayResource(R.array.allergens_title)
    val descriptions = stringArrayResource(R.array.allergens_descriptions)
    if (id - 1 !in labels.indices) return null
    return labels[id - 1] to descriptions[id - 1]
}

@Composable
fun RatingCategory.toText() =
    when (this) {
        TASTE -> R.string.rating_category_taste
        PORTION_SIZE -> R.string.rating_category_portion_size
        WORTHINESS -> R.string.rating_category_worthiness
    }.let { stringResource(it) }
