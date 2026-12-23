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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.common.HslColour
import org.quantumbadger.redreader.compose.theme.LocalComposeTheme
import org.quantumbadger.redreader.compose.theme.StyledText

private val rainbow = (0..360 step 60).map { Color.hsl(it.toFloat(), 1f, 0.5f) }

/**
 * Sliders for choosing the hue, saturation and lightness of a colour. Each one
 * shows the colours which can be reached by moving it.
 */
@Composable
fun ColourPicker(
	colour: HslColour,
	onColourChange: (HslColour) -> Unit,
	modifier: Modifier = Modifier
) {
	Column(modifier = modifier) {
		ColourSlider(
			label = stringResource(R.string.colour_picker_hue),
			value = colour.hue,
			maxValue = 360f,
			trackColours = rainbow,
			thumbColour = Color.hsl(colour.hue, 1f, 0.5f),
			onValueChange = { onColourChange(colour.copy(hue = it)) }
		)

		ColourSlider(
			label = stringResource(R.string.colour_picker_saturation),
			value = colour.saturation,
			maxValue = 1f,
			trackColours = listOf(0f, 1f).map { Color.hsl(colour.hue, it, colour.lightness) },
			thumbColour = Color(colour.toColorInt()),
			onValueChange = { onColourChange(colour.copy(saturation = it)) }
		)

		ColourSlider(
			label = stringResource(R.string.colour_picker_lightness),
			value = colour.lightness,
			maxValue = 1f,
			trackColours = listOf(0f, 0.5f, 1f).map {
				Color.hsl(colour.hue, colour.saturation, it)
			},
			thumbColour = Color(colour.toColorInt()),
			onValueChange = { onColourChange(colour.copy(lightness = it)) }
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColourSlider(
	label: String,
	value: Float,
	maxValue: Float,
	trackColours: List<Color>,
	thumbColour: Color,
	onValueChange: (Float) -> Unit
) {
	val theme = LocalComposeTheme.current

	// The slider is mirrored in right-to-left languages, but gradients aren't
	val gradient = when (LocalLayoutDirection.current) {
		LayoutDirection.Ltr -> trackColours
		LayoutDirection.Rtl -> trackColours.reversed()
	}

	Row(verticalAlignment = Alignment.CenterVertically) {

		// Screen readers get the label from the slider itself
		theme.reportFlow.body.StyledText(
			text = label,
			modifier = Modifier
				.weight(0.3f)
				.clearAndSetSemantics {}
		)

		Slider(
			value = value,
			onValueChange = onValueChange,
			valueRange = 0f..maxValue,
			modifier = Modifier
				.weight(0.7f)
				.semantics { contentDescription = label },
			thumb = {
				Box(
					Modifier
						.size(28.dp)
						.border(1.dp, Color.Black, CircleShape)
						.border(4.dp, Color.White, CircleShape)
						.clip(CircleShape)
						.background(thumbColour)
				)
			},
			track = {
				// The border keeps the ends visible when they match the background
				Box(
					Modifier
						.fillMaxWidth()
						.height(16.dp)
						.border(1.dp, theme.linkButton.borderColor, CircleShape)
						.clip(CircleShape)
						.background(Brush.horizontalGradient(gradient))
				)
			}
		)
	}
}
