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

package cz.lastaapps.menza.features.today.ui.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import cz.lastaapps.api.core.domain.model.dish.Dish
import cz.lastaapps.menza.R
import cz.lastaapps.menza.features.today.domain.model.TodayUserSettings
import cz.lastaapps.menza.features.today.ui.util.getPrice
import cz.lastaapps.menza.features.today.ui.util.shortName

@Composable
internal fun Modifier.dishItemSemantics(
    dish: Dish,
    userSettings: TodayUserSettings,
) = run {
    val ratingLabel = stringResource(R.string.today_list_item_semantic_rating_label)
    val ratingStar = stringResource(R.string.today_list_item_semantic_rating_star)
    val allergensLabel = stringResource(R.string.today_list_item_semantic_allergens_label)
    val allergensNone = stringResource(R.string.today_list_item_semantic_allergens_none)
    val currency = userSettings.currency.shortName()

    clearAndSetSemantics {
        role = Role.Button

        val price = dish.getPrice(userSettings.priceType, userSettings.currency)
        val priceText = "$price $currency"

        val allergens =
            (allergensLabel + dish.allergens?.joinToString(", "))
                .takeIf { dish.allergens?.isNotEmpty() == true }
                ?: allergensNone

        val rating =
            "$ratingLabel %.1f $ratingStar"
                .format(dish.rating.overallRating)
                .takeUnless { dish.rating.audience == 0u }

        text =
            listOfNotNull(dish.name, priceText, allergens, rating)
                .joinToString(", ")
                .let(::AnnotatedString)
    }
}
