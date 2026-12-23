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

package org.quantumbadger.redreader.adapters;

import android.content.Context;
import org.quantumbadger.redreader.reddit.RedditPostListItem;

import java.util.Collection;
import java.util.Collections;

public class PostListingManager extends RedditListingManager {

	private int mPostCount;

	public PostListingManager(final Context context) {
		super(context);
	}

	/** Adds posts, leaving out of sight those already hidden, such as by the title filter. */
	public void addPosts(final Collection<RedditPostListItem> posts) {

		addItems(Collections.unmodifiableCollection(posts));
		mPostCount += posts.size();

		for(final RedditPostListItem post : posts) {
			if(post.isHidden()) {
				updateHiddenStatus();
				break;
			}
		}
	}

	public int getPostCount() {
		return mPostCount;
	}
}
