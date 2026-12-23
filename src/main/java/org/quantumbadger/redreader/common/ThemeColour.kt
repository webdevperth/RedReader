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

import android.content.Context
import android.util.TypedValue
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import org.quantumbadger.redreader.R

/**
 * The text colours which the user can change on the Colours page, in the order
 * they're listed there. Each theme has its own value for each of them.
 *
 * @param key The preference key, without a theme (see [PrefsUtility.getThemeColourKey])
 * @param attr The theme's own colour
 * @param backgroundAttr The background, if the text has one of its own
 */
enum class ThemeColour(
	val group: Group,
	val key: String,
	@param:StringRes val title: Int,
	@param:AttrRes val attr: Int,
	@param:AttrRes val backgroundAttr: Int? = null
) {
	POST_TITLE(
		Group.POST_LISTS,
		"pref_appearance_post_title_colour",
		R.string.theme_colour_post_title,
		R.attr.rrPostTitleCol
	),
	POST_TITLE_READ(
		Group.POST_LISTS,
		"pref_appearance_post_title_read_colour",
		R.string.theme_colour_post_title_read,
		R.attr.rrPostTitleReadCol
	),
	POST_SUBTITLE_BOLD(
		Group.POST_LISTS,
		"pref_appearance_post_subtitle_bold_colour",
		R.string.theme_colour_post_subtitle_bold,
		R.attr.rrPostSubtitleBoldCol
	),
	SCORE_UPVOTED(
		Group.POST_LISTS,
		"pref_appearance_score_upvoted_colour",
		R.string.theme_colour_score_upvoted,
		R.attr.rrPostSubtitleUpvoteCol
	),
	SCORE_DOWNVOTED(
		Group.POST_LISTS,
		"pref_appearance_score_downvoted_colour",
		R.string.theme_colour_score_downvoted,
		R.attr.rrPostSubtitleDownvoteCol
	),
	POST_COMMENTS_BUTTON(
		Group.POST_LISTS,
		"pref_appearance_post_comments_button_colour",
		R.string.theme_colour_comments_button,
		R.attr.rrPostCommentsButtonTextCol,
		R.attr.rrPostCommentsButtonBackCol
	),
	SWIPE_HINT(
		Group.POST_LISTS,
		"pref_appearance_swipe_hint_colour",
		R.string.theme_colour_swipe_hint,
		R.attr.rrPostFlingTextCol
	),

	LABEL_FLAIR(
		Group.LABELS,
		"pref_appearance_label_flair_colour",
		R.string.theme_colour_label_flair,
		R.attr.rrFlairTextCol,
		R.attr.rrFlairBackCol
	),
	LABEL_GOLD(
		Group.LABELS,
		"pref_appearance_label_gold_colour",
		R.string.theme_colour_label_gold,
		R.attr.rrGoldTextCol,
		R.attr.rrGoldBackCol
	),
	LABEL_CROSSPOST(
		Group.LABELS,
		"pref_appearance_label_crosspost_colour",
		R.string.theme_colour_label_crosspost,
		R.attr.rrCrosspostTextCol,
		R.attr.rrCrosspostBackCol
	),
	LABEL_LOCKED(
		Group.LABELS,
		"pref_appearance_label_locked_colour",
		R.string.theme_colour_label_locked,
		R.attr.rrLockedpostTextCol,
		R.attr.rrLockedpostBackCol
	),

	COMMENT_BODY(
		Group.COMMENTS,
		"pref_appearance_comment_text_colour",
		R.string.theme_colour_comment_body,
		R.attr.rrCommentBodyCol
	),
	COMMENT_HEADER(
		Group.COMMENTS,
		"pref_appearance_comment_header_colour",
		R.string.theme_colour_comment_header,
		R.attr.rrCommentHeaderCol
	),
	COMMENT_HEADER_BOLD(
		Group.COMMENTS,
		"pref_appearance_comment_header_bold_colour",
		R.string.theme_colour_comment_header_bold,
		R.attr.rrCommentHeaderBoldCol
	),
	COMMENT_USERNAME(
		Group.COMMENTS,
		"pref_appearance_comment_username_colour",
		R.string.theme_colour_comment_username,
		R.attr.rrCommentHeaderAuthorCol
	),
	SPECIFIC_THREAD_NOTICE(
		Group.COMMENTS,
		"pref_appearance_specific_thread_colour",
		R.string.theme_colour_specific_thread,
		R.attr.rrCommentSpecificThreadHeaderTextCol,
		R.attr.rrCommentSpecificThreadHeaderBackCol
	),

	MAIN_TEXT(
		Group.ELSEWHERE,
		"pref_appearance_main_text_colour",
		R.string.theme_colour_main_text,
		R.attr.rrMainTextCol
	),
	SECONDARY_TEXT(
		Group.ELSEWHERE,
		"pref_appearance_secondary_text_colour",
		R.string.theme_colour_secondary_text,
		R.attr.rrSubTextCol
	),
	SECTION_HEADING(
		Group.ELSEWHERE,
		"pref_appearance_section_heading_colour",
		R.string.theme_colour_section_heading,
		R.attr.rrListHeaderTextCol
	),
	LIST_DETAILS(
		Group.ELSEWHERE,
		"pref_appearance_list_details_colour",
		R.string.theme_colour_list_details,
		R.attr.rrListSubtitleCol
	),
	QUICK_LINK_BUTTON(
		Group.ELSEWHERE,
		"pref_appearance_quick_link_button_colour",
		R.string.theme_colour_quick_link_button,
		R.attr.rrQuickLinkButtonColForeground,
		R.attr.rrQuickLinkButtonCol
	);

	enum class Group(@param:StringRes val title: Int) {
		POST_LISTS(R.string.theme_colour_group_post_lists),
		LABELS(R.string.theme_colour_group_labels),
		COMMENTS(R.string.theme_colour_group_comments),
		ELSEWHERE(R.string.theme_colour_group_elsewhere)
	}

	/** The user's choice for the current theme, or null for the theme's own colour. */
	@get:ColorInt
	val custom: Int?
		get() = PrefsUtility.appearance_theme_colour(this)

	/** The colour to use: the user's choice, or otherwise the theme's own colour. */
	@ColorInt
	fun get(context: Context) = custom ?: resolve(context, attr)

	companion object {
		/** Looks up a colour in the context's theme. */
		@JvmStatic
		@ColorInt
		fun resolve(context: Context, @AttrRes attr: Int) = TypedValue().run {
			context.theme.resolveAttribute(attr, this, true)
			data
		}
	}
}
