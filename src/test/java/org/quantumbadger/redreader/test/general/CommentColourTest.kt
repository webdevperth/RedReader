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

import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.common.General
import org.quantumbadger.redreader.common.PrefsUtility
import org.quantumbadger.redreader.common.RRThemeAttributes
import org.quantumbadger.redreader.common.ThemeColour
import org.quantumbadger.redreader.reddit.RedditCommentListItem
import org.quantumbadger.redreader.reddit.kthings.JsonUtils
import org.quantumbadger.redreader.reddit.kthings.RedditThing
import org.quantumbadger.redreader.reddit.prepared.RedditParsedComment
import org.quantumbadger.redreader.reddit.prepared.RedditRenderableComment
import org.quantumbadger.redreader.settings.SettingsActivity
import org.quantumbadger.redreader.views.RedditCommentView
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CommentColourTest {

	private fun textViews(view: View): List<TextView> = when (view) {
		is TextView -> listOf(view)
		is ViewGroup -> (0 until view.childCount).flatMap { textViews(view.getChildAt(it)) }
		else -> emptyList()
	}

	@Test
	fun commentTextUsesChosenColour() {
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

		PrefsUtility.set_appearance_theme_colour(ThemeColour.COMMENT_BODY, null)

		val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
		PrefsUtility.applyTheme(activity)
		val themeColour = RRThemeAttributes(activity).rrCommentBodyCol

		val html = "<div><p>Plain</p><blockquote><p>Quote</p></blockquote>" +
			"<ul><li>Bullet</li></ul></div>"

		val json = """{"kind": "t1", "data": {"id": "abc", "name": "t1_abc", "author": "someone",
			"created_utc": 1700000000, "body": "Plain", "body_html": "$html"}}"""

		val comment = JsonUtils.decodeRedditThingFromStream(json.byteInputStream())
			.let { (it as RedditThing.Comment).data }

		val item = RedditCommentListItem(
			RedditRenderableComment(
				RedditParsedComment(comment, activity), null, null, "", true, false, true
			),
			null,
			null,
			activity,
			null
		)

		fun bodyColours() = RedditCommentView(
			activity,
			RRThemeAttributes(activity),
			null,
			null
		).run {
			reset(activity, item)
			textViews(findViewById(R.id.view_reddit_comment_bodyholder))
				.filter { it.text.toString() in setOf("Plain", "Quote", "Bullet") }
				.map { it.currentTextColor }
		}

		assertEquals(List(3) { themeColour }, bodyColours())

		PrefsUtility.set_appearance_theme_colour(ThemeColour.COMMENT_BODY, 0xFF00A0FF.toInt())
		assertEquals(List(3) { 0xFF00A0FF.toInt() }, bodyColours())

		PrefsUtility.set_appearance_theme_colour(ThemeColour.COMMENT_BODY, null)
	}
}
