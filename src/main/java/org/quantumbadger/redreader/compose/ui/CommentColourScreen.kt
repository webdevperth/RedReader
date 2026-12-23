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

package org.quantumbadger.redreader.compose.ui

import androidx.annotation.ColorInt
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.common.HslColour
import org.quantumbadger.redreader.compose.ctx.RRComposeContextTest
import org.quantumbadger.redreader.compose.prefs.LocalComposePrefs

/**
 * @param initialColour Null for the theme's own colour
 */
@Composable
fun CommentColourScreen(
	themeName: String,
	@ColorInt initialColour: Int?,
	themeTextColour: Color,
	themeBackground: Color,
	onCancel: () -> Unit,
	onSave: (colour: Int?) -> Unit
) {
	var colour by rememberSaveable {
		mutableStateOf(initialColour?.let(HslColour::fromColorInt))
	}

	AppearanceDialogLayout(
		title = stringResource(R.string.pref_appearance_comment_text_colour_title),
		themeName = themeName,
		onReset = { colour = null },
		onCancel = onCancel,
		onOk = { onSave(colour?.toColorInt()) }
	) {
		AppearancePreviewBox(themeBackground) {
			Text(
				text = stringResource(R.string.comment_text_colour_preview),
				color = colour?.let { Color(it.toColorInt()) } ?: themeTextColour,
				fontSize = 13.sp * LocalComposePrefs.current.appearanceFontScaleBodyText
			)
		}

		Spacer(Modifier.height(8.dp))

		TextColourPicker(
			colour = colour,
			themeColour = themeTextColour,
			onColourChange = { colour = it }
		)
	}
}

@Composable
@Preview
private fun PreviewCommentColourScreen() {
	RRComposeContextTest {
		CommentColourScreen(
			themeName = "Red",
			initialColour = 0xFF1565C0.toInt(),
			themeTextColour = Color.Black,
			themeBackground = Color.White,
			onCancel = {},
			onSave = {}
		)
	}
}
