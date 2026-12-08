/*
 * Emerald Launcher: an unofficial modification of Zalith Launcher 2.
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 * Modifications copyright (C) 2026 PoterCloud
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import com.movtery.zalithlauncher.R

/*
  Typografia PoterCloud: Roboto Flex (oś wdth dla szerokich nagłówków) + JetBrains Mono.
  .display     -> wdth 151, opsz 144, wght 760, tracking -0.035em
  .display-mid -> wdth 92,  opsz 144, wght 640, tracking -0.03em
*/
@OptIn(ExperimentalTextApi::class)
private fun flex(weight: Int, width: Float, opsz: Float? = null): FontFamily {
    val settings = buildList {
        add(FontVariation.weight(weight))
        add(FontVariation.width(width))
        if (opsz != null) add(FontVariation.Setting("opsz", opsz))
    }
    return FontFamily(
        Font(
            resId = R.font.roboto_flex,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(*settings.toTypedArray())
        )
    )
}

@OptIn(ExperimentalTextApi::class)
val EmeraldMono = FontFamily(
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    )
)

private val Display = flex(weight = 760, width = 151f, opsz = 144f)
private val DisplayMid = flex(weight = 640, width = 92f, opsz = 144f)
private val Body = flex(weight = 400, width = 100f)
private val BodyMedium = flex(weight = 520, width = 100f)

private val base = Typography()

private fun TextStyle.display() = copy(fontFamily = Display, fontWeight = FontWeight(760), letterSpacing = (-0.035).em)
private fun TextStyle.displayMid() = copy(fontFamily = DisplayMid, fontWeight = FontWeight(640), letterSpacing = (-0.02).em)
private fun TextStyle.body() = copy(fontFamily = Body)
private fun TextStyle.bodyMedium() = copy(fontFamily = BodyMedium)

val AppTypography = Typography(
    displayLarge = base.displayLarge.display(),
    displayMedium = base.displayMedium.display(),
    displaySmall = base.displaySmall.display(),
    headlineLarge = base.headlineLarge.display(),
    headlineMedium = base.headlineMedium.displayMid(),
    headlineSmall = base.headlineSmall.displayMid(),
    titleLarge = base.titleLarge.displayMid(),
    titleMedium = base.titleMedium.bodyMedium(),
    titleSmall = base.titleSmall.bodyMedium(),
    bodyLarge = base.bodyLarge.body(),
    bodyMedium = base.bodyMedium.body(),
    bodySmall = base.bodySmall.body(),
    labelLarge = base.labelLarge.bodyMedium(),
    labelMedium = base.labelMedium.bodyMedium(),
    labelSmall = base.labelSmall.copy(fontFamily = EmeraldMono, letterSpacing = 0.02.em),
)
