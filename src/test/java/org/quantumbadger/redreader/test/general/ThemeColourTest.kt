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

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.preference.PreferenceFragmentCompat
import androidx.recyclerview.widget.RecyclerView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.common.General
import org.quantumbadger.redreader.common.PrefsUtility
import org.quantumbadger.redreader.common.RRThemeAttributes
import org.quantumbadger.redreader.common.ThemeColour
import org.quantumbadger.redreader.fragments.ThemeColourDialog
import org.quantumbadger.redreader.fragments.UserThemeColours
import org.quantumbadger.redreader.settings.SettingsActivity
import org.quantumbadger.redreader.settings.types.AppearanceTheme
import org.quantumbadger.redreader.views.SubredditSearchQuickLinks
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
// Tall enough to show every setting at once
@Config(sdk = [35], qualifiers = "w400dp-h3000dp")
class ThemeColourTest {

	private val app get() = RuntimeEnvironment.getApplication()
	private val prefs get() = General.getSharedPrefs(app)

	@Before
	fun setUp() {
		// PrefsUtility.init() would also load the app config, which isn't needed here
		mapOf(
			"mRes" to app.resources,
			"sharedPrefs" to prefs,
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

	private fun setTheme(theme: AppearanceTheme) = prefs.edit()
		.putString("pref_appearance_theme", theme.stringValue)
		.apply()

	private fun testColour(colour: ThemeColour) = Color.rgb(1, 2, colour.ordinal + 1)

	private fun openPage() = Robolectric.buildActivity(
		SettingsActivity::class.java,
		Intent().putExtra(SettingsActivity.EXTRA_PANEL, SettingsActivity.PANEL_COLOURS)
	).setup().get().also { ShadowLooper.idleMainLooper() }

	private fun textViews(view: View): List<TextView> = when (view) {
		is TextView -> listOf(view)
		is ViewGroup -> (0 until view.childCount).flatMap { textViews(view.getChildAt(it)) }
		else -> emptyList()
	}

	private fun SettingsActivity.fragment() = supportFragmentManager
		.findFragmentById(R.id.single_fragment_container) as PreferenceFragmentCompat

	private fun SettingsActivity.row(colour: ThemeColour): TextView {
		val title = getString(colour.title)
		return textViews(fragment().listView).single {
			it.text.toString().trim('\u00A0') == title
		}
	}

	@Test
	fun keysAreUnique() {
		assertEquals(21, ThemeColour.entries.map { it.key }.toSet().size)
	}

	@Test
	fun everyThemeShowsItsOwnColoursByDefault() {
		AppearanceTheme.entries.forEach { theme ->
			setTheme(theme)
			val activity = openPage()

			// This is how the rest of the app gets its colours
			val themed = Robolectric.buildActivity(SettingsActivity::class.java).get()
			PrefsUtility.applyTheme(themed)

			ThemeColour.entries.forEach { colour ->
				val row = activity.row(colour)
				assertEquals(
					"$theme $colour",
					ThemeColour.resolve(themed, colour.attr),
					row.currentTextColor
				)
				assertEquals(255, Color.alpha(row.currentTextColor))

				val span = (row.text as? Spanned)
					?.getSpans(0, row.length(), BackgroundColorSpan::class.java)
					?.singleOrNull()

				assertEquals(
					colour.backgroundAttr?.let { ThemeColour.resolve(themed, it) },
					span?.backgroundColor
				)
			}

			assertEquals(
				ThemeColour.resolve(themed, R.attr.rrListItemBackgroundCol),
				(activity.fragment().requireView().background as ColorDrawable).color
			)
		}
	}

	@Test
	fun rowsShowChosenColoursAsSoonAsTheyAreSaved() {
		val activity = openPage()

		fun saved() {
			activity.supportFragmentManager.setFragmentResult(
				ThemeColourDialog.RESULT_SAVED,
				android.os.Bundle()
			)
			ShadowLooper.idleMainLooper()
		}

		ThemeColour.entries.forEach {
			PrefsUtility.set_appearance_theme_colour(it, testColour(it))
		}
		saved()

		ThemeColour.entries.forEach {
			assertEquals(testColour(it), activity.row(it).currentTextColor)
		}

		ThemeColour.entries.forEach { PrefsUtility.set_appearance_theme_colour(it, null) }
		saved()

		val defaults = UserThemeColours(activity)
		ThemeColour.entries.forEach {
			assertNull(it.custom)
			assertEquals(defaults.getDefault(it), activity.row(it).currentTextColor)
		}
	}

	@Test
	fun clickingRowOpensPopup() {
		val activity = openPage()
		var row: View = activity.row(ThemeColour.LABEL_GOLD)
		while (row.parent !is RecyclerView) {
			row = row.parent as View
		}
		row.performClick()
		activity.supportFragmentManager.executePendingTransactions()

		val dialog = activity.supportFragmentManager.fragments
			.filterIsInstance<ThemeColourDialog>()
			.singleOrNull()

		assertNotNull(dialog)
		assertEquals("LABEL_GOLD", dialog!!.requireArguments().getString("colour"))
	}

	@Test
	fun appUsesChosenColours() {
		val activity = Robolectric.buildActivity(SettingsActivity::class.java).get()
		PrefsUtility.applyTheme(activity)

		ThemeColour.entries.forEach {
			PrefsUtility.set_appearance_theme_colour(it, testColour(it))
		}

		val attributes = RRThemeAttributes(activity)

		mapOf(
			ThemeColour.COMMENT_HEADER_BOLD to attributes.rrCommentHeaderBoldCol,
			ThemeColour.COMMENT_USERNAME to attributes.rrCommentHeaderAuthorCol,
			ThemeColour.SCORE_UPVOTED to attributes.rrPostSubtitleUpvoteCol,
			ThemeColour.SCORE_DOWNVOTED to attributes.rrPostSubtitleDownvoteCol,
			ThemeColour.LABEL_FLAIR to attributes.rrFlairTextCol,
			ThemeColour.LABEL_GOLD to attributes.rrGoldTextCol,
			ThemeColour.LABEL_CROSSPOST to attributes.rrCrosspostTextCol,
			ThemeColour.COMMENT_HEADER to attributes.rrCommentHeaderCol,
			ThemeColour.COMMENT_BODY to attributes.rrCommentBodyCol,
			ThemeColour.MAIN_TEXT to attributes.rrMainTextCol
		).forEach { (colour, actual) -> assertEquals(testColour(colour), actual) }

		val buttons = LayoutInflater.from(activity)
			.inflate(R.layout.subreddit_search_quick_links, null) as SubredditSearchQuickLinks

		textViews(buttons).forEach {
			assertEquals(testColour(ThemeColour.QUICK_LINK_BUTTON), it.currentTextColor)
			it.isEnabled = false
			assertEquals(Color.parseColor("#999999"), it.currentTextColor)
		}
	}
}
