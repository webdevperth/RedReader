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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.common.HsvColour
import java.util.Locale

private val rainbow = (0..360 step 60).map { Color.hsv(it.toFloat(), 1f, 1f) }

private const val ACCESSIBILITY_STEP = 0.1f

/**
 * A box for choosing the shade of a colour, above a rainbow slider for choosing
 * its hue.
 */
@Composable
fun ColourPicker(
	colour: HsvColour,
	onColourChange: (HsvColour) -> Unit,
	modifier: Modifier = Modifier
) {
	Column(modifier = modifier) {
		ShadeBox(colour, onColourChange)
		Spacer(Modifier.height(8.dp))
		HueSlider(colour, onColourChange)
	}
}

@Composable
private fun ShadeBox(
	colour: HsvColour,
	onColourChange: (HsvColour) -> Unit
) {
	val currentColour by rememberUpdatedState(colour)
	val currentOnColourChange by rememberUpdatedState(onColourChange)

	val description = stringResource(R.string.colour_picker_shade)
	val lighter = stringResource(R.string.colour_picker_lighter)
	val darker = stringResource(R.string.colour_picker_darker)
	val moreIntense = stringResource(R.string.colour_picker_more_intense)
	val lessIntense = stringResource(R.string.colour_picker_less_intense)

	fun action(label: String, saturationChange: Float, valueChange: Float) =
		CustomAccessibilityAction(label) {
			currentOnColourChange(currentColour.run {
				copy(
					saturation = (saturation + saturationChange).coerceIn(0f, 1f),
					value = (value + valueChange).coerceIn(0f, 1f)
				)
			})
			true
		}

	Box(
		modifier = Modifier
			.fillMaxWidth()
			.height(160.dp)
			.clip(RoundedCornerShape(8.dp))
			.semantics {
				contentDescription = description
				stateDescription = String.format(
					Locale.US,
					"#%06X",
					colour.toColorInt() and 0xFFFFFF
				)
				customActions = listOf(
					action(lighter, 0f, ACCESSIBILITY_STEP),
					action(darker, 0f, -ACCESSIBILITY_STEP),
					action(moreIntense, ACCESSIBILITY_STEP, 0f),
					action(lessIntense, -ACCESSIBILITY_STEP, 0f)
				)
			}
			.pointerInput(Unit) {

				fun select(position: Offset) = currentOnColourChange(
					currentColour.copy(
						saturation = (position.x / size.width).coerceIn(0f, 1f),
						value = 1f - (position.y / size.height).coerceIn(0f, 1f)
					)
				)

				awaitEachGesture {
					// Consume everything, so that the dialog doesn't scroll
					val down = awaitFirstDown()
					down.consume()
					select(down.position)

					drag(down.id) {
						it.consume()
						select(it.position)
					}
				}
			}
			.drawBehind {
				drawRect(
					Brush.horizontalGradient(
						listOf(Color.White, Color.hsv(colour.hue, 1f, 1f))
					)
				)
				drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))

				val centre = Offset(
					x = colour.saturation * size.width,
					y = (1f - colour.value) * size.height
				)

				drawCircle(Color.Black, 9.dp.toPx(), centre, style = Stroke(4.dp.toPx()))
				drawCircle(Color.White, 9.dp.toPx(), centre, style = Stroke(2.dp.toPx()))
			}
	)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HueSlider(
	colour: HsvColour,
	onColourChange: (HsvColour) -> Unit
) {
	val description = stringResource(R.string.colour_picker_hue)

	// The slider is mirrored in right-to-left languages, but gradients aren't
	val gradient = when (LocalLayoutDirection.current) {
		LayoutDirection.Ltr -> rainbow
		LayoutDirection.Rtl -> rainbow.reversed()
	}

	Slider(
		value = colour.hue,
		onValueChange = { onColourChange(colour.withHue(it)) },
		valueRange = 0f..360f,
		modifier = Modifier
			.fillMaxWidth()
			.semantics { contentDescription = description },
		thumb = {
			Box(
				Modifier
					.size(28.dp)
					.border(1.dp, Color.Black, CircleShape)
					.border(4.dp, Color.White, CircleShape)
					.clip(CircleShape)
					.background(Color.hsv(colour.hue, 1f, 1f))
			)
		},
		track = {
			Box(
				Modifier
					.fillMaxWidth()
					.height(16.dp)
					.clip(CircleShape)
					.background(Brush.horizontalGradient(gradient))
			)
		}
	)
}
