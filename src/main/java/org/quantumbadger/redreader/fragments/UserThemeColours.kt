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
import android.view.ContextThemeWrapper
import androidx.annotation.ColorInt
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.common.PrefsUtility
import org.quantumbadger.redreader.common.ThemeColour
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
			AppearanceTheme.RED -> R.style.RR_Light_Red
			AppearanceTheme.GREEN -> R.style.RR_Light_Green
			AppearanceTheme.BLUE -> R.style.RR_Light_Blue
			AppearanceTheme.LTBLUE -> R.style.RR_Light_LtBlue
			AppearanceTheme.ORANGE -> R.style.RR_Light_Orange
			AppearanceTheme.GRAY -> R.style.RR_Light_Gray
			AppearanceTheme.NIGHT -> R.style.RR_Dark
			AppearanceTheme.NIGHT_LOWCONTRAST -> R.style.RR_Dark_LowContrast
			AppearanceTheme.ULTRABLACK -> R.style.RR_Dark_UltraBlack
		}
	)

	/** The background of posts and comments. */
	@get:ColorInt
	val background: Int = ThemeColour.resolve(themedContext, R.attr.rrListItemBackgroundCol)

	/** The colour in use: the user's choice, or otherwise the theme's own. */
	@ColorInt
	fun getCurrent(colour: ThemeColour) = colour.get(themedContext)

	/** The theme's own colour, ignoring the user's choice. */
	@ColorInt
	fun getDefault(colour: ThemeColour) = ThemeColour.resolve(themedContext, colour.attr)

	/** The background of this type of text, or null if it doesn't have its own. */
	@ColorInt
	fun getOwnBackground(colour: ThemeColour) =
		colour.backgroundAttr?.let { ThemeColour.resolve(themedContext, it) }
}
