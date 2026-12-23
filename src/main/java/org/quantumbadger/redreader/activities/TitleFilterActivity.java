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

package org.quantumbadger.redreader.activities;

import android.content.res.TypedArray;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.ViewCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.quantumbadger.redreader.R;
import org.quantumbadger.redreader.common.PrefsUtility;
import org.quantumbadger.redreader.titlefilter.TitleFilterScope;
import org.quantumbadger.redreader.titlefilter.TitlePattern;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Objects;

/**
 * The title filters: words, or a regex after =. Posts whose titles match any of them are hidden
 * from the lists chosen by the switches at the top. Changes are saved straight away, and the
 * post lists apply them in place, keeping their scroll position.
 */
public class TitleFilterActivity extends ViewsBaseActivity {

	private static final int MENU_ADD = 1;

	private final ArrayList<String> mFilters = new ArrayList<>();

	private LinearLayout mRows;
	private View mEmpty;

	/** Receives a filter that can be used. */
	private interface OnPatternAccepted {
		void onPatternAccepted(@NonNull String pattern);
	}

	@Override
	protected void onCreate(final Bundle savedInstanceState) {

		PrefsUtility.applyTheme(this);

		super.onCreate(savedInstanceState);

		final TypedArray typedArray
				= obtainStyledAttributes(new int[] {R.attr.rrListBackgroundCol});

		try {
			getWindow().setBackgroundDrawable(new ColorDrawable(typedArray.getColor(0, 0)));
		} finally {
			typedArray.recycle();
		}

		setTitle(R.string.options_title_filter);

		final View content = LayoutInflater.from(this).inflate(
				R.layout.title_filter_activity,
				null,
				false);

		ViewCompat.setAccessibilityHeading(
				content.findViewById(R.id.title_filter_scopes_heading),
				true);
		ViewCompat.setAccessibilityHeading(
				content.findViewById(R.id.title_filter_list_heading),
				true);

		mRows = content.findViewById(R.id.title_filter_rows);
		mEmpty = content.findViewById(R.id.title_filter_empty);

		addScopeSwitches(content.findViewById(R.id.title_filter_scopes));

		setBaseActivityListing(content);

		mFilters.addAll(PrefsUtility.pref_title_filters());
		showFilters();
	}

	@Override
	public boolean onCreateOptionsMenu(final Menu menu) {

		menu.add(Menu.NONE, MENU_ADD, Menu.NONE, R.string.title_filter_add)
				.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS
						| MenuItem.SHOW_AS_ACTION_WITH_TEXT);

