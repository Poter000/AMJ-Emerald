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

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
  System PoterCloud (PoterCloud-Web/src/index.css):
  jeden motyw (ciemny), jeden akcent. W Emerald akcentem jest szmaragd,
  a limonka PoterCloud (acid) zostaje jako kolor trzeciorzędny.
*/
object Emerald {
    val Ink = Color(0xFF0B0B0C)
    val Ink2 = Color(0xFF121214)
    val Ink3 = Color(0xFF1A1A1D)
    val Line = Color(0xFF26262A)
    val Paper = Color(0xFFECECE8)
    val Mute = Color(0xFF8D8D88)
    val Dim = Color(0xFF807F7A)
    val Acid = Color(0xFFC5E85C)

    /** szmaragd: akcent Emerald Launcher */
    val Gem = Color(0xFF34D399)
    val GemDeep = Color(0xFF047857)
}

val emeraldDark = darkColorScheme(
    primary = Emerald.Gem,
    onPrimary = Emerald.Ink,
    primaryContainer = Color(0xFF0E3B2B),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFFC9C9C4),
    onSecondary = Emerald.Ink,
    secondaryContainer = Emerald.Line,
    onSecondaryContainer = Emerald.Paper,
    tertiary = Emerald.Acid,
    onTertiary = Emerald.Ink,
    tertiaryContainer = Color(0xFF2E3812),
    onTertiaryContainer = Color(0xFFE3F5B0),
    error = Color(0xFFFF7A70),
    onError = Emerald.Ink,
    errorContainer = Color(0xFF3B1513),
    onErrorContainer = Color(0xFFFFD6D2),
    background = Emerald.Ink,
    onBackground = Emerald.Paper,
    surface = Emerald.Ink,
    onSurface = Emerald.Paper,
    surfaceVariant = Emerald.Ink3,
    onSurfaceVariant = Color(0xFFA6A6A0),
    outline = Color(0xFF3A3A3F),
    outlineVariant = Emerald.Line,
    scrim = Color(0xFF000000),
    inverseSurface = Emerald.Paper,
    inverseOnSurface = Emerald.Ink,
    inversePrimary = Emerald.GemDeep,
    surfaceDim = Emerald.Ink,
    surfaceBright = Emerald.Ink3,
    surfaceContainerLowest = Color(0xFF070708),
    surfaceContainerLow = Color(0xFF0F0F11),
    surfaceContainer = Emerald.Ink2,
    surfaceContainerHigh = Color(0xFF17171A),
    surfaceContainerHighest = Color(0xFF1F1F23),
)

val emeraldLight = lightColorScheme(
    primary = Emerald.GemDeep,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8F2DF),
    onPrimaryContainer = Color(0xFF002116),
    secondary = Color(0xFF4A4A46),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCDCD6),
    onSecondaryContainer = Emerald.Ink,
    tertiary = Color(0xFF4F6300),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD9F08A),
    onTertiaryContainer = Color(0xFF161E00),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Emerald.Paper,
    onBackground = Emerald.Ink,
    surface = Emerald.Paper,
    onSurface = Emerald.Ink,
    surfaceVariant = Color(0xFFDEDED8),
    onSurfaceVariant = Color(0xFF55554F),
    outline = Color(0xFF8D8D88),
    outlineVariant = Color(0xFFC9C9C3),
    scrim = Color(0xFF000000),
    inverseSurface = Emerald.Ink3,
    inverseOnSurface = Emerald.Paper,
    inversePrimary = Emerald.Gem,
    surfaceDim = Color(0xFFD6D6D0),
    surfaceBright = Color(0xFFF7F7F3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F2EE),
    surfaceContainer = Color(0xFFE6E6E1),
    surfaceContainerHigh = Color(0xFFE0E0DB),
    surfaceContainerHighest = Color(0xFFDADAD4),
)
