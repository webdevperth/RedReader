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

package org.quantumbadger.redreader.test.general

import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.quantumbadger.redreader.common.FeatureFlagHandler
import org.quantumbadger.redreader.common.FontFileInspector
import org.quantumbadger.redreader.common.General
import org.quantumbadger.redreader.common.HslColour
import org.quantumbadger.redreader.common.PostTitleFonts
import org.quantumbadger.redreader.common.PrefsUtility
import org.quantumbadger.redreader.settings.types.AppearanceTheme
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.nio.ByteBuffer

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PostAppearanceTest {

	@get:Rule
	val folder = TemporaryFolder()

	private val prefs get() = General.getSharedPrefs(RuntimeEnvironment.getApplication())

	@Before
	fun setUp() {
		val app = RuntimeEnvironment.getApplication()

		// PrefsUtility.init() would also load the app config, which isn't needed here
		mapOf(
			"mRes" to app.resources,
			"sharedPrefs" to General.getSharedPrefs(app),
			"appContext" to app
		).forEach { (name, value) ->
			PrefsUtility::class.java.getDeclaredField(name).run {
				isAccessible = true
				set(null, value)
			}
		}

		// The preferences are shared between tests
		prefs.allClone.keys.forEach { prefs.edit().putString(it, null).apply() }
	}

	private fun selectNames(vararg names: String) =
		PostTitleFonts.selectOnePerFamily(names.map(::File)).map(File::getName)

	/** A font with only a cmap table, mapping a single range of characters. */
	private fun fontFile(chars: CharRange, format: Int, collection: Boolean = false): File {

		val fontStart = if (collection) 16 else 0
		val cmapStart = fontStart + 28

		val subtable = ByteBuffer.allocate(64).apply {
			if (format == 12) {
				putShort(12).putShort(0).putInt(28).putInt(0).putInt(1)
				putInt(chars.first.code).putInt(chars.last.code).putInt(1)
			} else {
				putShort(4).putShort(32).putShort(0)
				putShort(4).putShort(0).putShort(0).putShort(0)
				putShort(chars.last.code.toShort()).putShort(0xFFFF.toShort())
				putShort(0)
				putShort(chars.first.code.toShort()).putShort(0xFFFF.toShort())
				putShort((1 - chars.first.code).toShort()).putShort(1)
				putShort(0).putShort(0)
			}
		}.array()

		val bytes = ByteBuffer.allocate(cmapStart + 12 + subtable.size).apply {
			if (collection) {
				put("ttcf".toByteArray()).putInt(0x10000).putInt(1).putInt(fontStart)
			}
			putInt(0x10000).putShort(1).putShort(0).putShort(0).putShort(0)
			put("cmap".toByteArray()).putInt(0).putInt(cmapStart).putInt(12 + subtable.size)
			putShort(0).putShort(1)
			putShort(3).putShort(if (format == 12) 10 else 1).putInt(12)
			put(subtable)
		}.array()

		return folder.newFile().apply { writeBytes(bytes) }
	}

	@Test
	fun bundledFontsSupportLatin() {
		for (name in listOf("Roboto-Light.ttf", "VeraMono.ttf")) {
			assertTrue(
				name,
				FontFileInspector.supportsBasicLatin(File("src/main/assets/fonts/$name"))
			)
		}
	}

	@Test
	fun latinSupportIsDetected() {
		for (format in listOf(4, 12)) {
			for (collection in listOf(false, true)) {
				val latin = fontFile(' '..'~', format, collection)
				val arabic = fontFile('\u0600'..'\u06FF', format, collection)
				val digitsOnly = fontFile('0'..'9', format, collection)

				assertTrue(FontFileInspector.supportsBasicLatin(latin))
				assertFalse(FontFileInspector.supportsBasicLatin(arabic))
				assertFalse(FontFileInspector.supportsBasicLatin(digitsOnly))
			}
		}
	}

	@Test
	fun invalidFontsAreRejected() {
		val empty = folder.newFile()
		val garbage = folder.newFile().apply { writeBytes(ByteArray(500) { it.toByte() }) }
		val truncated = folder.newFile().apply {
			writeBytes(File("src/main/assets/fonts/VeraMono.ttf").readBytes().copyOf(400))
		}

		assertFalse(FontFileInspector.supportsBasicLatin(empty))
		assertFalse(FontFileInspector.supportsBasicLatin(garbage))
		assertFalse(FontFileInspector.supportsBasicLatin(truncated))
		assertFalse(FontFileInspector.supportsBasicLatin(File(folder.root, "missing.ttf")))
	}

	@Test
	fun oneFontIsSelectedPerFamily() {
		assertEquals(
			listOf("Roboto-Regular.ttf", "DroidSans.ttf", "Coming-Light.ttf"),
			selectNames(
				"Roboto-Bold.ttf",
				"Roboto-Italic.ttf",
				"Roboto-Regular.ttf",
				"DroidSans-Bold.ttf",
				"DroidSans.ttf",
				"Coming-BoldItalic.ttf",
				"Coming-Light.ttf"
			)
		)
	}

	@Test
	fun fontNamesAreReadable() {
		fun name(file: String) = PostTitleFonts.displayName(File("/system/fonts/$file"))

		assertEquals("Noto Serif", name("NotoSerif-Regular.ttf"))
		assertEquals("Carrois Gothic SC", name("CarroisGothicSC-Regular.ttf"))
		assertEquals("Roboto Flex", name("RobotoFlex[wght].ttf"))
	}

	@Test
	fun unavailableFontIsNotLoaded() {
		assertNull(PostTitleFonts.load("file:/system/fonts/DoesNotExist.ttf"))
		assertNull(PostTitleFonts.load("nonsense"))
		assertNotNull(PostTitleFonts.load(PostTitleFonts.ID_VERA_MONO))
	}

	@Test
	fun coloursSurviveConversion() {
		// Otherwise, saving without changing anything could alter the colour
		for (red in 0..255 step 15) {
			for (green in 0..255 step 15) {
				for (blue in 0..255 step 15) {
					val colour = Color.rgb(red, green, blue)
					assertEquals(colour, HslColour.fromColorInt(colour).toColorInt())
				}
			}
		}
	}

	@Test
	fun hslColoursAreConvertedCorrectly() {
		for (hue in listOf(0f, 200f, 360f)) {
			assertEquals(Color.BLACK, HslColour(hue, 1f, 0f).toColorInt())
			assertEquals(Color.WHITE, HslColour(hue, 1f, 1f).toColorInt())
		}

		assertEquals(Color.RED, HslColour(0f, 1f, 0.5f).toColorInt())
		assertEquals(Color.BLUE, HslColour(240f, 1f, 0.5f).toColorInt())
		assertEquals(Color.RED, HslColour(360f, 1f, 0.5f).toColorInt())
	}

	@Test
	fun readTitlesKeepTheirColourButAreFainter() {
		val dimmed = PrefsUtility.dimPostTitleColour(0xFF123456.toInt())

		assertEquals(0x123456, dimmed and 0xFFFFFF)
		assertTrue(Color.alpha(dimmed) in 0x60..0xB0)
	}

	private fun setTheme(theme: String) = prefs.edit()
		.putString("pref_appearance_theme", theme)
		.apply()

	@Test
	fun coloursAreSavedAndReset() {
		assertNull(PrefsUtility.appearance_post_title_colour())
		assertNull(PrefsUtility.appearance_comment_text_colour())

		PrefsUtility.set_appearance_post_title_colour(0xFF00A0FF.toInt())
		PrefsUtility.set_appearance_comment_text_colour(0xFF0A0B0C.toInt())

		assertEquals(0xFF00A0FF.toInt(), PrefsUtility.appearance_post_title_colour())
		assertEquals(0xFF0A0B0C.toInt(), PrefsUtility.appearance_comment_text_colour())

		PrefsUtility.set_appearance_post_title_colour(null)

		assertNull(PrefsUtility.appearance_post_title_colour())
		assertEquals(0xFF0A0B0C.toInt(), PrefsUtility.appearance_comment_text_colour())
	}

	@Test
	fun eachThemeHasItsOwnColours() {
		val themes = AppearanceTheme.entries
		fun colour(theme: AppearanceTheme) = Color.rgb(1, 2, theme.ordinal)

		themes.forEach {
			setTheme(it.stringValue)
			assertNull(PrefsUtility.appearance_post_title_colour())
			assertNull(PrefsUtility.appearance_comment_text_colour())
			PrefsUtility.set_appearance_post_title_colour(colour(it))
			PrefsUtility.set_appearance_comment_text_colour(colour(it))
		}

		// Resetting one theme leaves the others alone
		setTheme("night")
		PrefsUtility.set_appearance_post_title_colour(null)
		PrefsUtility.set_appearance_comment_text_colour(null)

		themes.forEach {
			setTheme(it.stringValue)
			val expected = if (it == AppearanceTheme.NIGHT) null else colour(it)
			assertEquals(expected, PrefsUtility.appearance_post_title_colour())
			assertEquals(expected, PrefsUtility.appearance_comment_text_colour())
		}
	}

	@Test
	fun existingColoursMoveToCurrentThemeOnce() {
		setTheme("night")
		prefs.edit()
			.putString("pref_appearance_post_title_colour", "#112233")
			.putString("pref_appearance_comment_text_colour", "#445566")
			.apply()

		repeat(2) {
			FeatureFlagHandler.handleUpgrade(RuntimeEnvironment.getApplication())

			assertEquals(0xFF112233.toInt(), PrefsUtility.appearance_post_title_colour())
			assertEquals(0xFF445566.toInt(), PrefsUtility.appearance_comment_text_colour())
			assertFalse(prefs.contains("pref_appearance_post_title_colour"))
			assertFalse(prefs.contains("pref_appearance_comment_text_colour"))
		}

		setTheme("red")
		FeatureFlagHandler.handleUpgrade(RuntimeEnvironment.getApplication())
		assertNull(PrefsUtility.appearance_post_title_colour())
		assertNull(PrefsUtility.appearance_comment_text_colour())
	}
}
