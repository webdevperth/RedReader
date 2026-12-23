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

package org.quantumbadger.redreader.common

import android.graphics.Color
import android.os.Parcelable
import androidx.annotation.ColorInt
import kotlinx.parcelize.Parcelize

/**
 * An opaque colour. Unlike an RGB value, this keeps its hue when it's made
 * black or white, so a colour picker doesn't jump back to red.
 *
 * @param hue From 0 to 360
 * @param saturation From 0 to 1
 * @param value From 0 to 1
 */
@Parcelize
data class HsvColour(
	val hue: Float,
	val saturation: Float,
	val value: Float
) : Parcelable {

	@ColorInt
	fun toColorInt() = Color.HSVToColor(floatArrayOf(hue, saturation, value))

	/**
	 * Changes the hue. Greys have no visible hue, so they're replaced with the
	 * pure colour: otherwise, the change would appear to do nothing.
	 */
	fun withHue(newHue: Float) = if (saturation < MIN_VISIBLE || value < MIN_VISIBLE) {
		HsvColour(newHue, 1f, 1f)
	} else {
		copy(hue = newHue)
	}

	companion object {
		private const val MIN_VISIBLE = 0.1f

		fun fromColorInt(@ColorInt colour: Int): HsvColour {
			val hsv = FloatArray(3)
			Color.colorToHSV(colour, hsv)
			return HsvColour(hsv[0], hsv[1], hsv[2])
		}
	}
}
