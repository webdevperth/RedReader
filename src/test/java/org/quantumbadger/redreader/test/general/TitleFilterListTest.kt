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
import android.net.Uri
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.activities.PostListingActivity
import org.quantumbadger.redreader.cache.CacheRequest
import org.quantumbadger.redreader.common.General
import org.quantumbadger.redreader.common.GenericFactory
import org.quantumbadger.redreader.common.PrefsUtility
import org.quantumbadger.redreader.common.TitleFilterList
import org.quantumbadger.redreader.common.datastream.MemoryDataStream
import org.quantumbadger.redreader.common.time.TimestampUTC
import org.quantumbadger.redreader.fragments.PostListingFragment
import org.quantumbadger.redreader.reddit.RedditPostListItem
import org.quantumbadger.redreader.adapters.PostListingManager
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.util.UUID

/** Loads posts into real lists, and changes the title filters while the lists are paused. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TitleFilterListTest {

	private val app get() = RuntimeEnvironment.getApplication()
	private val prefs get() = General.getSharedPrefs(app)

	private var controller: ActivityController<PostListingActivity>? = null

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

	@After
	fun tearDown() {
		controller?.pause()?.stop()?.destroy()
	}

	@Suppress("UNCHECKED_CAST")
	private fun <E> Any.field(name: String): E = javaClass.getDeclaredField(name).let {
		it.isAccessible = true
		it.get(this) as E
	}

	private val fragment get() = controller!!.get().field<PostListingFragment>("fragment")
	private val recyclerView get() = fragment.field<RecyclerView>("mRecyclerView")
	private val manager get() = fragment.field<PostListingManager>("mPostListingManager")
	private val layoutManager get() = recyclerView.layoutManager as LinearLayoutManager

	private fun open(path: String) {
		controller = Robolectric.buildActivity(
			PostListingActivity::class.java,
			Intent(Intent.ACTION_VIEW, Uri.parse("https://www.reddit.com$path"))
		).setup()
	}

	/** Answers the list's current request, in place of Reddit. */
	private fun load(ids: IntRange, title: (Int) -> String) {

		val children = ids.joinToString(",") {
			"""{"kind": "t3", "data": {"id": "p$it", "name": "t3_p$it", "title": "${title(it)}",
				"subreddit": "test", "author": "someone", "domain": "self.test", "num_comments": 0, "score": 1, "created_utc": 1700000000,
				"is_self": true, "url": "https://www.reddit.com/r/test/comments/p$it/",
				"permalink": "/r/test/comments/p$it/"}}"""
		}

		val json = """{"kind": "Listing", "data": {"children": [$children]}}"""
		val stream = MemoryDataStream(json.toByteArray())

		fragment.field<CacheRequest>("mRequest").notifyDataStreamComplete(
			GenericFactory { stream.inputStream },
			TimestampUTC.now(),
			UUID.randomUUID(),
			false,
			"application/json"
		)

		layOut()
	}

	private fun layOut() {
		ShadowLooper.idleMainLooper()
		recyclerView.measure(
			View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
			View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY)
		)
		recyclerView.layout(0, 0, 400, 800)
		ShadowLooper.idleMainLooper()
	}

	/** Pauses the list while the action runs, as if the title filters page was open. */
	private fun whilePaused(action: () -> Unit) {
		controller!!.pause()
		action()
		ShadowLooper.idleMainLooper()
		controller!!.resume()
		layOut()
	}

	private fun setFilters(vararg filters: String) =
		PrefsUtility.pref_title_filters_set(filters.toList())

	private fun items() = (0 until manager.adapter.itemCount).map(manager::getItemAtPosition)

	private fun shownPosts() = items().filterIsInstance<RedditPostListItem>()
		.map { it.post.src.idAlone.removePrefix("p").toInt() }

	private fun postAt(position: Int) =
		(manager.getItemAtPosition(position) as RedditPostListItem).post

	private fun emptyText() = controller!!.get()
		.findViewById<TextView>(R.id.empty_view_text)?.text?.toString()

	private fun animal(id: Int) = if (id % 2 == 0) "A cat, number $id" else "A bird, number $id"

	@Test
	fun postsAreFilteredWhenLoaded() {
		setFilters("bird")
		open("/")
		load(1..6, ::animal)
		assertEquals(listOf(2, 4, 6), shownPosts())
	}

	@Test
	fun titlesAreDecodedBeforeFiltering() {
		setFilters("cats & dogs")
		open("/")
		load(1..2) { if (it == 1) "Cats &amp; dogs" else "Cats" }
		assertEquals(listOf(2), shownPosts())
	}

	@Test
	fun switchesDecideWhichListsAreFiltered() {
		setFilters("bird")

		val lists = mapOf(
			"/" to TitleFilterList.FRONT_PAGE,
			"/r/popular" to TitleFilterList.POPULAR,
			"/r/all" to TitleFilterList.ALL,
			"/r/all-test" to TitleFilterList.ALL,
			"/r/one+two" to null,
			"/user/someone/saved" to null
		)

		for ((path, list) in lists) {
			for (enabled in listOf(true, false)) {
				TitleFilterList.entries.forEach {
					// The other lists have the opposite setting, to check they have no effect
					PrefsUtility.pref_title_filters_set_apply_to(it, (it == list) == enabled)
				}

				open(path)
				load(1..4, ::animal)

				val expected = if (list != null && enabled) listOf(2, 4) else listOf(1, 2, 3, 4)
				assertEquals("$path $enabled", expected, shownPosts())
				tearDown()
			}
		}

		controller = null
	}

	@Test
	fun changesAreAppliedOnReturnWithoutReloadingOrScrolling() {
		open("/")
		load(1..60, ::animal)
		assertEquals((1..60).toList(), shownPosts())

		// 30 is an even number, so it's a cat
		layoutManager.scrollToPositionWithOffset(shownPosts().indexOf(30) + 1, -7)
		layOut()

		fun topPost() = postAt(layoutManager.findFirstVisibleItemPosition()).src.idAlone
		fun topOffset() = recyclerView.getChildAt(0).top

		assertEquals("p30", topPost())
		val offset = topOffset()
		val fragmentBefore = fragment

		whilePaused {
			setFilters("bird")
			ShadowLooper.idleMainLooper()
			// Nothing happens until the page is closed
			assertEquals(60, shownPosts().size)
		}

		assertEquals((2..60 step 2).toList(), shownPosts())
		assertEquals("p30", topPost())
		assertEquals(offset, topOffset())

		whilePaused { setFilters() }

		assertEquals((1..60).toList(), shownPosts())
		assertEquals("p30", topPost())
		assertEquals(offset, topOffset())

		// Turning off the switch for this list has the same effect as removing the filters
		whilePaused { setFilters("bird") }
		whilePaused {
			PrefsUtility.pref_title_filters_set_apply_to(TitleFilterList.FRONT_PAGE, false)
		}
		assertEquals((1..60).toList(), shownPosts())
		assertEquals("p30", topPost())

		assertSame(fragmentBefore, fragment)
	}

	@Test
	fun remainingPostsStayPutIfTheTopOneIsFiltered() {
		open("/")
		load(1..60, ::animal)
		layoutManager.scrollToPositionWithOffset(shownPosts().indexOf(31) + 1, 0)
		layOut()

		fun topOf(id: Int) =
			layoutManager.findViewByPosition(shownPosts().indexOf(id) + 1)!!.top

		val before = topOf(32)
		assertTrue(before > 0)
		whilePaused { setFilters("bird") }
		assertEquals(before, topOf(32))
	}

	@Test
	fun placeIsKeptIfEverythingOnScreenIsFiltered() {
		open("/")
		load(1..90) { if (it in 26..65) "A bird" else "A cat" }
		layoutManager.scrollToPositionWithOffset(shownPosts().indexOf(31) + 1, 0)
		layOut()
		assertEquals("A bird", postAt(layoutManager.findLastVisibleItemPosition()).src.title)

		whilePaused { setFilters("bird") }

		assertEquals("p66", postAt(layoutManager.findFirstVisibleItemPosition()).src.idAlone)
	}

	@Test
	fun emptyMessageFollowsTheFilters() {
		open("/")
		load(1..3) { "A bird" }
		load(IntRange.EMPTY) { "" }
		assertEquals(listOf(1, 2, 3), shownPosts())
		assertEquals(null, emptyText())

		whilePaused { setFilters("bird") }
		assertEquals(emptyList<Int>(), shownPosts())
		assertEquals(app.getString(R.string.no_posts_yet_hidden), emptyText())

		whilePaused { setFilters("bird", "cat") }
		assertEquals(app.getString(R.string.no_posts_yet_hidden), emptyText())

		whilePaused { setFilters() }
		assertEquals(listOf(1, 2, 3), shownPosts())
		assertEquals(null, emptyText())
	}

	@Test
	fun nextPageIsRequestedIfTooFewPostsAreLeft() {
		open("/")
		load(1..60) { "A bird" }

		val requestBefore = fragment.field<CacheRequest?>("mRequest")
		whilePaused { setFilters("bird") }

		val request = fragment.field<CacheRequest?>("mRequest")
		assertNotSame(requestBefore, request)
		assertTrue(request!!.url.toString(), request.url.toString().contains("after=t3_p60"))

		load(61..62) { "A cat" }
		assertEquals(listOf(61, 62), shownPosts())
	}

	@Test
	fun loadingStopsIfRedditGoesBackToAnEarlierPage() {
		setFilters("bird")
		open("/")
		load(1..3) { "A bird" }
		load(4..6) { "A bird" }
		assertEquals(null, emptyText())
		load(1..3) { "A bird" }

		assertEquals(null, fragment.field<CacheRequest?>("mRequest"))
		assertEquals(app.getString(R.string.no_posts_yet_hidden), emptyText())
	}

	@Test
	fun reappearingPostsAreNotMarkedAsRead() {
		prefs.edit().putBoolean("pref_behaviour_mark_posts_as_read_on_scroll", true).apply()
		setFilters("bird")

		open("/")
		load(1..80, ::animal)

		recyclerView.scrollBy(0, 1500)
		layOut()
		val top = layoutManager.findFirstVisibleItemPosition()
		assertTrue("$top", top > 4)

		whilePaused { setFilters() }
		recyclerView.scrollBy(0, 1)
		layOut()

		val nextUnmarked = fragment.field<Int>("mMarkReadOnScrollNextPosition")
		assertEquals(layoutManager.findFirstVisibleItemPosition(), nextUnmarked)

		val above = items().take(nextUnmarked).filterIsInstance<RedditPostListItem>()
			.map { it.post }
		val (cats, birds) = above.partition { it.src.title.contains("cat") }

		assertTrue(cats.isNotEmpty() && birds.isNotEmpty())
		assertTrue(cats.all { it.isRead })
		assertFalse(birds.any { it.isRead })
	}
}
