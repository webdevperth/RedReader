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

package org.quantumbadger.redreader.test.titlefilter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.quantumbadger.redreader.adapters.GroupedRecyclerViewAdapter;
import org.quantumbadger.redreader.adapters.PostListingManager;
import org.quantumbadger.redreader.common.General;
import org.quantumbadger.redreader.common.PrefsUtility;
import org.quantumbadger.redreader.reddit.RedditPostListItem;
import org.quantumbadger.redreader.reddit.url.PostListingURL;
import org.quantumbadger.redreader.reddit.url.RedditURLParser;
import org.quantumbadger.redreader.reddit.url.SubredditPostListURL;
import org.quantumbadger.redreader.titlefilter.TitleFilterScope;
import org.quantumbadger.redreader.titlefilter.TitlePattern;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The post list side of the title filter: which lists it applies to, and how filtered posts are
 * hidden and shown again in place, without the list being rebuilt.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class PostListTitleFilterTest {

	private static Application app() {
		return RuntimeEnvironment.getApplication();
	}

	@Before
	public void initPrefs() throws ReflectiveOperationException {

		// As TitleFilterActivityTest: PrefsUtility.init() doesn't work under Robolectric, and
		// General caches the preferences, which would otherwise leak between tests
		final Field cachedPrefsField = General.class.getDeclaredField("mPrefs");
		cachedPrefsField.setAccessible(true);
		((AtomicReference<?>)cachedPrefsField.get(null)).set(null);

		final Field resField = PrefsUtility.class.getDeclaredField("mRes");
		resField.setAccessible(true);
		resField.set(null, app().getResources());

		final Field prefsField = PrefsUtility.class.getDeclaredField("sharedPrefs");
		prefsField.setAccessible(true);
		prefsField.set(null, General.getSharedPrefs(app()));

		final Field contextField = PrefsUtility.class.getDeclaredField("appContext");
		contextField.setAccessible(true);
		contextField.set(null, app());
	}

	private static PostListingURL listing(final String url) {
		final RedditURLParser.RedditURL result = RedditURLParser.parse(Uri.parse(url));
		assertNotNull(url, result);
		return (PostListingURL)result;
	}

	private static RedditPostListItem post(final boolean hiddenByTitleFilter) {
		// The post itself is only needed to draw the item, which these tests don't
		return new RedditPostListItem(null, null, null, false, hiddenByTitleFilter);
	}

	/** The posts the list shows, in order. */
	private static List<RedditPostListItem> shown(final PostListingManager manager) {

		final GroupedRecyclerViewAdapter adapter = manager.getAdapter();
		final ArrayList<RedditPostListItem> result = new ArrayList<>();

		for(int i = 0; i < adapter.getItemCount(); i++) {
			final GroupedRecyclerViewAdapter.Item<?> item = adapter.getItemAtPosition(i);
			if(item instanceof RedditPostListItem) {
				result.add((RedditPostListItem)item);
			}
		}

		return result;
	}

	/** Records the changes the adapter tells the RecyclerView about. */
	private static final class ChangeLog extends RecyclerView.AdapterDataObserver {

		final ArrayList<String> changes = new ArrayList<>();

		@Override
		public void onChanged() {
			changes.add("everything changed");
		}

		@Override
		public void onItemRangeInserted(final int positionStart, final int itemCount) {
			changes.add("inserted " + itemCount + " at " + positionStart);
		}

		@Override
		public void onItemRangeRemoved(final int positionStart, final int itemCount) {
			changes.add("removed " + itemCount + " at " + positionStart);
		}

		@Override
		public void onItemRangeMoved(final int from, final int to, final int itemCount) {
			changes.add("moved " + itemCount + " from " + from + " to " + to);
		}

		@Override
		public void onItemRangeChanged(final int positionStart, final int itemCount) {
			changes.add("updated " + itemCount + " at " + positionStart);
		}
	}

	@NonNull
	private static ChangeLog watch(final PostListingManager manager) {
		final ChangeLog log = new ChangeLog();
		manager.getAdapter().registerAdapterDataObserver(log);
		return log;
	}

	// Which lists are filtered

	@Test
	public void frontPagePopularAndAllHaveScopes() {

		assertEquals(
				TitleFilterScope.FRONT_PAGE,
				TitleFilterScope.forListing(SubredditPostListURL.getFrontPage()));

		assertEquals(
				TitleFilterScope.POPULAR,
				TitleFilterScope.forListing(SubredditPostListURL.getPopular()));

		assertEquals(
				TitleFilterScope.ALL,
				TitleFilterScope.forListing(SubredditPostListURL.getAll()));

		assertEquals(
				TitleFilterScope.FRONT_PAGE,
				TitleFilterScope.forListing(listing("https://www.reddit.com/top?t=week")));

		assertEquals(
				TitleFilterScope.ALL,
				TitleFilterScope.forListing(listing("https://www.reddit.com/r/all/new")));
	}

	@Test
	public void allWithSubredditsTakenOutCountsAsAll() {
		assertEquals(
				TitleFilterScope.ALL,
				TitleFilterScope.forListing(listing("https://www.reddit.com/r/all-pics-funny")));
	}

	@Test
	public void otherListsHaveNoScope() {

		final String[] urls = {
				"https://www.reddit.com/r/pics",
				"https://www.reddit.com/r/pics+funny",
				"https://www.reddit.com/user/someone/submitted",
				"https://www.reddit.com/user/someone/m/somemulti",
				"https://www.reddit.com/search?q=cats",
				"https://www.reddit.com/r/pics/search?q=cats&restrict_sr=on",
		};

		for(final String url : urls) {
			assertNull(url, TitleFilterScope.forListing(listing(url)));
		}
	}

	// Which filters apply to a list

	@Test
	public void listWithNoScopeIsNotFiltered() {
		PrefsUtility.pref_title_filters_set(Collections.singletonList("cat"));
		assertNull(TitleFilterScope.matcherFor(null));
	}

	@Test
	public void listIsNotFilteredWhenItsSwitchIsOff() {

		PrefsUtility.pref_title_filters_set(Collections.singletonList("cat"));
		PrefsUtility.pref_title_filter_scopes_set(
				EnumSet.of(TitleFilterScope.FRONT_PAGE, TitleFilterScope.POPULAR));

		assertNull(TitleFilterScope.matcherFor(TitleFilterScope.ALL));
		assertNotNull(TitleFilterScope.matcherFor(TitleFilterScope.FRONT_PAGE));
		assertNotNull(TitleFilterScope.matcherFor(TitleFilterScope.POPULAR));
	}

	@Test
	public void listIsNotFilteredWhenThereAreNoFilters() {
		for(final TitleFilterScope scope : TitleFilterScope.values()) {
			assertNull(scope.name(), TitleFilterScope.matcherFor(scope));
		}
	}

	@Test
	public void allThreeListsAreFilteredByDefault() {

		PrefsUtility.pref_title_filters_set(Arrays.asList("cat", "=^gift"));

		for(final TitleFilterScope scope : TitleFilterScope.values()) {

			final TitlePattern.TitleMatcher matcher = TitleFilterScope.matcherFor(scope);
			assertNotNull(scope.name(), matcher);

			assertTrue(matcher.matches("My cat sat on the mat"));
			assertTrue(matcher.matches("Gift wrapping a shirt"));
			assertFalse(matcher.matches("Concatenate these strings"));
			assertFalse(matcher.matches("A gift for my mum"));
		}
	}

	@Test
	public void matcherUsesTheFiltersAsTheyAreNow() {

		PrefsUtility.pref_title_filters_set(Collections.singletonList("cat"));
		final TitlePattern.TitleMatcher before = TitleFilterScope.matcherFor(TitleFilterScope.ALL);

		PrefsUtility.pref_title_filters_set(Collections.singletonList("dog"));
		final TitlePattern.TitleMatcher after = TitleFilterScope.matcherFor(TitleFilterScope.ALL);

		assertNotNull(before);
		assertNotNull(after);
		assertTrue(before.matches("A cat"));
		assertFalse(after.matches("A cat"));
		assertTrue(after.matches("A dog"));
	}

	// Hiding and showing posts in the list

	@Test
	public void filteredPostsAreAddedHidden() {

		final PostListingManager manager = new PostListingManager(app());

		final RedditPostListItem first = post(false);
		final RedditPostListItem filtered = post(true);
		final RedditPostListItem third = post(false);

		manager.addPosts(Arrays.asList(first, filtered, third));

		assertEquals(Arrays.asList(first, third), shown(manager));
	}

	@Test
	public void batchOfOnlyFilteredPostsShowsNothing() {

		final PostListingManager manager = new PostListingManager(app());

		manager.addPosts(Arrays.asList(post(true), post(true)));

		assertTrue(shown(manager).isEmpty());
	}

	@Test
	public void postsComeBackInTheirOldPlace() {

		final PostListingManager manager = new PostListingManager(app());

		final RedditPostListItem a = post(false);
		final RedditPostListItem b = post(true);
		final RedditPostListItem c = post(false);
		final RedditPostListItem d = post(true);
		final RedditPostListItem e = post(false);

		manager.addPosts(Arrays.asList(a, b, c));
		manager.addPosts(Arrays.asList(d, e));

		assertEquals(Arrays.asList(a, c, e), shown(manager));

		// As when the filter that hid them is deleted
		b.setHiddenByTitleFilter(false);
		d.setHiddenByTitleFilter(false);
		manager.updateHiddenStatus();

		assertEquals(Arrays.asList(a, b, c, d, e), shown(manager));

		// As when a filter is added that hides others
		a.setHiddenByTitleFilter(true);
		c.setHiddenByTitleFilter(true);
		manager.updateHiddenStatus();

		assertEquals(Arrays.asList(b, d, e), shown(manager));
	}

	@Test
	public void changingFiltersOnlyInsertsAndRemovesTheChangedPosts() {

		final PostListingManager manager = new PostListingManager(app());

		final RedditPostListItem a = post(false);
		final RedditPostListItem b = post(true);
		final RedditPostListItem c = post(false);
		final RedditPostListItem d = post(false);

		manager.addPosts(Arrays.asList(a, b, c, d));

		final ChangeLog log = watch(manager);

		b.setHiddenByTitleFilter(false);
		d.setHiddenByTitleFilter(true);
		manager.updateHiddenStatus();

		// No "everything changed", which would make the list lose its place
		assertEquals(Arrays.asList("inserted 1 at 1", "removed 1 at 3"), log.changes);
	}

	@Test
	public void updatingWithNoChangeTellsTheListNothing() {

		final PostListingManager manager = new PostListingManager(app());
		manager.addPosts(Arrays.asList(post(false), post(true), post(false)));

		final ChangeLog log = watch(manager);
		manager.updateHiddenStatus();

		assertTrue(log.changes.toString(), log.changes.isEmpty());
	}

	@Test
	public void addingPostsWithNoneFilteredOnlyInsertsThem() {

		final PostListingManager manager = new PostListingManager(app());
		manager.addPosts(Arrays.asList(post(false), post(true)));

		final ChangeLog log = watch(manager);
		manager.addPosts(Arrays.asList(post(false), post(false)));

		assertEquals(Collections.singletonList("inserted 2 at 1"), log.changes);
	}

	// The message saying there are no posts

	@Test
	public void emptyViewCanBeShownAndHidden() {

		final PostListingManager manager = new PostListingManager(app());
		final int countBefore = manager.getAdapter().getItemCount();

		assertFalse(manager.isEmptyViewShown());

		manager.showEmptyView(new View(app()));

		assertTrue(manager.isEmptyViewShown());
		assertEquals(countBefore + 1, manager.getAdapter().getItemCount());

		manager.hideEmptyView();

		assertFalse(manager.isEmptyViewShown());
		assertEquals(countBefore, manager.getAdapter().getItemCount());

		// Hiding it again is harmless
		manager.hideEmptyView();
		assertEquals(countBefore, manager.getAdapter().getItemCount());
	}

	@Test
	public void showingEmptyViewAgainReplacesIt() {

		final PostListingManager manager = new PostListingManager(app());
		final int countBefore = manager.getAdapter().getItemCount();

		manager.showEmptyView(new View(app()));
		manager.showEmptyView(new View(app()));

		assertEquals(countBefore + 1, manager.getAdapter().getItemCount());
	}

	@Test
	public void emptyViewGoesAfterHiddenPostsAndPostsReturnBeforeIt() {

		final PostListingManager manager = new PostListingManager(app());

		final RedditPostListItem a = post(true);
		final RedditPostListItem b = post(true);

		manager.addPosts(Arrays.asList(a, b));
		manager.showEmptyView(new View(app()));

		final GroupedRecyclerViewAdapter adapter = manager.getAdapter();
		final GroupedRecyclerViewAdapter.Item<?> emptyView = adapter.getItemAtPosition(0);
		assertFalse(emptyView instanceof RedditPostListItem);

		// As PostListingFragment does when a filter is deleted and posts are shown again
		a.setHiddenByTitleFilter(false);
		b.setHiddenByTitleFilter(false);
		manager.updateHiddenStatus();
		manager.hideEmptyView();

		assertEquals(Arrays.asList(a, b), shown(manager));
		assertSame(a, adapter.getItemAtPosition(0));
		assertSame(b, adapter.getItemAtPosition(1));
		assertFalse(manager.isEmptyViewShown());
	}
}
