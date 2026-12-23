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

import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

/**
 * A set of filters which are matched anywhere in a post title, ignoring case.
 *
 * A filter is words by default: everything is literal except "*", which stands for any letters,
 * and only whole words match. A filter which starts with "=" is a regex, used exactly as typed
 * after the "=".
 */
class TitleFilter private constructor(private val regexes: List<Pattern>) {

	enum class Problem {
		BLANK,
		BLANK_REGEX,
		INVALID_REGEX,
		MATCHES_EVERYTHING,
	}

	/**
	 * Why a filter can't be used. The position is roughly the 1-based index of the character
	 * which caused the problem (on Android, it can be the one after), or null if unknown.
	 */
	data class Error(val problem: Problem, val position: Int? = null)

	fun matches(title: String) = regexes.any { find(it, title) }

	companion object {

		private const val REGEX_MARK = '='

		// In Java, \w and \s only cover ASCII by default. The flag which changes this isn't
		// supported on Android.
		private const val WORD_CHAR = "[\\p{L}\\p{Mn}\\p{Nd}\\p{Pc}]"
		private const val SPACES = "[\\s\\p{Z}\\u0085]+"

		@JvmField
		val NONE = TitleFilter(emptyList())

		/** Filters which can't be used are left out. */
		@JvmStatic
		fun of(filters: Collection<String>) = TitleFilter(filters.mapNotNull {
			if (check(it) == null) compile(it) else null
		})

		/** Says why the filter can't be used, or returns null if it can. */
		@JvmStatic
		fun check(filter: String): Error? {

			if (filter.isBlank()) {
				return Error(Problem.BLANK)
			}

			if (filter[0] == REGEX_MARK && filter.substring(1).isBlank()) {
				return Error(Problem.BLANK_REGEX)
			}

			val regex = try {
				compile(filter)
			} catch (e: PatternSyntaxException) {
				// One for the "=", and one because the index starts at zero
				return Error(
					Problem.INVALID_REGEX,
					if (e.index >= 0) e.index + 2 else null
				)
			} catch (_: IllegalArgumentException) {
				return Error(Problem.INVALID_REGEX)
			}

			// This would also match between the words of most titles
			return if (find(regex, "")) Error(Problem.MATCHES_EVERYTHING) else null
		}

		private fun compile(filter: String) = Pattern.compile(
			if (filter[0] == REGEX_MARK) filter.substring(1) else wordsToRegex(filter),
			Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE
		)

		private fun wordsToRegex(words: String): String {

			val regex = StringBuilder()
			var inSpace = false

			for (c in words.trim()) {

				val isSpace = c.isWhitespace()

				if (isSpace) {
					if (!inSpace) {
						regex.append(SPACES)
					}
				} else if (c == '*') {
					regex.append(WORD_CHAR).append('*')
				} else if (c.code < 128 && !c.isLetterOrDigit()) {
					regex.append('\\').append(c)
				} else {
					regex.append(c)
				}

				inSpace = isSpace
			}

			// Unlike \b, this works for words which begin or end with a symbol, such as "C++"
			return "(?<!$WORD_CHAR)(?:$regex)(?!$WORD_CHAR)"
		}

		private fun find(regex: Pattern, text: String) = try {
			regex.matcher(text).find()
		} catch (_: StackOverflowError) {
			// The regex is too complex for this title
			false
		} catch (_: RuntimeException) {
			false
		}
	}
}
