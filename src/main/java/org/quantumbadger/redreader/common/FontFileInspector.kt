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

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer

/**
 * Reads the character map of a TrueType or OpenType font file.
 *
 * Android's own Paint.hasGlyph() can't be used to find out what a font
 * supports, as it also returns true for glyphs found in the system's fallback
 * fonts.
 */
object FontFileInspector {

	private const val TAG_TTC = 0x74746366 // "ttcf"
	private const val TAG_CMAP = 0x636D6170 // "cmap"

	private const val MAX_CMAP_BYTES = 8 * 1024 * 1024

	private val basicLatin = ('A'..'Z') + ('a'..'z') + ('0'..'9')

	/**
	 * Whether the font contains the unaccented Latin letters and digits. Returns
	 * false if the file can't be read, or isn't a valid font.
	 */
	fun supportsBasicLatin(file: File): Boolean {
		return try {
			val cmap = readCmap(file) ?: return false
			unicodeSubtableOffsets(cmap).any { subtable ->
				basicLatin.all { hasGlyph(cmap, subtable, it.code) }
			}
		} catch (_: IOException) {
			false
		} catch (_: IndexOutOfBoundsException) {
			false
		}
	}

	private fun readCmap(file: File): ByteBuffer? = RandomAccessFile(file, "r").use { input ->

		// Font collections contain several fonts: use the first, as Android does
		val fontStart = if (input.readInt() == TAG_TTC) {
			input.seek(12)
			input.readUInt32()
		} else {
			0L
		}

		input.seek(fontStart + 4)
		val tableCount = input.readUnsignedShort()

		for (i in 0 until tableCount) {
			input.seek(fontStart + 12 + i * 16L)

			val tag = input.readInt()
			input.readInt() // Checksum
			val offset = input.readUInt32()
			val length = input.readUInt32()

			if (tag == TAG_CMAP) {
				if (length > MAX_CMAP_BYTES) {
					return null
				}

				return ByteArray(length.toInt()).let {
					input.seek(offset)
					input.readFully(it)
					ByteBuffer.wrap(it)
				}
			}
		}

		return null
	}

	private fun unicodeSubtableOffsets(cmap: ByteBuffer): List<Int> {
		return (0 until cmap.uint16(2)).mapNotNull { i ->
			val record = 4 + i * 8
			val platform = cmap.uint16(record)
			val encoding = cmap.uint16(record + 2)

			val isUnicode = platform == 0
					|| (platform == 3 && (encoding == 1 || encoding == 10))

			if (isUnicode) cmap.getInt(record + 4) else null
		}
	}

	private fun hasGlyph(cmap: ByteBuffer, subtable: Int, char: Int): Boolean {
		return when (cmap.uint16(subtable)) {
			4 -> hasGlyphFormat4(cmap, subtable, char)
			12 -> hasGlyphFormat12(cmap, subtable, char)
			else -> false
		}
	}

	private fun hasGlyphFormat4(cmap: ByteBuffer, subtable: Int, char: Int): Boolean {

		val segmentBytes = cmap.uint16(subtable + 6)
		val endCodes = subtable + 14
		val startCodes = endCodes + segmentBytes + 2
		val deltas = startCodes + segmentBytes
		val rangeOffsets = deltas + segmentBytes

		for (i in 0 until segmentBytes step 2) {

			if (char > cmap.uint16(endCodes + i)) {
				continue
			}

			val start = cmap.uint16(startCodes + i)

			if (char < start) {
				return false
			}

			val delta = cmap.uint16(deltas + i)
			val rangeOffset = cmap.uint16(rangeOffsets + i)

			if (rangeOffset == 0) {
				return (char + delta) and 0xFFFF != 0
			}

			return cmap.uint16(rangeOffsets + i + rangeOffset + (char - start) * 2) != 0
		}

		return false
	}

	private fun hasGlyphFormat12(cmap: ByteBuffer, subtable: Int, char: Int): Boolean {

		for (i in 0 until cmap.getInt(subtable + 12)) {
			val group = subtable + 16 + i * 12
			val start = cmap.getInt(group)

			if (char in start..cmap.getInt(group + 4)) {
				return cmap.getInt(group + 8) + (char - start) != 0
			}
		}

		return false
	}

	private fun ByteBuffer.uint16(offset: Int) = getShort(offset).toInt() and 0xFFFF

	private fun RandomAccessFile.readUInt32() = readInt().toLong() and 0xFFFFFFFFL
}
