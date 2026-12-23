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

import androidx.annotation.StringRes
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.reddit.url.PostListingURL
import org.quantumbadger.redreader.reddit.url.RedditURLParser
import org.quantumbadger.redreader.reddit.url.SubredditPostListURL

/**
 * The lists of posts which the title filters can be applied to. Each has a switch on the title
 * filters page, in this order.
 */
enum class TitleFilterList(
	@field:StringRes @get:StringRes val prefKey: Int,
	@field:StringRes @get:StringRes val label: Int,
	private vararg val types: SubredditPostListURL.Type
) {
	FRONT_PAGE(
		R.string.pref_title_filters_apply_frontpage_key,
		R.string.mainmenu_frontpage,
		SubredditPostListURL.Type.FRONTPAGE
	),
	POPULAR(
		R.string.pref_title_filters_apply_popular_key,
		R.string.title_filters_list_popular,
		SubredditPostListURL.Type.POPULAR
	),
	ALL(
		R.string.pref_title_filters_apply_all_key,
		R.string.title_filters_list_all,
		SubredditPostListURL.Type.ALL,
		SubredditPostListURL.Type.ALL_SUBTRACTION
	);

	private fun contains(url: PostListingURL) =
		url.pathType() == RedditURLParser.SUBREDDIT_POST_LISTING_URL
				&& url.asSubredditPostListURL().type in types

	companion object {

		/** The filter to use for a list of posts, given the current preferences. */
		@JvmStatic
		fun filterFor(url: PostListingURL): TitleFilter {

			val isFiltered = entries.any {
				it.contains(url) && PrefsUtility.pref_title_filters_apply_to(it)
			}

			return if (isFiltered) {
				TitleFilter.of(PrefsUtility.pref_title_filters())
			} else {
				TitleFilter.NONE
			}
		}
	}
}
