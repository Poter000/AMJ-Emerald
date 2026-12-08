/*
 * Emerald Launcher: an unofficial modification of Zalith Launcher 2.
 * Copyright (C) 2026 PoterCloud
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

package com.movtery.zalithlauncher.emerald

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import java.io.File

/**
 * Domyślna instalacja Emerald: Minecraft 1.21.11 + Fabric + mody (paczka .mrpack w assets).
 * Instalowana automatycznie przy pierwszym uruchomieniu launchera; flaga ustawia się
 * dopiero po udanej instalacji, więc przerwana instalacja wznowi się przy następnym starcie.
 */
object EmeraldDefaultPack {
    const val VERSION_NAME = "Emerald 1.21.11"
    private const val ASSET = "emerald/emerald-1.21.11.mrpack"
    private const val PREFS = "emerald"
    /** podbić, gdy zmieni się zawartość paczki i ma się zainstalować ponownie */
    private const val KEY_INSTALLED = "default_pack_installed_v1"

    fun isInstalled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_INSTALLED, false)

    fun markInstalled(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_INSTALLED, true) }
    }

    /** Kopiuje paczkę z assets do cache i zwraca jej Uri (wywoływać poza wątkiem UI). */
    fun prepare(context: Context): Uri {
        val out = File(context.cacheDir, "emerald-default.mrpack")
        context.assets.open(ASSET).use { input ->
            out.outputStream().use { input.copyTo(it) }
        }
        return Uri.fromFile(out)
    }
}
