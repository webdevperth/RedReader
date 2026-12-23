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

import android.util.TypedValue
import android.view.ContextThemeWrapper
import androidx.annotation.AttrRes
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.common.PostTitleFont
import org.quantumbadger.redreader.common.PostTitleFonts
import org.quantumbadger.redreader.common.PrefsUtility
import org.quantumbadger.redreader.compose.activity.ComposeDialogFragment
import org.quantumbadger.redreader.compose.ui.PostAppearanceScreen
import org.quantumbadger.redreader.compose.ui.PostTitleThemeColours
import org.quantumbadger.redreader.settings.types.AppearanceTheme

/**
 * Dialog for choosing the font and colour of the titles in post lists.
 */
class PostAppearanceDialog : ComposeDialogFragment() {

	companion object {
		@JvmStatic
		fun show(activity: AppCompatActivity) {
			PostAppearanceDialog().show(activity.supportFragmentManager, null)
		}
	}

	@Composable
	override fun DialogContent() {

		val fonts by produceState(emptyList<PostTitleFont>()) {
			value = withContext(Dispatchers.IO) { PostTitleFonts.list() }
		}

		val initialFont = remember { PrefsUtility.appearance_post_title_font() }
		val initialColour = remember { PrefsUtility.appearance_post_title_colour() }
		val themeColours = remember { getThemeColours() }

		PostAppearanceScreen(
			fonts = fonts,
			initialFontId = initialFont,
			initialColour = initialColour,
			themeColours = themeColours,
			onCancel = ::dismiss,
			onSave = { fontId, colour ->
				PrefsUtility.set_appearance_post_title(fontId, colour)
				dismiss()
			}
		)
	}

	// The settings screens don't use the theme chosen by the user, so it has to
	// be applied here to show what the post list will look like
	private fun getThemeColours(): PostTitleThemeColours {

		val context = ContextThemeWrapper(
			baseActivity,
			when (PrefsUtility.appearance_theme()) {
				AppearanceTheme.NIGHT -> R.style.RR_Dark
				AppearanceTheme.NIGHT_LOWCONTRAST -> R.style.RR_Dark_LowContrast
				AppearanceTheme.ULTRABLACK -> R.style.RR_Dark_UltraBlack
				// The light themes only differ in their toolbar colours
				else -> R.style.RR_Light_Red
			}
		)

		fun colour(@AttrRes attr: Int) = TypedValue().run {
			context.theme.resolveAttribute(attr, this, true)
			Color(data)
		}

		return PostTitleThemeColours(
			title = colour(R.attr.rrPostTitleCol),
			readTitle = colour(R.attr.rrPostTitleReadCol),
			background = colour(R.attr.rrListItemBackgroundCol)
		)
	}
}
