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

package org.quantumbadger.redreader.common;

import android.content.Context;
import android.content.res.TypedArray;

import org.quantumbadger.redreader.R;

import java.util.EnumSet;

public class RRThemeAttributes {

	public final int rrCommentHeaderBoldCol;
	public final int rrCommentHeaderAuthorCol;
	public final int rrPostSubtitleUpvoteCol;
	public final int rrPostSubtitleDownvoteCol;
	public final int rrFlairBackCol;
	public final int rrFlairTextCol;
	public final int rrGoldBackCol;
	public final int rrGoldTextCol;
	public final int rrCommentHeaderCol;
	public final int rrCommentBodyCol;
	public final int rrMainTextCol;
	public final int colorAccent;
	public final int rrCrosspostBackCol;
	public final int rrCrosspostTextCol;

	private final EnumSet<PrefsUtility.AppearanceCommentHeaderItem> mCommentHeaderItems;

	public final float rrCommentFontScale;
	public final float rrCommentHeaderFontScale;

	public RRThemeAttributes(final Context context) {

		final TypedArray appearance = context.obtainStyledAttributes(new int[] {
				R.attr.rrFlairBackCol,
				R.attr.rrGoldBackCol,
				androidx.appcompat.R.attr.colorAccent,
				R.attr.rrCrosspostBackCol
		});

		rrFlairBackCol = appearance.getColor(0, 0);
		rrGoldBackCol = appearance.getColor(1, 0);
		colorAccent = appearance.getColor(2, 255);
		rrCrosspostBackCol = appearance.getColor(3, 255);

		appearance.recycle();

		rrCommentHeaderBoldCol = ThemeColour.COMMENT_HEADER_BOLD.get(context);
		rrCommentHeaderAuthorCol = ThemeColour.COMMENT_USERNAME.get(context);
		rrPostSubtitleUpvoteCol = ThemeColour.SCORE_UPVOTED.get(context);
		rrPostSubtitleDownvoteCol = ThemeColour.SCORE_DOWNVOTED.get(context);
		rrFlairTextCol = ThemeColour.LABEL_FLAIR.get(context);
		rrGoldTextCol = ThemeColour.LABEL_GOLD.get(context);
		rrCommentHeaderCol = ThemeColour.COMMENT_HEADER.get(context);
		rrCommentBodyCol = ThemeColour.COMMENT_BODY.get(context);
		rrMainTextCol = ThemeColour.MAIN_TEXT.get(context);
		rrCrosspostTextCol = ThemeColour.LABEL_CROSSPOST.get(context);

		mCommentHeaderItems = PrefsUtility.appearance_comment_header_items();

		rrCommentFontScale = PrefsUtility.appearance_fontscale_bodytext();
		rrCommentHeaderFontScale = PrefsUtility.appearance_fontscale_comment_headers();
	}

	public boolean shouldShow(final PrefsUtility.AppearanceCommentHeaderItem type) {
		return mCommentHeaderItems.contains(type);
	}
}
