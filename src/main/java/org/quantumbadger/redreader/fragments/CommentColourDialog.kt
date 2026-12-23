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
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.common.PrefsUtility
import org.quantumbadger.redreader.compose.activity.ComposeDialogFragment
import org.quantumbadger.redreader.compose.ui.CommentColourScreen

/**
 * Dialog for choosing the colour of the text of comments.
 */
class CommentColourDialog : ComposeDialogFragment() {

	companion object {
		@JvmStatic
		fun show(activity: AppCompatActivity) {
			CommentColourDialog().show(activity.supportFragmentManager, null)
		}
	}

	@Composable
	override fun DialogContent() {

		val initialColour = remember { PrefsUtility.appearance_comment_text_colour() }
		val themeColours = remember { UserThemeColours(baseActivity) }

		CommentColourScreen(
			themeName = themeColours.themeName,
			initialColour = initialColour,
			themeTextColour = themeColours[R.attr.rrCommentBodyCol],
			themeBackground = themeColours[R.attr.rrListItemBackgroundCol],
			onCancel = ::dismiss,
			onSave = { colour ->
				PrefsUtility.set_appearance_comment_text_colour(colour)
				dismiss()
			}
		)
	}
}