		return true;
	}

	@Override
	public boolean onOptionsItemSelected(@NonNull final MenuItem item) {

		switch(item.getItemId()) {
			case android.R.id.home:
				finish();
				return true;

			case MENU_ADD:
				onAdd();
				return true;

			default:
				return super.onOptionsItemSelected(item);
		}
	}

	private void addScopeSwitches(@NonNull final LinearLayout container) {

		final EnumSet<TitleFilterScope> scopes = PrefsUtility.pref_title_filter_scopes();

		for(final TitleFilterScope scope : TitleFilterScope.values()) {

			final MaterialSwitch scopeSwitch = (MaterialSwitch)LayoutInflater.from(this).inflate(
					R.layout.title_filter_scope_row,
					container,
					false);

			scopeSwitch.setText(scope.label);
			scopeSwitch.setChecked(scopes.contains(scope));

			scopeSwitch.setOnCheckedChangeListener((button, isChecked) -> {

				final EnumSet<TitleFilterScope> newScopes
						= PrefsUtility.pref_title_filter_scopes();

				if(isChecked) {
					newScopes.add(scope);
				} else {
					newScopes.remove(scope);
				}

				PrefsUtility.pref_title_filter_scopes_set(newScopes);
			});

			container.addView(scopeSwitch);
		}
	}

	private void showFilters() {

		mRows.removeAllViews();

		final LayoutInflater inflater = LayoutInflater.from(this);

		for(int i = 0; i < mFilters.size(); i++) {

			final int index = i;
			final String pattern = mFilters.get(i);

			final View row = inflater.inflate(R.layout.title_filter_row, mRows, false);

			final TextView patternView = row.findViewById(R.id.title_filter_row_pattern);
			patternView.setText(pattern);

			row.findViewById(R.id.title_filter_row_too_slow).setVisibility(
					TitlePattern.isTooSlow(pattern) ? View.VISIBLE : View.GONE);

			row.findViewById(R.id.title_filter_row_edit).setOnClickListener(v -> onEdit(index));
			row.findViewById(R.id.title_filter_row_delete).setOnClickListener(
					v -> onDelete(index));

			mRows.addView(row);
		}

		mEmpty.setVisibility(mFilters.isEmpty() ? View.VISIBLE : View.GONE);
	}

	private void save() {
		PrefsUtility.pref_title_filters_set(mFilters);
		showFilters();
	}

	private void onAdd() {
		askPattern(
				R.string.title_filter_add_title,
				R.string.title_filter_add,
				"",
				-1,
				pattern -> {
					mFilters.add(pattern);
					save();
				});
	}

	private void onEdit(final int index) {

		final String current = mFilters.get(index);

		askPattern(
				R.string.title_filter_edit_title,
				R.string.title_filter_save,
				current,
				index,
				pattern -> {
					if(pattern.equals(current)) {
						return;
					}
					mFilters.set(index, pattern);
					save();
				});
	}

	private void onDelete(final int index) {

		final String pattern = mFilters.get(index);

		new MaterialAlertDialogBuilder(this)
				.setTitle(R.string.title_filter_delete_title)
				.setMessage(getString(R.string.title_filter_delete_message, pattern))
				.setPositiveButton(R.string.action_delete, (dialog, which) -> {
					// The list may have changed meanwhile, such as by a restore
					final int current = mFilters.indexOf(pattern);
					if(current >= 0) {
						mFilters.remove(current);
						save();
					}
				})
				.setNegativeButton(R.string.dialog_cancel, null)
				.show();
	}

	/**
	 * Asks for a filter until it is one that can be used, or the user cancels. A problem is
	 * shown in place of the explanation, with the text kept so that it can be corrected.
	 *
	 * @param editing The index of the filter being edited, which may keep its own pattern, or
	 *                -1 when adding one.
	 */
	private void askPattern(
			@StringRes final int title,
			@StringRes final int accept,
			@NonNull final String text,
			final int editing,
			@NonNull final OnPatternAccepted onAccepted) {

		final AlertDialog dialog = new MaterialAlertDialogBuilder(this)
				.setTitle(title)
				.setMessage(R.string.title_filter_explanation)
				.setView(R.layout.dialog_editbox)
				.setPositiveButton(accept, null)
				.setNegativeButton(R.string.dialog_cancel, null)
				.create();

		Objects.requireNonNull(dialog.getWindow()).setSoftInputMode(
				WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
						| WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);

		dialog.show();

		final TextInputEditText editText
				= Objects.requireNonNull(dialog.findViewById(R.id.editbox));

		final TextInputLayout editTextLayout
				= Objects.requireNonNull(dialog.findViewById(R.id.editbox_layout));

		editTextLayout.setHint(R.string.title_filter_hint);

		// Filters are often regexes, which suggestions and capitals would get in the way of
		editText.setInputType(InputType.TYPE_CLASS_TEXT
				| InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
		editText.setText(text);
		editText.setSelection(text.length());
		editText.requestFocus();

		final Runnable tryAccept = () -> {

			final String answer = Objects.requireNonNull(editText.getText()).toString();
			final TitlePattern.Problem problem = findProblem(answer, editing);

			if(problem == null) {
				dialog.dismiss();
				onAccepted.onPatternAccepted(answer);
			} else {
				dialog.setMessage(describe(problem));
			}
		};

		editText.setImeOptions(EditorInfo.IME_ACTION_DONE);
		editText.setOnEditorActionListener((v, actionId, event) -> {
			tryAccept.run();
			return true;
		});

		final Button acceptButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
		acceptButton.setOnClickListener(v -> tryAccept.run());
	}

	@Nullable
	private TitlePattern.Problem findProblem(@NonNull final String answer, final int editing) {

		final TitlePattern.Problem problem = TitlePattern.problem(answer);

		if(problem != null) {
			return problem;
		}

		for(int i = 0; i < mFilters.size(); i++) {
			if(i != editing && mFilters.get(i).equalsIgnoreCase(answer)) {
				return TitlePattern.Problem.duplicate();
			}
		}

		return null;
	}

	@NonNull
	private String describe(@NonNull final TitlePattern.Problem problem) {

		switch(problem.kind) {
			case BLANK:
				return getString(R.string.title_filter_problem_blank);

			case BLANK_REGEX:
				return getString(R.string.title_filter_problem_blank_regex);

			case INVALID_REGEX:
				if(problem.description == null) {
					return getString(R.string.title_filter_problem_invalid_regex);
				} else if(problem.position < 0) {
					return getString(
							R.string.title_filter_problem_invalid_regex_described,
							problem.description);
				} else {
					return getString(
							R.string.title_filter_problem_invalid_regex_at,
							problem.description,
							problem.position);
				}

			case MATCHES_EVERYTHING:
				return getString(R.string.title_filter_problem_matches_everything);

			case DUPLICATE:
				return getString(R.string.title_filter_problem_duplicate);

			default:
				throw new IllegalStateException("Unknown problem " + problem.kind);
		}
	}
}
