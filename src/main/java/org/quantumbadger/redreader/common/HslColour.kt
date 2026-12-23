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

import android.os.Parcelable
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import kotlinx.parcelize.Parcelize

/**
 * An opaque colour. Unlike an RGB value, this keeps its hue when it's made
 * black or white, so a colour picker doesn't jump back to red.
 *
 * @param hue From 0 to 360
 * @param saturation From 0 to 1
 * @param lightness From 0 (black) to 1 (white)
 */
@Parcelize
data class HslColour(
	val hue: Float,
	val saturation: Float,
	val lightness: Float
) : Parcelable {

	@ColorInt
	fun toColorInt() = ColorUtils.HSLToColor(floatArrayOf(hue, saturation, lightness))

	companion object {
		fun fromColorInt(@ColorInt colour: Int): HslColour {
			val hsl = FloatArray(3)
			ColorUtils.colorToHSL(colour, hsl)
			return HslColour(hsl[0], hsl[1], hsl[2])
		}
	}
}
