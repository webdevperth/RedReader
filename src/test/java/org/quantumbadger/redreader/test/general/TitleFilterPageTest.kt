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

import android.content.ComponentName
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.PopupMenu
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.children
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.activities.OptionsMenuUtility
import org.quantumbadger.redreader.activities.TitleFilterActivity
import org.quantumbadger.redreader.activities.ViewsBaseActivity
import org.quantumbadger.redreader.common.General
import org.quantumbadger.redreader.common.PrefsBackup
import org.quantumbadger.redreader.common.PrefsUtility
import org.quantumbadger.redreader.common.TitleFilterList
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import java.io.ByteArrayOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TitleFilterPageTest {

	class MenuActivity : ViewsBaseActivity(), OptionsMenuUtility.OptionsMenuSubredditsListener {
		override fun onRefreshSubreddits() = Unit
	}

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

	// ---- Menu

	private fun createMenuActivity(): MenuActivity {
		Shadows.shadowOf(app.packageManager)
			.addActivityIfNotPresent(ComponentName(app, MenuActivity::class.java))

		return Robolectric.buildActivity(MenuActivity::class.java).get()
			.also { PrefsUtility.applyTheme(it) }
	}

	private fun createMenu(
		activity: MenuActivity,
		main: Boolean,
		posts: Boolean,
		comments: Boolean
	): Menu = PopupMenu(activity, View(activity)).menu.also {
		OptionsMenuUtility.prepare(
			activity, it, main, posts, comments, false, false, false, false, false, false,
			null, false, false, null, null
		)
	}

	private fun titles(menu: Menu) = menu.children.map { it.title.toString() }.toList()

	@Test
	fun menuItemIsDirectlyAboveSubmitPost() {
		val activity = createMenuActivity()

		// A list of posts, and both of the two-pane layouts
		for ((main, comments) in listOf(false to false, true to false, false to true)) {
			val titles = titles(createMenu(activity, main, true, comments))
			assertTrue("$titles", "Title Filters" in titles)
			assertEquals(titles.indexOf("Submit Post") - 1, titles.indexOf("Title Filters"))
		}

		assertFalse("Title Filters" in titles(createMenu(activity, true, false, false)))
		assertFalse("Title Filters" in titles(createMenu(activity, false, false, true)))
	}

	@Test
	fun menuItemOpensPage() {
		val activity = createMenuActivity()
		val menu = createMenu(activity, false, true, false)
		val item = menu.children.first { it.title == "Title Filters" }

		menu.performIdentifierAction(item.itemId, 0)

		assertEquals(
			TitleFilterActivity::class.java.name,
			Shadows.shadowOf(activity).nextStartedActivity.component?.className
		)
	}

	@Test
	fun menuItemCanBeHidden() {
		prefs.edit().putString("pref_menus_appbar_title_filters", "-1").apply()
		val titles = titles(createMenu(createMenuActivity(), false, true, false))
		assertFalse("Title Filters" in titles)
	}

	// ---- Page

	private fun openPage() =
		Robolectric.buildActivity(TitleFilterActivity::class.java).setup().get()

	private fun rows(page: TitleFilterActivity) =
		page.findViewById<ViewGroup>(R.id.title_filter_items).children.toList()

	private fun shownFilters(page: TitleFilterActivity) = rows(page).map {
		it.findViewById<TextView>(R.id.title_filter_item_text).text.toString()
	}

	private fun isEmptyTextShown(page: TitleFilterActivity) =
		page.findViewById<View>(R.id.title_filter_empty).visibility == View.VISIBLE

	private fun tapAdd(page: TitleFilterActivity): AlertDialog {
		val menu = PopupMenu(page, View(page)).menu
		page.onCreateOptionsMenu(menu)
		assertEquals(listOf("Add"), titles(menu))
		menu.performIdentifierAction(menu.getItem(0).itemId, 0)
		return latestDialog()
	}

	private fun latestDialog(): AlertDialog {
		ShadowLooper.idleMainLooper()
		return ShadowDialog.getLatestDialog() as AlertDialog
	}

	private fun press(dialog: AlertDialog, button: Int) {
		dialog.getButton(button).performClick()
		ShadowLooper.idleMainLooper()
	}

	private fun enter(dialog: AlertDialog, text: String) {
		dialog.findViewById<EditText>(R.id.editbox)!!.setText(text)
		press(dialog, AlertDialog.BUTTON_POSITIVE)
	}

	private fun error(dialog: AlertDialog) =
		dialog.findViewById<TextInputLayout>(R.id.editbox_layout)!!.error?.toString()

	@Test
	fun filtersCanBeAddedEditedAndDeleted() {
		val page = openPage()
		assertTrue(isEmptyTextShown(page))

		// These include the characters used to separate and escape the saved filters
		val filters = listOf("zebra", "a;b\\", "=\\bdeal;?s\\b")
		filters.forEach {
			val dialog = tapAdd(page)
			enter(dialog, it)
			assertFalse(dialog.isShowing)
		}

		assertEquals(filters, shownFilters(page))
		assertEquals(filters, PrefsUtility.pref_title_filters())
		assertFalse(isEmptyTextShown(page))

		// They're still there, in the same order, when the page is opened again
		assertEquals(filters, shownFilters(openPage()))

		rows(page)[1].findViewById<View>(R.id.title_filter_item_text).performClick()
		latestDialog().let {
			assertEquals("a;b\\", it.findViewById<EditText>(R.id.editbox)!!.text.toString())
			enter(it, "Bird*")
		}
		assertEquals(listOf("zebra", "Bird*", filters[2]), shownFilters(page))

		rows(page)[0].findViewById<View>(R.id.title_filter_item_delete).performClick()
		press(latestDialog(), AlertDialog.BUTTON_NEGATIVE)
		assertEquals(3, PrefsUtility.pref_title_filters().size)

		rows(page)[0].findViewById<View>(R.id.title_filter_item_delete).performClick()
		press(latestDialog(), AlertDialog.BUTTON_POSITIVE)
		assertEquals(listOf("Bird*", filters[2]), shownFilters(page))
		assertEquals(listOf("Bird*", filters[2]), PrefsUtility.pref_title_filters())
	}

	@Test
	fun unusableFiltersAreExplainedAndCanBeCorrected() {
		PrefsUtility.pref_title_filters_set(listOf("bird", "cat"))
		val page = openPage()
		val dialog = tapAdd(page)

		mapOf(
			"" to "Enter a filter.",
			"=" to "Enter a regex after the =.",
			"=*x" to "This isn't a valid regex. The problem is near character 2.",
			"*" to "This would hide almost everything.",
			"BIRD" to "This filter is already in the list."
		).forEach { (filter, message) ->
			enter(dialog, filter)
			assertTrue(dialog.isShowing)
			assertEquals(message, error(dialog))
			assertEquals(filter, dialog.findViewById<EditText>(R.id.editbox)!!.text.toString())
		}

		assertEquals(listOf("bird", "cat"), PrefsUtility.pref_title_filters())

		enter(dialog, "dog")
		assertFalse(dialog.isShowing)
		assertEquals(listOf("bird", "cat", "dog"), PrefsUtility.pref_title_filters())

		// A filter doesn't count as a duplicate of itself
		rows(page)[0].findViewById<View>(R.id.title_filter_item_text).performClick()
		enter(latestDialog(), "Bird")
		assertEquals(listOf("Bird", "cat", "dog"), PrefsUtility.pref_title_filters())
	}

	@Test
	fun addingCanBeCancelled() {
		val page = openPage()
		val dialog = tapAdd(page)
		dialog.findViewById<EditText>(R.id.editbox)!!.setText("bird")
		press(dialog, AlertDialog.BUTTON_NEGATIVE)

		assertFalse(dialog.isShowing)
		assertTrue(PrefsUtility.pref_title_filters().isEmpty())
	}

	@Test
	fun switchesAreOnByDefaultAndSaved() {
		fun switches(page: TitleFilterActivity) =
			page.findViewById<ViewGroup>(R.id.title_filter_switches).children
				.map { it as MaterialSwitch }
				.toList()

		val switches = switches(openPage())
		assertEquals(listOf("Front Page", "Popular", "All"), switches.map { it.text })
		assertTrue(switches.all { it.isChecked })

		switches[1].performClick()

		assertEquals(listOf(true, false, true), switches(openPage()).map { it.isChecked })
		assertFalse(PrefsUtility.pref_title_filters_apply_to(TitleFilterList.POPULAR))
	}

	@Test
	fun filtersAreIncludedInBackups() {
		val page = openPage()
		val filters = listOf("a;b\\", "=bird")
		PrefsUtility.pref_title_filters_set(filters)
		PrefsUtility.pref_title_filters_set_apply_to(TitleFilterList.ALL, false)

		fun await(action: (Runnable) -> Unit) {
			val done = CountDownLatch(1)
			action(Runnable { done.countDown() })
			assertTrue(done.await(20, TimeUnit.SECONDS))
			ShadowLooper.idleMainLooper()
		}

		val backup = ByteArrayOutputStream()
		await { PrefsBackup.backup(page, { backup }, it) }

		PrefsUtility.pref_title_filters_set(emptyList())
		PrefsUtility.pref_title_filters_set_apply_to(TitleFilterList.ALL, true)

		await { PrefsBackup.restore(page, { backup.toByteArray().inputStream() }, it) }

		assertEquals(filters, PrefsUtility.pref_title_filters())
		assertFalse(PrefsUtility.pref_title_filters_apply_to(TitleFilterList.ALL))
		assertNull(ShadowDialog.getLatestDialog())
	}
}
