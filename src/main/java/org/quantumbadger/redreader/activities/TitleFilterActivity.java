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

import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.quantumbadger.redreader.R;
import org.quantumbadger.redreader.common.General;
import org.quantumbadger.redreader.common.PrefsUtility;
import org.quantumbadger.redreader.common.TitleFilter;
import org.quantumbadger.redreader.common.TitleFilterList;

import java.util.List;
import java.util.Objects;

/**
 * Lists the filters which hide posts based on their title. Changes are saved straight away, and
 * are applied to any open lists of posts when the user returns to them.
 */
public class TitleFilterActivity extends ViewsBaseActivity {

	/** Stands for the position of a filter which isn't in the list yet. */
	private static final int NEW_FILTER = -1;

	private LinearLayout mItems;
	private View mEmptyView;

	@Override
	protected int baseActivityNavigationBarColour() {
		return Color.rgb(0x55, 0x55, 0x55);
	}

	@Override
	protected boolean baseActivityContentExtendsBehindNavigationBar() {
		return true;
	}

	@Override
	protected void onCreate(final Bundle savedInstanceState) {

		PrefsUtility.applySettingsTheme(this);

		super.onCreate(savedInstanceState);

		setTitle(R.string.title_filters_title);
		setBaseActivityListing(R.layout.title_filter_activity);

		General.applySystemBarPadding(findViewById(R.id.title_filter_scrollview));

		mItems = findViewById(R.id.title_filter_items);
		mEmptyView = findViewById(R.id.title_filter_empty);

		createSwitches(findViewById(R.id.title_filter_switches));
		showFilters();
	}

	@Override
	public boolean onCreateOptionsMenu(final Menu menu) {

		final MenuItem add = menu.add(R.string.title_filters_add);
		add.setIcon(R.drawable.ic_action_add_dark);
		add.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
		add.setOnMenuItemClickListener(item -> {
			showEditDialog(NEW_FILTER);
			return true;
		});

		return true;
	}

	private void createSwitches(@NonNull final ViewGroup parent) {

		final int paddingPx = General.dpToPixels(this, 16);

		for(final TitleFilterList list : TitleFilterList.values()) {

			final MaterialSwitch view = new MaterialSwitch(this);
			view.setText(list.getLabel());
			view.setTextSize(16);
			view.setPadding(paddingPx, 0, paddingPx, 0);
			view.setChecked(PrefsUtility.pref_title_filters_apply_to(list));
			view.setOnCheckedChangeListener((button, isChecked) ->
					PrefsUtility.pref_title_filters_set_apply_to(list, isChecked));

			parent.addView(view, new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT,
					ViewGroup.LayoutParams.WRAP_CONTENT));
		}
	}

	private void showFilters() {

		final List<String> filters = PrefsUtility.pref_title_filters();

		mEmptyView.setVisibility(filters.isEmpty() ? View.VISIBLE : View.GONE);
		mItems.removeAllViews();

		for(int i = 0; i < filters.size(); i++) {

			final int position = i;

			final View row = getLayoutInflater().inflate(
					R.layout.title_filter_item,
					mItems,
					false);

			final TextView text = row.findViewById(R.id.title_filter_item_text);
			text.setText(filters.get(position));
			text.setOnClickListener(view -> showEditDialog(position));

			row.findViewById(R.id.title_filter_item_delete)
					.setOnClickListener(view -> showDeleteDialog(position));

			mItems.addView(row);
		}
	}

	private void showDeleteDialog(final int position) {

		new MaterialAlertDialogBuilder(this)
				.setTitle(R.string.title_filters_delete_title)
				.setMessage(getString(
						R.string.title_filters_delete_message,
						PrefsUtility.pref_title_filters().get(position)))
				.setPositiveButton(R.string.action_delete, (dialog, which) -> {
					final List<String> filters = PrefsUtility.pref_title_filters();
					filters.remove(position);
					PrefsUtility.pref_title_filters_set(filters);
					showFilters();
				})
				.setNegativeButton(R.string.dialog_cancel, null)
				.show();
	}

	private void showEditDialog(final int position) {

		final boolean isNew = position == NEW_FILTER;

		final AlertDialog dialog = new MaterialAlertDialogBuilder(this)
				.setTitle(isNew
						? R.string.title_filters_add_title
						: R.string.title_filters_edit_title)
				.setMessage(R.string.title_filters_explanation)
				.setView(R.layout.dialog_editbox)
				// The listener is set below, as one set here would always close the dialog
				.setPositiveButton(isNew ? R.string.title_filters_add : R.string.action_save, null)
				.setNegativeButton(R.string.dialog_cancel, null)
				.create();

		Objects.requireNonNull(dialog.getWindow()).setSoftInputMode(
				WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
						| WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);

		dialog.show();

		final TextInputLayout layout
				= Objects.requireNonNull(dialog.findViewById(R.id.editbox_layout));
		final TextInputEditText editText
				= Objects.requireNonNull(dialog.findViewById(R.id.editbox));

		layout.setHint(R.string.title_filters_hint);

		editText.setInputType(
				InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
		editText.setImeOptions(EditorInfo.IME_ACTION_DONE);

		if(!isNew) {
			editText.setText(PrefsUtility.pref_title_filters().get(position));
			editText.setSelection(editText.length());
		}

		editText.requestFocus();

		final Runnable save = () -> {

			final String filter = String.valueOf(editText.getText());
			final String error = saveFilter(position, filter);

			if(error == null) {
				dialog.dismiss();
			} else {
				layout.setError(error);
			}
		};

		dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> save.run());

		editText.setOnEditorActionListener((view, actionId, event) -> {
			save.run();
			return true;
		});
	}

	/** Returns the reason if the filter can't be saved, or null if it was. */
	@Nullable
	private String saveFilter(final int position, @NonNull final String filter) {

		final TitleFilter.Error error = TitleFilter.check(filter);

		if(error != null) {
			return describe(error);
		}

		final List<String> filters = PrefsUtility.pref_title_filters();

		for(int i = 0; i < filters.size(); i++) {
			if(i != position && filters.get(i).equalsIgnoreCase(filter)) {
				return getString(R.string.title_filters_error_duplicate);
			}
		}

		if(position == NEW_FILTER) {
			filters.add(filter);
		} else {
			filters.set(position, filter);
		}

		PrefsUtility.pref_title_filters_set(filters);
		showFilters();

		return null;
	}

	@NonNull
	private String describe(@NonNull final TitleFilter.Error error) {

		if(error.getProblem() == TitleFilter.Problem.INVALID_REGEX
				&& error.getPosition() != null) {

			return getString(
					R.string.title_filters_error_invalid_regex_position,
					error.getPosition());
		}

		@StringRes final int message;

		switch(error.getProblem()) {
			case BLANK:
				message = R.string.title_filters_error_blank;
				break;
			case BLANK_REGEX:
				message = R.string.title_filters_error_blank_regex;
				break;
			case MATCHES_EVERYTHING:
				message = R.string.title_filters_error_matches_everything;
				break;
			case INVALID_REGEX:
			default:
				message = R.string.title_filters_error_invalid_regex;
				break;
		}

		return getString(message);
	}
}
