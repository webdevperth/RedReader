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

package org.quantumbadger.redreader.titlefilter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * The filters of the title filter, matched anywhere in a title, ignoring case. A filter is
 * words by default: everything is literal except {@code *}, which stands for any letters, and
 * only whole words match. A filter that starts with {@code =} is a regex, used exactly as typed
 * after the {@code =}.
 *
 * <p>This follows the .NET title filter of the MAUI RSS reader. .NET's {@code \w} and
 * {@code \s} are Unicode-aware, while Java's are ASCII-only on the JVM, so the regexes made
 * from words spell out .NET's classes in full, so that both behave alike everywhere.</p>
 */
public final class TitlePattern {

	public static final char REGEX_MARK = '=';

	/** A filter that takes longer than this on one title is treated as not matching it. */
	private static final long TIMEOUT_MS = 100;

	private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;

	/** .NET's {@code \w}: letters, non-spacing marks, decimal digits and connectors. */
	private static final String WORD_CHAR = "[\\p{L}\\p{Mn}\\p{Nd}\\p{Pc}]";

	/** .NET's {@code \s}, which includes non-breaking and other Unicode spaces. */
	private static final String SPACE_CHAR = "[\\f\\n\\r\\t\\x0B\\x85\\p{Z}]";

	/**
	 * Filters that took too long on a title. They are left out until the app restarts: a
	 * regex can't be stopped once it has started on Android, so trying one again could tie
	 * up another thread.
	 */
	private static final Set<String> TOO_SLOW = Collections.newSetFromMap(
			new ConcurrentHashMap<>());

	private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool(runnable -> {
		final Thread thread = new Thread(runnable, "TitlePattern");
		thread.setDaemon(true);
		thread.setPriority(Thread.MIN_PRIORITY);
		return thread;
	});

	private TitlePattern() {}

	/** Why a filter can't be used. */
	public static final class Problem {

		public enum Kind {
			/** "Enter a filter." */
			BLANK,
			/** "Enter a regex after the =." */
			BLANK_REGEX,
			/** "This isn't a valid regex: {description}, at character {position}." */
			INVALID_REGEX,
			/** "This would hide almost everything." */
			MATCHES_EVERYTHING,
			/** "This filter is already in the list." */
			DUPLICATE
		}

		@NonNull public final Kind kind;

		/** For {@link Kind#INVALID_REGEX}: what is wrong, in lower case, or null if unknown. */
		@Nullable public final String description;

		/**
		 * For {@link Kind#INVALID_REGEX}: where the error is, counting from 1 at the
		 * {@code =}, or -1 if unknown.
		 */
		public final int position;

		Problem(
				@NonNull final Kind kind,
				@Nullable final String description,
				final int position) {
			this.kind = kind;
			this.description = description;
			this.position = position;
		}

		Problem(@NonNull final Kind kind) {
			this(kind, null, -1);
		}

		public static Problem duplicate() {
			return new Problem(Kind.DUPLICATE);
		}
	}

	/** Tells whether a title matches a set of filters. */
	public interface TitleMatcher {
		boolean matches(@NonNull String title);
	}

	/** Why the filter can't be used, or null if it can. */
	@Nullable
	public static Problem problem(@Nullable final String pattern) {
		final Pattern[] regex = new Pattern[1];
		return build(pattern, regex);
	}

	/** True if the filter took too long on a title, and is left out until the app restarts. */
	public static boolean isTooSlow(@NonNull final String pattern) {
		return TOO_SLOW.contains(pattern);
	}

	/**
	 * Tells whether a title matches any of the filters. Unusable filters are left out, as are
	 * those that have been too slow.
	 */
	@NonNull
	public static TitleMatcher matcher(@NonNull final Collection<String> patterns) {

		final List<String> sources = new ArrayList<>();
		final List<Pattern> regexes = new ArrayList<>();

		for(final String pattern : patterns) {
			final Pattern[] regex = new Pattern[1];
			if(build(pattern, regex) == null) {
				sources.add(pattern);
				regexes.add(regex[0]);
			}
		}

		if(regexes.isEmpty()) {
			return title -> false;
		}

		return title -> {
			for(int i = 0; i < regexes.size(); i++) {
				if(isMatch(sources.get(i), regexes.get(i), title)) {
					return true;
				}
			}
			return false;
		};
	}

	private static boolean isMatch(
			@NonNull final String source,
			@NonNull final Pattern regex,
			@NonNull final String title) {

		if(TOO_SLOW.contains(source)) {
			return false;
		}

		final long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(TIMEOUT_MS);

		final Future<Boolean> result = EXECUTOR.submit(
				() -> regex.matcher(new DeadlineCharSequence(title, deadline)).find());

		try {
			return result.get(TIMEOUT_MS, TimeUnit.MILLISECONDS);

		} catch(final TimeoutException e) {
			result.cancel(true);
			TOO_SLOW.add(source);
			return false;

		} catch(final ExecutionException e) {
			if(e.getCause() instanceof DeadlineCharSequence.DeadlinePassedException) {
				TOO_SLOW.add(source);
			}
			// Otherwise, such as a stack overflow on a very long title, it doesn't match
			return false;

		} catch(final InterruptedException e) {
			Thread.currentThread().interrupt();
			return false;
		}
	}

