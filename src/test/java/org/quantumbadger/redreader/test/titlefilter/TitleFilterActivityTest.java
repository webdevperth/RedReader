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
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Dialog;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.materialswitch.MaterialSwitch;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.quantumbadger.redreader.R;
import org.quantumbadger.redreader.activities.TitleFilterActivity;
import org.quantumbadger.redreader.common.General;
import org.quantumbadger.redreader.common.PrefsUtility;
import org.quantumbadger.redreader.titlefilter.TitleFilterScope;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class TitleFilterActivityTest {

	private static Application app() {
		return RuntimeEnvironment.getApplication();
	}

	@Before
	public void initPrefs() throws ReflectiveOperationException {

		// As EdgeToEdgeInsetsTest: PrefsUtility.init() doesn't work under Robolectric, and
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

	private static void idle() {
		Shadows.shadowOf(Looper.getMainLooper()).idle();
	}

	private static TitleFilterActivity open() {
		final TitleFilterActivity activity
				= Robolectric.buildActivity(TitleFilterActivity.class).setup().get();
		idle();
		return activity;
	}

	private static void clickAdd(final TitleFilterActivity activity) {
		assertTrue(Shadows.shadowOf(activity).clickMenuItem(1));
		idle();
	}

	private static AlertDialog latestDialog() {
		final Dialog dialog = ShadowDialog.getLatestDialog();
		assertNotNull(dialog);
		return (AlertDialog)dialog;
	}

	private static String messageOf(final AlertDialog dialog) {
		final TextView message = dialog.findViewById(android.R.id.message);
		assertNotNull(message);
		return message.getText().toString();
	}

	/** Types into the open text box, then taps Add or Save. */
	private static void enter(final AlertDialog dialog, final String text) {
		final EditText editText = dialog.findViewById(R.id.editbox);
		assertNotNull(editText);
		editText.setText(text);
		dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
		idle();
	}

	private static List<View> rows(final TitleFilterActivity activity) {
		final LinearLayout container = activity.findViewById(R.id.title_filter_rows);
		final List<View> result = new ArrayList<>();
		for(int i = 0; i < container.getChildCount(); i++) {
			result.add(container.getChildAt(i));
		}
		return result;
	}

	private static String patternOf(final View row) {
		return ((TextView)row.findViewById(R.id.title_filter_row_pattern)).getText().toString();
	}

	@Test
	public void startsEmptyWithEverySwitchOn() {

		final TitleFilterActivity activity = open();

		assertEquals(View.VISIBLE, activity.findViewById(R.id.title_filter_empty).getVisibility());
		assertTrue(rows(activity).isEmpty());

		final LinearLayout scopes = activity.findViewById(R.id.title_filter_scopes);
		assertEquals(TitleFilterScope.values().length, scopes.getChildCount());

		for(int i = 0; i < scopes.getChildCount(); i++) {
			final MaterialSwitch scopeSwitch = (MaterialSwitch)scopes.getChildAt(i);
			assertTrue(scopeSwitch.isChecked());
			assertEquals(
					app().getString(TitleFilterScope.values()[i].label),
					scopeSwitch.getText().toString());
		}

		assertEquals(EnumSet.allOf(TitleFilterScope.class), PrefsUtility.pref_title_filter_scopes());
	}

	@Test
	public void switchesAreSaved() {

		final TitleFilterActivity activity = open();
		final LinearLayout scopes = activity.findViewById(R.id.title_filter_scopes);

		((MaterialSwitch)scopes.getChildAt(TitleFilterScope.POPULAR.ordinal())).setChecked(false);

		assertEquals(
				EnumSet.of(TitleFilterScope.FRONT_PAGE, TitleFilterScope.ALL),
				PrefsUtility.pref_title_filter_scopes());

		// Shown as saved when the page is opened again
		final TitleFilterActivity reopened = open();
		final LinearLayout reopenedScopes = reopened.findViewById(R.id.title_filter_scopes);
		assertFalse(((MaterialSwitch)reopenedScopes.getChildAt(
				TitleFilterScope.POPULAR.ordinal())).isChecked());
	}

	@Test
	public void addRefusesUnusableFiltersUntilCorrected() {

		final TitleFilterActivity activity = open();
		clickAdd(activity);

		final AlertDialog dialog = latestDialog();
		assertEquals(
				app().getString(R.string.title_filter_explanation),
				messageOf(dialog));

		enter(dialog, "   ");
		assertTrue(dialog.isShowing());
		assertEquals("Enter a filter.", messageOf(dialog));

		enter(dialog, "*");
		assertTrue(dialog.isShowing());
		assertEquals("This would hide almost everything.", messageOf(dialog));

		enter(dialog, "=ab(");
		assertTrue(dialog.isShowing());
		assertTrue(messageOf(dialog), messageOf(dialog).startsWith("This isn't a valid regex: "));
		assertTrue(messageOf(dialog), messageOf(dialog).endsWith(", at character 4."));

		// The text is kept, so that it can be corrected
		assertEquals("=ab(", ((EditText)dialog.findViewById(R.id.editbox)).getText().toString());

		enter(dialog, "bird*");
		assertFalse(dialog.isShowing());

		assertEquals(Collections.singletonList("bird*"), PrefsUtility.pref_title_filters());
		assertEquals(1, rows(activity).size());
		assertEquals("bird*", patternOf(rows(activity).get(0)));
		assertEquals(View.GONE, activity.findViewById(R.id.title_filter_empty).getVisibility());
	}

	@Test
	public void addRefusesAFilterAlreadyInTheListIgnoringCase() {

		PrefsUtility.pref_title_filters_set(Collections.singletonList("bird*"));

		final TitleFilterActivity activity = open();
		clickAdd(activity);

		final AlertDialog dialog = latestDialog();
		enter(dialog, "BIRD*");

		assertTrue(dialog.isShowing());
		assertEquals("This filter is already in the list.", messageOf(dialog));
		assertEquals(Collections.singletonList("bird*"), PrefsUtility.pref_title_filters());
	}

	@Test
	public void filtersAreListedInTheOrderAdded() {

		final TitleFilterActivity activity = open();

		for(final String pattern : new String[] {"zebra", "=^\\[ad\\]", "apple"}) {
			clickAdd(activity);
			enter(latestDialog(), pattern);
		}

		assertEquals(
				Arrays.asList("zebra", "=^\\[ad\\]", "apple"),
				PrefsUtility.pref_title_filters());

		final List<View> rows = rows(activity);
		assertEquals("zebra", patternOf(rows.get(0)));
		assertEquals("=^\\[ad\\]", patternOf(rows.get(1)));
		assertEquals("apple", patternOf(rows.get(2)));
	}

	@Test
	public void tappingAFilterEditsIt() {

		PrefsUtility.pref_title_filters_set(Arrays.asList("bird", "cat"));

		final TitleFilterActivity activity = open();
		rows(activity).get(0).findViewById(R.id.title_filter_row_edit).performClick();
		idle();

		final AlertDialog dialog = latestDialog();
		assertEquals("bird", ((EditText)dialog.findViewById(R.id.editbox)).getText().toString());

		// A filter may keep its own pattern, in another case
		enter(dialog, "Bird*");
		assertFalse(dialog.isShowing());

		assertEquals(Arrays.asList("Bird*", "cat"), PrefsUtility.pref_title_filters());
		assertEquals("Bird*", patternOf(rows(activity).get(0)));
	}

	@Test
	public void editRefusesAnotherFiltersPattern() {

		PrefsUtility.pref_title_filters_set(Arrays.asList("bird", "cat"));

		final TitleFilterActivity activity = open();
		rows(activity).get(0).findViewById(R.id.title_filter_row_edit).performClick();
		idle();

		final AlertDialog dialog = latestDialog();
		enter(dialog, "CAT");

		assertTrue(dialog.isShowing());
		assertEquals("This filter is already in the list.", messageOf(dialog));
	}

	@Test
	public void binDeletesAfterAsking() {

		PrefsUtility.pref_title_filters_set(Arrays.asList("bird", "cat"));

		final TitleFilterActivity activity = open();
		rows(activity).get(1).findViewById(R.id.title_filter_row_delete).performClick();
		idle();

		final AlertDialog confirm = latestDialog();
		assertEquals("Posts hidden by \"cat\" will be shown again.", messageOf(confirm));

		// Cancelling keeps it
		confirm.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
		idle();
		assertEquals(Arrays.asList("bird", "cat"), PrefsUtility.pref_title_filters());

		rows(activity).get(1).findViewById(R.id.title_filter_row_delete).performClick();
		idle();
		final AlertDialog confirmAgain = latestDialog();
		confirmAgain.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
		idle();

		assertEquals(Collections.singletonList("bird"), PrefsUtility.pref_title_filters());
		assertEquals(1, rows(activity).size());
	}

	@Test
	public void filtersWithSeparatorsAndBackslashesAreStoredExactly() {

		final List<String> filters = Arrays.asList(
				"=a;b",
				"=\\[ad\\];",
				"back\\slash\\",
				"\\;",
				";;",
				"  spaced  ");

		PrefsUtility.pref_title_filters_set(filters);
		assertEquals(filters, PrefsUtility.pref_title_filters());
	}

	@Test
	public void filterKeysAreRecognised() {
		assertTrue(PrefsUtility.isTitleFilterKey(
				app(),
				app().getString(R.string.pref_title_filters_key)));
		assertTrue(PrefsUtility.isTitleFilterKey(
				app(),
				app().getString(R.string.pref_title_filter_scopes_key)));
		assertFalse(PrefsUtility.isTitleFilterKey(app(), "pref_blocked_subreddits"));
		assertFalse(PrefsUtility.isTitleFilterKey(app(), null));
	}
}
