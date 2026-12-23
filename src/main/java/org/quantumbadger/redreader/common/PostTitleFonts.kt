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

import android.graphics.Typeface
import android.graphics.fonts.SystemFonts
import android.os.Build
import android.util.Log
import androidx.annotation.WorkerThread
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference

/**
 * @param id A value which can be stored in the preferences, and passed to
 * [PostTitleFonts.load].
 */
data class PostTitleFont(
	val id: String,
	val name: String,
	val typeface: Typeface
)

/**
 * The fonts which can be used for post titles: those installed on the device,
 * and those bundled with the app.
 */
object PostTitleFonts {

	private const val TAG = "PostTitleFonts"

	private const val PREFIX_FILE = "file:"

	const val ID_ROBOTO_LIGHT = "bundled:roboto_light"
	const val ID_VERA_MONO = "bundled:vera_mono"

	private val wordBoundary = Regex("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])")

	// The most recently loaded font. Every post in a list uses the same one.
	private val cached = AtomicReference<Pair<String, Typeface>?>()

	/**
	 * Returns null if the font isn't available, for example if the preferences
	 * were restored from a backup made on another device.
	 */
	@JvmStatic
	fun load(id: String): Typeface? {

		// These have their own cache, and may still be loading
		when (id) {
			ID_ROBOTO_LIGHT -> return Fonts.getRobotoLightOrAlternative()
			ID_VERA_MONO -> return Fonts.getVeraMonoOrAlternative()
		}

		cached.get()?.let {
			if (it.first == id) {
				return it.second
			}
		}

		return loadFile(id)?.also { cached.set(id to it) }
	}

	private fun loadFile(id: String): Typeface? {

		val file = File(id.removePrefix(PREFIX_FILE))

		if (!id.startsWith(PREFIX_FILE) || !file.canRead()) {
			Log.w(TAG, "Font not available: $id")
			return null
		}

		return try {
			Typeface.createFromFile(file)
		} catch (e: RuntimeException) {
			Log.e(TAG, "Failed to load font: $id", e)
			null
		}
	}

	/**
	 * Lists one font per family, leaving out those which can't display Latin
	 * text.
	 */
	@WorkerThread
	fun list(): List<PostTitleFont> {

		val bundled = listOf(
			PostTitleFont(ID_ROBOTO_LIGHT, "Roboto Light", Fonts.getRobotoLightOrAlternative()),
			PostTitleFont(ID_VERA_MONO, "Vera Mono", Fonts.getVeraMonoOrAlternative())
		)

		val installed = selectOnePerFamily(findInstalledFonts())
			.filter(FontFileInspector::supportsBasicLatin)
			.mapNotNull { file ->
				val id = PREFIX_FILE + file.path
				loadFile(id)?.let { PostTitleFont(id, displayName(file), it) }
			}

		return (bundled + installed).sortedBy { it.name.lowercase(Locale.ROOT) }
	}

	private fun findInstalledFonts(): List<File> {

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
			val files = SystemFonts.getAvailableFonts().mapNotNull { it.file }.distinct()

			if (files.isNotEmpty()) {
				return files
			}
		}

		return File("/system/fonts").listFiles().orEmpty().filter {
			it.extension.lowercase(Locale.ROOT) in setOf("ttf", "otf", "ttc")
		}
	}

	/**
	 * Font files are named "Family-Style.ttf", so prefer the regular style of
	 * each family.
	 */
	fun selectOnePerFamily(files: List<File>): List<File> = files
		.groupBy(::family)
		.values
		.map { family -> family.minWith(compareBy(::styleRank, File::getName)) }

	fun displayName(file: File) = family(file)
		.replace('_', ' ')
		.replace(wordBoundary, " ")

	// Variable fonts may have a suffix listing their axes, such as "[wght]"
	private fun baseName(file: File) = file.nameWithoutExtension.substringBefore('[')

	private fun family(file: File) = baseName(file).substringBefore('-')

	private fun styleRank(file: File): Int {
		val style = baseName(file).substringAfter('-', "").lowercase(Locale.ROOT)

		return when {
			style == "regular" -> 0
			style.isEmpty() -> 1
			"italic" in style -> 4
			style == "medium" || style == "vf" -> 2
			else -> 3
		}
	}
}
