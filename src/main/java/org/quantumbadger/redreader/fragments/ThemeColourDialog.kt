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

import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.core.os.bundleOf
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.common.PostTitleFonts
import org.quantumbadger.redreader.common.PrefsUtility
import org.quantumbadger.redreader.common.ThemeColour
import org.quantumbadger.redreader.compose.activity.ComposeDialogFragment
import org.quantumbadger.redreader.compose.ui.ThemeColourScreen

/**
 * Dialog for changing one of the current theme's colours.
 */
class ThemeColourDialog : ComposeDialogFragment() {

	companion object {
		/** The fragment result which is sent after a colour is saved. */
		const val RESULT_SAVED = "theme_colour_saved"

		private const val ARG_COLOUR = "colour"

		@JvmStatic
		fun show(activity: AppCompatActivity, colour: ThemeColour) {
			ThemeColourDialog().run {
				arguments = bundleOf(ARG_COLOUR to colour.name)
				show(activity.supportFragmentManager, null)
			}
		}
	}

	@Composable
	override fun DialogContent() {

		val colour = remember {
			ThemeColour.valueOf(requireNotNull(requireArguments().getString(ARG_COLOUR)))
		}
		val initialColour = remember { colour.custom }
		val themeColours = remember { UserThemeColours(baseActivity) }
		val isPostTitle = colour == ThemeColour.POST_TITLE || colour == ThemeColour.POST_TITLE_READ

		ThemeColourScreen(
			title = stringResource(colour.title),
			themeName = themeColours.themeName,
			previewText = stringResource(
				when (colour) {
					ThemeColour.POST_TITLE -> R.string.post_appearance_preview
					ThemeColour.POST_TITLE_READ -> R.string.post_appearance_preview_read
					ThemeColour.COMMENT_BODY -> R.string.comment_text_colour_preview
					else -> colour.title
				}
			),
			previewTypeface = remember {
				if (isPostTitle) {
					PrefsUtility.appearance_post_title_font()?.let(PostTitleFonts::load)
				} else {
					null
				}
			},
			initialColour = initialColour,
			themeColour = Color(themeColours.getDefault(colour)),
			background = Color(
				themeColours.getOwnBackground(colour) ?: themeColours.background
			),
			onCancel = ::dismiss,
			onSave = {
				PrefsUtility.set_appearance_theme_colour(colour, it)
				parentFragmentManager.setFragmentResult(RESULT_SAVED, bundleOf())
				dismiss()
			}
		)
	}
}
