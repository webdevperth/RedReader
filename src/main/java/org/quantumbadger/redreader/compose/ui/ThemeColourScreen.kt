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

import android.graphics.Typeface
import androidx.annotation.ColorInt
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.quantumbadger.redreader.common.HslColour
import org.quantumbadger.redreader.compose.ctx.RRComposeContextTest

/**
 * @param previewTypeface Null for the default font
 * @param initialColour Null for the theme's own colour
 */
@Composable
fun ThemeColourScreen(
	title: String,
	themeName: String,
	previewText: String,
	previewTypeface: Typeface?,
	@ColorInt initialColour: Int?,
	themeColour: Color,
	background: Color,
	onCancel: () -> Unit,
	onSave: (colour: Int?) -> Unit
) {
	var colour by rememberSaveable {
		mutableStateOf(initialColour?.let(HslColour::fromColorInt))
	}

	AppearanceDialogLayout(
		title = title,
		themeName = themeName,
		onReset = { colour = null },
		onCancel = onCancel,
		onOk = { onSave(colour?.toColorInt()) }
	) {
		AppearancePreviewBox(background) {
			Text(
				text = previewText,
				color = colour?.let { Color(it.toColorInt()) } ?: themeColour,
				fontFamily = remember(previewTypeface) {
					previewTypeface?.let { FontFamily(it) }
				},
				fontSize = 14.sp
			)
		}

		Spacer(Modifier.height(8.dp))

		TextColourPicker(
			colour = colour,
			themeColour = themeColour,
			onColourChange = { colour = it }
		)
	}
}

@Composable
@Preview
private fun PreviewThemeColourScreen() {
	RRComposeContextTest {
		ThemeColourScreen(
			title = "Title, unread",
			themeName = "Red",
			previewText = "This is how a post title will look",
			previewTypeface = null,
			initialColour = 0xFF1565C0.toInt(),
			themeColour = Color.Black,
			background = Color.White,
			onCancel = {},
			onSave = {}
		)
	}
}