	/**
	 * Makes the filter's regex, or says why it can't be used. {@code regex[0]} is set when it
	 * can.
	 */
	@Nullable
	private static Problem build(@Nullable final String pattern, @NonNull final Pattern[] regex) {

		regex[0] = null;

		if(pattern == null || isBlank(pattern)) {
			return new Problem(Problem.Kind.BLANK);
		}

		final boolean isRegex = pattern.charAt(0) == REGEX_MARK;

		if(isRegex && isBlank(pattern.substring(1))) {
			return new Problem(Problem.Kind.BLANK_REGEX);
		}

		final Pattern built;

		try {
			built = Pattern.compile(
					isRegex ? pattern.substring(1) : wholeWords(fromWords(pattern)),
					FLAGS);

		} catch(final PatternSyntaxException e) {
			return new Problem(
					Problem.Kind.INVALID_REGEX,
					describe(e.getDescription()),
					e.getIndex() >= 0 ? e.getIndex() + 1 : -1);

		} catch(final IllegalArgumentException e) {
			return new Problem(Problem.Kind.INVALID_REGEX, null, -1);
		}

		if(built.matcher("").find()) {
			return new Problem(Problem.Kind.MATCHES_EVERYTHING);
		}

		regex[0] = built;
		return null;
	}

	/**
	 * Words become a regex: {@code *} is any letters, a run of spaces is any run of spaces,
	 * and the rest is literal.
	 */
	@NonNull
	private static String fromWords(@NonNull final String words) {

		final String trimmed = trim(words);
		final StringBuilder regex = new StringBuilder();
		final StringBuilder literal = new StringBuilder();
		boolean inSpace = false;

		for(int i = 0; i < trimmed.length(); i++) {

			final char c = trimmed.charAt(i);

			if(isWhiteSpace(c)) {
				appendLiteral(regex, literal);
				if(!inSpace) {
					regex.append(SPACE_CHAR).append('+');
				}
				inSpace = true;
				continue;
			}

			inSpace = false;

			if(c == '*') {
				appendLiteral(regex, literal);
				regex.append(WORD_CHAR).append('*');
			} else {
				literal.append(c);
			}
		}

		appendLiteral(regex, literal);
		return regex.toString();
	}

	private static void appendLiteral(
			@NonNull final StringBuilder regex,
			@NonNull final StringBuilder literal) {

		if(literal.length() > 0) {
			regex.append(Pattern.quote(literal.toString()));
			literal.setLength(0);
		}
	}

	/**
	 * Makes a match start and end at word edges: no letter or digit just before or after it.
	 * Unlike adding {@code \b}, this works for words that begin or end with a symbol, such as
	 * {@code C++}.
	 */
	@NonNull
	private static String wholeWords(@NonNull final String pattern) {
		return "(?<!" + WORD_CHAR + ")(?:" + pattern + ")(?!" + WORD_CHAR + ")";
	}

	/** .NET's {@code char.IsWhiteSpace}, which, unlike Java's, counts non-breaking spaces. */
	private static boolean isWhiteSpace(final char c) {

		if((c >= '\t' && c <= '\r') || c == '\u0085') {
			return true;
		}

		final int type = Character.getType(c);

		return type == Character.SPACE_SEPARATOR
				|| type == Character.LINE_SEPARATOR
				|| type == Character.PARAGRAPH_SEPARATOR;
	}

	private static boolean isBlank(@NonNull final String text) {
		return trim(text).isEmpty();
	}

	/** .NET's {@code string.Trim()}. */
	@NonNull
	private static String trim(@NonNull final String text) {

		int start = 0;
		int end = text.length();

		while(start < end && isWhiteSpace(text.charAt(start))) {
			start++;
		}

		while(end > start && isWhiteSpace(text.charAt(end - 1))) {
			end--;
		}

		return text.substring(start, end);
	}

	/**
	 * Makes a regex error readable. "Unclosed group" becomes "unclosed group", and Android's
	 * "U_REGEX_MISMATCHED_PAREN" becomes "mismatched paren".
	 */
	@Nullable
	private static String describe(@Nullable final String description) {

		if(description == null || description.isEmpty()) {
			return null;
		}

		String result = description;

		if(result.startsWith("U_REGEX_")) {
			result = result.substring("U_REGEX_".length()).replace('_', ' ');
		}

		return result.toLowerCase(Locale.ROOT);
	}

	/**
	 * A title that stops a regex once a deadline has passed. This works on the JVM, whose
	 * regexes read the text one character at a time. Android copies the text first, so there
	 * the regex can't be stopped, and only the wait for it is cut short.
	 */
	private static final class DeadlineCharSequence implements CharSequence {

		static final class DeadlinePassedException extends RuntimeException {
			DeadlinePassedException() {
				super("Title filter took too long");
			}
		}

		@NonNull private final String mText;
		private final long mDeadline;
		private int mReads;

		DeadlineCharSequence(@NonNull final String text, final long deadline) {
			mText = text;
			mDeadline = deadline;
		}

		@Override
		public int length() {
			return mText.length();
		}

		@Override
		public char charAt(final int index) {
			// Checking the time on every read would slow every match down
			if((++mReads & 0xFFF) == 0 && System.nanoTime() > mDeadline) {
				throw new DeadlinePassedException();
			}
			return mText.charAt(index);
		}

		@NonNull
		@Override
		public CharSequence subSequence(final int start, final int end) {
			return new DeadlineCharSequence(mText.substring(start, end), mDeadline);
		}

		@NonNull
		@Override
		public String toString() {
			return mText;
		}
	}
}
