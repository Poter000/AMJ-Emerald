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

package com.movtery.zalithlauncher.ui.theme.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ui.theme.EmeraldMono

/**
 * Znak Emerald w stylu nawigacji PoterCloud: kwadrat w kolorze akcentu + szeroki napis.
 * Druga linia to wymagany przez licencję Zalith Launcher 2 dopisek o nieoficjalnej modyfikacji
 * oraz „powered by PoterCloud”.
 */
@Composable
fun EmeraldBrand(
    modifier: Modifier = Modifier,
    showTagline: Boolean = true,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(3.dp)
                )
        )
        Column {
            Text(
                text = stringResource(R.string.emerald_brand),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 17.sp,
                    lineHeight = 18.sp,
                    letterSpacing = (-0.02).em
                ),
                maxLines = 1
            )
            if (showTagline) {
                Text(
                    text = stringResource(R.string.emerald_tagline),
                    fontFamily = EmeraldMono,
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    color = LocalContentColor.current.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
