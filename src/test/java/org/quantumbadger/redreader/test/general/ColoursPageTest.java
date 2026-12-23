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

package org.quantumbadger.redreader.test.general;

import android.content.ComponentName;
import android.content.Intent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.quantumbadger.redreader.R;
import org.quantumbadger.redreader.activities.OptionsMenuUtility;
import org.quantumbadger.redreader.activities.ViewsBaseActivity;
import org.quantumbadger.redreader.common.General;
import org.quantumbadger.redreader.common.PrefsUtility;
import org.quantumbadger.redreader.settings.SettingsActivity;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class ColoursPageTest {

	public static class MenuActivity extends ViewsBaseActivity
			implements OptionsMenuUtility.OptionsMenuSubredditsListener {

		@Override
		public void onRefreshSubreddits() {
			// Nothing to do
		}
	}

	private static void setPref(final String name, final Object value) throws Exception {
		final Field field = PrefsUtility.class.getDeclaredField(name);
		field.setAccessible(true);
		field.set(null, value);
	}

	private static void putString(final String key, final String value) {
		General.getSharedPrefs(RuntimeEnvironment.getApplication())
				.edit()
				.putString(key, value)
				.apply();
	}

	@Before
	public void setUp() throws Exception {

		// PrefsUtility.init() would also load the app config, which isn't needed here
		setPref("mRes", RuntimeEnvironment.getApplication().getResources());
		setPref("sharedPrefs", General.getSharedPrefs(RuntimeEnvironment.getApplication()));
		setPref("appContext", RuntimeEnvironment.getApplication());

		// The preferences are shared between tests
		putString("pref_appearance_theme", null);
		putString("pref_menus_appbar_colours", null);
	}

	private static Menu createMenu(final MenuActivity activity) {

		final Menu menu = new PopupMenu(activity, new View(activity)).getMenu();

		OptionsMenuUtility.prepare(
				activity, menu, true, false, false, false, false, false, false, false, false,
				null, false, false, null, null);

		return menu;
	}

	private static List<String> getTitles(final Menu menu) {
		final ArrayList<String> result = new ArrayList<>();
		for(int i = 0; i < menu.size(); i++) {
			result.add(String.valueOf(menu.getItem(i).getTitle()));
		}
		return result;
	}

	private static MenuActivity createMenuActivity() {
		Shadows.shadowOf(RuntimeEnvironment.getApplication().getPackageManager())
				.addActivityIfNotPresent(new ComponentName(
						RuntimeEnvironment.getApplication(),
						MenuActivity.class));

		final MenuActivity activity = Robolectric.buildActivity(MenuActivity.class).get();
		PrefsUtility.applyTheme(activity);
		return activity;
	}

	@Test
	public void menuItemIsUnderThemesAndOpensPage() {

		final MenuActivity activity = createMenuActivity();
		final Menu menu = createMenu(activity);
		final List<String> titles = getTitles(menu);

		assertTrue(titles.toString(), titles.contains("Themes"));
		assertEquals(titles.indexOf("Themes") + 1, titles.indexOf("Colours"));

		final MenuItem item = menu.getItem(titles.indexOf("Colours"));
		menu.performIdentifierAction(item.getItemId(), 0);

		final Intent intent = Shadows.shadowOf(activity).getNextStartedActivity();

		assertEquals(
				SettingsActivity.class.getName(),
				intent.getComponent().getClassName());
		assertEquals("colours", intent.getStringExtra("panel"));
	}

	@Test
	public void menuItemCanBeHidden() {
		putString("pref_menus_appbar_colours", "-1");
		assertFalse(getTitles(createMenu(createMenuActivity())).contains("Colours"));
	}

	/** Lists the settings on a page, each as "Heading/Setting". */
	private static List<String> getSettings(final SettingsActivity activity) {

		final Fragment fragment = activity.getSupportFragmentManager()
				.findFragmentById(R.id.single_fragment_container);

		return getSettings(
				((PreferenceFragmentCompat)fragment).getPreferenceScreen(),
				"");
	}

	private static List<String> getSettings(
			@NonNull final PreferenceGroup group,
			final String prefix) {

		final ArrayList<String> result = new ArrayList<>();

		for(int i = 0; i < group.getPreferenceCount(); i++) {
			final Preference pref = group.getPreference(i);

			if(pref instanceof PreferenceCategory) {
				result.addAll(getSettings((PreferenceCategory)pref, pref.getTitle() + "/"));
			} else {
				result.add(prefix + pref.getTitle());
			}
		}

		return result;
	}

	private static SettingsActivity openSettings(final String panel) {
		final Intent intent = new Intent();
		intent.putExtra(SettingsActivity.EXTRA_PANEL, panel);
		return Robolectric.buildActivity(SettingsActivity.class, intent).setup().get();
	}

	@Test
	public void pageListsColoursOfCurrentTheme() {

		putString("pref_appearance_theme", "night");

		final SettingsActivity activity = openSettings(SettingsActivity.PANEL_COLOURS);

		assertEquals(
				Arrays.asList(
						"Post lists/Title, unread",
						"Post lists/Title, read",
						"Post lists/Subtitle, bold parts",
						"Post lists/Score, upvoted",
						"Post lists/Score, downvoted",
						"Post lists/Comments button",
						"Post lists/Swipe action hint",
						"Labels/Flair",
						"Labels/Gold",
						"Labels/Crosspost",
						"Labels/Locked",
						"Comments and inbox/Body text",
						"Comments and inbox/Header",
						"Comments and inbox/Header, bold parts",
						"Comments and inbox/Username",
						"Comments and inbox/\"Specific thread\" notice",
						"Elsewhere/Main text",
						"Elsewhere/Secondary text",
						"Elsewhere/Section headings",
						"Elsewhere/Account and session list details",
						"Elsewhere/Quick link buttons"),
				getSettings(activity));

		assertEquals("Colours: Night", String.valueOf(activity.getTitle()));
	}

	@Test
	public void settingsStillOpenAtListOfPages() {
		assertTrue(getSettings(openSettings(null)).contains("Appearance"));
	}
}
