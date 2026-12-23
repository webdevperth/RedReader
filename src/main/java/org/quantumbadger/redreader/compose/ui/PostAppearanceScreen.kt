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

package org.quantumbadger.redreader.compose.ui

import androidx.annotation.ColorInt
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.quantumbadger.redreader.R
import org.quantumbadger.redreader.common.HslColour
import org.quantumbadger.redreader.common.PostTitleFont
import org.quantumbadger.redreader.common.PrefsUtility
import org.quantumbadger.redreader.compose.ctx.RRComposeContextTest
import org.quantumbadger.redreader.compose.prefs.LocalComposePrefs
import org.quantumbadger.redreader.compose.theme.LocalComposeTheme
import org.quantumbadger.redreader.compose.theme.StyledText

@Immutable
data class PostTitleThemeColours(
	val title: Color,
	val readTitle: Color,
	val background: Color
)

/**
 * @param fonts Empty while the fonts are still loading
 * @param initialFontId Null for the default font
 * @param initialColour Null for the theme's own colour
 */
@Composable
fun PostAppearanceScreen(
	fonts: List<PostTitleFont>,
	initialFontId: String?,
	@ColorInt initialColour: Int?,
	themeColours: PostTitleThemeColours,
	onCancel: () -> Unit,
	onSave: (fontId: String?, colour: Int?) -> Unit
) {
	var fontId by rememberSaveable { mutableStateOf(initialFontId) }

	var colour by rememberSaveable {
		mutableStateOf(initialColour?.let(HslColour::fromColorInt))
	}

	AppearanceDialogLayout(
		title = stringResource(R.string.pref_appearance_post_appearance_title),
		onReset = {
			fontId = null
			colour = null
		},
		onCancel = onCancel,
		onOk = { onSave(fontId, colour?.toColorInt()) }
	) {
		TitlePreview(
			font = fonts.firstOrNull { it.id == fontId },
			colour = colour,
			themeColours = themeColours
		)

		Spacer(Modifier.height(16.dp))

		FontDropdown(
			fonts = fonts,
			selectedId = fontId,
			onSelect = { fontId = it }
		)

		Spacer(Modifier.height(16.dp))

		LocalComposeTheme.current.reportFlow.item.StyledText(
			stringResource(R.string.post_appearance_title_colour)
		)

		TextColourPicker(
			colour = colour,
			themeColour = themeColours.title,
			onColourChange = { colour = it }
		)
	}
}

@Composable
private fun TitlePreview(
	font: PostTitleFont?,
	colour: HslColour?,
	themeColours: PostTitleThemeColours
) {
	val fontFamily = remember(font) { font?.let { FontFamily(it.typeface) } }
	val fontSize = 14.sp * LocalComposePrefs.current.appearanceFontScalePosts

	AppearancePreviewBox(themeColours.background) {
		Text(
			text = stringResource(R.string.post_appearance_preview),
			color = colour?.let { Color(it.toColorInt()) } ?: themeColours.title,
			fontFamily = fontFamily,
			fontSize = fontSize
		)

		Spacer(Modifier.height(8.dp))

		Text(
			text = stringResource(R.string.post_appearance_preview_read),
			color = colour?.let { Color(PrefsUtility.dimPostTitleColour(it.toColorInt())) }
				?: themeColours.readTitle,
			fontFamily = fontFamily,
			fontSize = fontSize
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FontDropdown(
	fonts: List<PostTitleFont>,
	selectedId: String?,
	onSelect: (String?) -> Unit
) {
	val menuTheme = LocalComposeTheme.current.dropdownMenu

	var expanded by remember { mutableStateOf(false) }

	val defaultName = stringResource(R.string.post_appearance_font_default)

	ExposedDropdownMenuBox(
		expanded = expanded,
		onExpandedChange = { expanded = it }
	) {
		OutlinedTextField(
			value = fonts.firstOrNull { it.id == selectedId }?.name ?: defaultName,
			onValueChange = {},
			readOnly = true,
			singleLine = true,
			label = { Text(stringResource(R.string.post_appearance_title_font)) },
			trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
			modifier = Modifier
				.fillMaxWidth()
				.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
		)

		ExposedDropdownMenu(
			expanded = expanded,
			onDismissRequest = { expanded = false },
			containerColor = menuTheme.background
		) {
			FontMenuItem(name = defaultName, font = null) {
				onSelect(null)
				expanded = false
			}

			fonts.forEach { font ->
				FontMenuItem(name = font.name, font = font) {
					onSelect(font.id)
					expanded = false
				}
			}
		}
	}
}

@Composable
private fun FontMenuItem(
	name: String,
	font: PostTitleFont?,
	onClick: () -> Unit
) {
	val fontFamily = remember(font) { font?.let { FontFamily(it.typeface) } }

	DropdownMenuItem(
		text = {
			Text(
				text = name,
				style = LocalComposeTheme.current.dropdownMenu.text.copy(fontFamily = fontFamily)
			)
		},
		onClick = onClick
	)
}

@Composable
@Preview
private fun PreviewPostAppearanceScreen() {
	RRComposeContextTest {
		PostAppearanceScreen(
			fonts = emptyList(),
			initialFontId = null,
			initialColour = 0xFF1565C0.toInt(),
			themeColours = PostTitleThemeColours(
				title = Color.Black,
				readTitle = Color.Gray,
				background = Color.White
			),
			onCancel = {},
			onSave = { _, _ -> }
		)
	}
}
