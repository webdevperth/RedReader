/*******************************************************************************
 * This file is part of RedReader.
 *
 * RedReader is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * RedReader is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with RedReader.  If not, see <http://www.gnu.org/licenses/>.
 ******************************************************************************/

package org.quantumbadger.redreader.fragments

import android.content.Context
import android.util.TypedValue
import android.view.ContextThemeWrapper
import androidx.annotation.AttrRes
import androidx.compose.ui.graphics.Color
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.common.PrefsUtility
import org.quantumbadger.redreader.settings.types.AppearanceTheme

/**
 * Looks up colours in the theme chosen by the user. The settings screens don't
 * use that theme, so this is needed to show there how something will look in the
 * rest of the app.
 */
class UserThemeColours(context: Context) {

	private val theme = PrefsUtility.appearance_theme()

	/** The translated name of the theme. */
	val themeName: String = context.resources.run {
		val index = getStringArray(R.array.pref_appearance_theme_return)
			.indexOf(theme.stringValue)

		getStringArray(R.array.pref_appearance_theme)[index]
	}

	private val themedContext = ContextThemeWrapper(
		context,
		when (theme) {
			AppearanceTheme.NIGHT -> R.style.RR_Dark
			AppearanceTheme.NIGHT_LOWCONTRAST -> R.style.RR_Dark_LowContrast
			AppearanceTheme.ULTRABLACK -> R.style.RR_Dark_UltraBlack
			// The light themes only differ in their toolbar colours
			else -> R.style.RR_Light_Red
		}
	)

	operator fun get(@AttrRes attr: Int) = TypedValue().run {
		themedContext.theme.resolveAttribute(attr, this, true)
		Color(data)
	}
}
