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

package org.quantumbadger.redreader.titlefilter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import org.quantumbadger.redreader.R;
import org.quantumbadger.redreader.reddit.url.PostListingURL;
import org.quantumbadger.redreader.reddit.url.RedditURLParser;

/**
 * A list that the title filters can be applied to, each with a switch on the Title Filter page.
 * To filter another kind of list, add a value here and recognise it in
 * {@link #forListing(PostListingURL)}. Values are stored by name, so don't rename them.
 */
public enum TitleFilterScope {

	FRONT_PAGE(R.string.title_filter_scope_front_page),
	POPULAR(R.string.title_filter_scope_popular),
	ALL(R.string.title_filter_scope_all);

	@StringRes public final int label;

	TitleFilterScope(@StringRes final int label) {
		this.label = label;
	}

	/** The scope a post list belongs to, or null if no switch covers it. */
	@Nullable
	public static TitleFilterScope forListing(@NonNull final PostListingURL url) {

		if(url.pathType() != RedditURLParser.SUBREDDIT_POST_LISTING_URL) {
			return null;
		}

		switch(url.asSubredditPostListURL().type) {
			case FRONTPAGE:
				return FRONT_PAGE;
			case POPULAR:
				return POPULAR;
			case ALL:
			case ALL_SUBTRACTION:
				return ALL;
			default:
				return null;
		}
	}
}
