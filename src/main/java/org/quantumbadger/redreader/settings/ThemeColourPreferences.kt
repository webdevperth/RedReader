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
package org.quantumbadger.redreader.settings

import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.widget.TextView
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceViewHolder
import org.quantumbadger.redreader.activities.BaseActivity
import org.quantumbadger.redreader.common.ThemeColour
import org.quantumbadger.redreader.fragments.ThemeColourDialog
import org.quantumbadger.redreader.fragments.UserThemeColours

private val PreferenceViewHolder.titleView
	get() = findViewById(android.R.id.title) as TextView

/** A setting for one of the theme's colours, whose title is shown in that colour. */
class ThemeColourPreference(
	activity: BaseActivity,
	private val colour: ThemeColour,
	private val themeColours: UserThemeColours
) : Preference(activity) {

	init {
		key = colour.key
		setTitle(colour.title)
		onPreferenceClickListener = OnPreferenceClickListener {
			ThemeColourDialog.show(activity, colour)
			true
		}
	}

	override fun onBindViewHolder(holder: PreferenceViewHolder) {
		super.onBindViewHolder(holder)

		holder.titleView.run {
			setTextColor(themeColours.getCurrent(colour))

			// Some text could be unreadable without its own background, such as
			// the white text of a label in a light theme
			themeColours.getOwnBackground(colour)?.let { background ->
				text = SpannableString("\u00A0$title\u00A0").apply {
					setSpan(
						BackgroundColorSpan(background),
						0,
						length,
						Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
					)
				}
			}
		}
	}

	/** Shows the current colour, after it has been changed. */
	fun refresh() = notifyChanged()
}

/** A heading which is readable on the background of the user's theme. */
class ThemeColourCategory(
	activity: BaseActivity,
	group: ThemeColour.Group,
	private val themeColours: UserThemeColours
) : PreferenceCategory(activity) {

	init {
		setTitle(group.title)
	}

	override fun onBindViewHolder(holder: PreferenceViewHolder) {
		super.onBindViewHolder(holder)

		// Not the user's own choice for headings, so that these stay readable
		holder.titleView.setTextColor(themeColours.getDefault(ThemeColour.SECTION_HEADING))
	}
}
