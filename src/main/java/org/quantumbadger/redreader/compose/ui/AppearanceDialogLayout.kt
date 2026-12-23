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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.common.HslColour
import org.quantumbadger.redreader.compose.theme.LocalComposeTheme
import org.quantumbadger.redreader.compose.theme.StyledText

/**
 * A dialog for changing how something looks in the current theme, with Reset,
 * Cancel, and OK buttons.
 */
@Composable
fun AppearanceDialogLayout(
	title: String,
	themeName: String,
	onReset: () -> Unit,
	onCancel: () -> Unit,
	onOk: () -> Unit,
	content: @Composable ColumnScope.() -> Unit
) {
	val theme = LocalComposeTheme.current.reportFlow

	Box(
		modifier = Modifier
			.fillMaxWidth()
			.padding(24.dp),
		contentAlignment = Alignment.Center
	) {
		Surface(
			modifier = Modifier
				.widthIn(max = 560.dp)
				.fillMaxWidth(),
			shape = RoundedCornerShape(12.dp),
			color = theme.background
		) {
			Column(modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)) {

				theme.title.StyledText(
					text = title,
					modifier = Modifier
						.padding(horizontal = 24.dp)
						.semantics { heading() }
				)

				theme.body.StyledText(
					text = stringResource(R.string.appearance_dialog_theme, themeName),
					modifier = Modifier.padding(horizontal = 24.dp)
				)

				Column(
					modifier = Modifier
						.weight(1f, fill = false)
						.verticalScroll(rememberScrollState())
						.padding(horizontal = 24.dp)
				) {
					Spacer(Modifier.height(16.dp))
					content()
				}

				Row(
					modifier = Modifier
						.fillMaxWidth()
						.padding(horizontal = 16.dp, vertical = 4.dp),
					verticalAlignment = Alignment.CenterVertically
				) {
					TextButton(onClick = onReset) {
						Text(stringResource(R.string.post_appearance_reset))
					}

					Spacer(Modifier.weight(1f))

					TextButton(onClick = onCancel) {
						Text(stringResource(R.string.dialog_cancel))
					}

					TextButton(onClick = onOk) {
						Text(stringResource(android.R.string.ok))
					}
				}
			}
		}
	}
}

/** A box for showing sample text on the background it will have in the app. */
@Composable
fun AppearancePreviewBox(
	background: Color,
	content: @Composable ColumnScope.() -> Unit
) {
	val shape = RoundedCornerShape(8.dp)

	Column(
		modifier = Modifier
			.fillMaxWidth()
			.border(1.dp, LocalComposeTheme.current.linkButton.borderColor, shape)
			.background(background, shape)
			.padding(horizontal = 12.dp, vertical = 10.dp),
		content = content
	)
}

/**
 * A colour picker for text which has the theme's own colour by default.
 *
 * @param colour Null for the theme's own colour
 */
@Composable
fun TextColourPicker(
	colour: HslColour?,
	themeColour: Color,
	onColourChange: (HslColour) -> Unit
) {
	val themeHsl = HslColour.fromColorInt(themeColour.toArgb())

	ColourPicker(
		colour = colour ?: themeHsl,
		onColourChange = {
			// If the theme's own colour is black, white or grey, then changing
			// only its hue would have no visible effect
			onColourChange(
				if (colour == null && themeHsl.saturation == 0f && it.hue != themeHsl.hue) {
					HslColour(it.hue, 1f, 0.5f)
				} else {
					it
				}
			)
		}
	)
}
