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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.quantumbadger.redreader.titlefilter.TitlePattern;

import java.util.Arrays;
import java.util.Collections;

/**
 * The cases of the MAUI RSS reader's TitlePatternTests, which this filter follows, plus a few
 * for the Unicode classes that Java needs spelled out.
 */
public class TitlePatternTest {

	private static boolean matches(final String pattern, final String title) {
		return TitlePattern.matcher(Collections.singletonList(pattern)).matches(title);
	}

	private static void assertMatches(final String pattern, final String title) {
		assertTrue("'" + pattern + "' should match '" + title + "'", matches(pattern, title));
	}

	private static void assertNoMatch(final String pattern, final String title) {
		assertFalse("'" + pattern + "' shouldn't match '" + title + "'", matches(pattern, title));
	}

	private static void assertProblem(
			final TitlePattern.Problem.Kind kind,
			final String pattern) {

		final TitlePattern.Problem problem = TitlePattern.problem(pattern);
		assertNotNull("'" + pattern + "' should be refused", problem);
		assertEquals("'" + pattern + "'", kind, problem.kind);
	}

	// ---- Checking

	@Test
	public void blankFilterIsRefused() {
		for(final String pattern : new String[] {"", "   ", null, "\u00A0"}) {
			assertProblem(TitlePattern.Problem.Kind.BLANK, pattern);
		}
	}

	@Test
	public void equalsSignAloneIsRefused() {
		for(final String pattern : new String[] {"=", "=  "}) {
			assertProblem(TitlePattern.Problem.Kind.BLANK_REGEX, pattern);
		}
	}

	@Test
	public void invalidRegexIsRefused() {
		for(final String pattern : new String[] {"=(", "=[a-", "=*x"}) {
			assertProblem(TitlePattern.Problem.Kind.INVALID_REGEX, pattern);
			assertNotNull(TitlePattern.problem(pattern).description);
		}
	}

	@Test
	public void positionOfARegexErrorCountsTheEqualsSign() {
		assertEquals(4, TitlePattern.problem("=ab(").position);
	}

	@Test
	public void usableFilterIsAccepted() {
		for(final String pattern : new String[] {
				"sponsor",
				"(",
				"*x",
				"C++ [AD] $5 \\o/",
				"=^\\[ad\\]",
				"=\\D+ deals?$",
				"a\\E(b",
				"\\Q"}) {
			assertNull("'" + pattern + "'", TitlePattern.problem(pattern));
		}
	}

	@Test
	public void filterThatCanMatchNothingAtAllIsRefused() {
		for(final String pattern : new String[] {"*", "**", "=.*", "=x?", "=^"}) {
			assertProblem(TitlePattern.Problem.Kind.MATCHES_EVERYTHING, pattern);
		}
	}

	// ---- Words, the default

	@Test
	public void wordsMatchAsTypedIgnoringCase() {
		assertMatches("sponsor", "SPONSOR: a new phone");
		assertMatches("Sponsor", "Our sponsor");
		assertMatches("bird", "A rare bird.");
		assertMatches("nice bird", "A nice bird sings");
		assertMatches("C++", "C++ news");
		assertMatches(".NET", "What's new in .NET 10");
		assertMatches("[AD]", "[ad] Buy now");
		assertMatches("(sponsored)", "Phones (Sponsored)");
		assertMatches("$5", "Lunch for $5");
	}

	@Test
	public void wordsMatchOnlyWholeWordsAndSymbolsAreLiteral() {
		assertNoMatch("bird", "Birdsong is back");
		assertNoMatch("bird", "Blackbird sings");
		assertNoMatch("C++", "C++20 arrives");
		assertNoMatch(".NET", "ASP.NET Core");
		assertNoMatch("a.b", "axb");
		assertNoMatch("^ad$", "Ad");
	}

	@Test
	public void starMatchesAnyLetters() {
		assertMatches("bird*", "Birdsong is back");
		assertMatches("bird*", "Bird flu");
		assertMatches("*coin", "Bitcoin price rises");
		assertMatches("*bird*", "Blackbirds sing");
		assertMatches("nice *bird", "A nice songbird");
		assertMatches("nice *bird", "A nice bird");
		assertMatches("go*gle", "Google news");
	}

	@Test
	public void starStaysWithinAWord() {
		assertNoMatch("bird*", "Blackbird sings");
		assertNoMatch("bird* flu", "Birdsong and the flu");
		assertNoMatch("*coin", "Coins found");
	}

	@Test
	public void spacesMatchAnyRunOfSpaces() {
		assertMatches("nice bird", "A nice  bird");
		assertMatches("nice bird", "A nice\u00A0bird");
		assertMatches("  nice   bird ", "A nice bird");
		assertMatches("\u00A0nice\u00A0bird\u00A0", "A nice bird");
	}

	// ---- Unicode, as .NET's \w and \s are

	@Test
	public void lettersOutsideAsciiAreLetters() {
		assertMatches("café", "Le CAFÉ ouvre");
		assertNoMatch("caf", "Le café ouvre");
		assertMatches("caf*", "Le café ouvre");
		assertNoMatch("Zürich", "NeuZürich");
		assertMatches("москва", "Новости: Москва сегодня");
		assertNoMatch("москва", "Подмосква");
	}

	// ---- Regex, after =

	@Test
	public void regexAfterEqualsIsUsedExactlyIgnoringCase() {
		assertMatches("=bird", "Birdsong is back");
		assertMatches("=bird.*|cat.*", "Catalogue");
		assertMatches("=^\\[AD\\]", "[ad] Buy now");
		assertMatches("=\\bbird\\b", "A bird sings");
		assertMatches("= bird", "A bird");
	}

	@Test
	public void regexThatDoesntMatchKeepsTheTitle() {
		assertNoMatch("=^sponsor", "Our sponsor");
		assertNoMatch("=\\bbird\\b", "Birdsong");
		assertNoMatch("=deal", "News");
	}

	// ---- Together

	@Test
	public void titleMatchingAnyFilterMatches() {
		final TitlePattern.TitleMatcher matcher
				= TitlePattern.matcher(Arrays.asList("sponsor", "=deal"));
		assertTrue(matcher.matches("Today's deals"));
		assertTrue(matcher.matches("Sponsor post"));
		assertFalse(matcher.matches("News"));
	}

	@Test
	public void noFiltersMatchNothing() {
		assertFalse(TitlePattern.matcher(Collections.emptyList()).matches("Anything"));
	}

	@Test
	public void unusableFiltersAreLeftOut() {
		assertFalse(TitlePattern.matcher(Arrays.asList("=(", "*", "")).matches("Anything!"));
	}

	private static String repeat(final char c, final int count) {
		final StringBuilder result = new StringBuilder();
		for(int i = 0; i < count; i++) {
			result.append(c);
		}
		return result.toString();
	}

	@Test
	public void regexTooSlowToFinishDoesNotMatch() {
		// The RSS reader's case. Java happens to finish this one quickly.
		assertNoMatch("=(a+)+$", repeat('a', 40) + "!");
	}

	@Test
	public void regexTooSlowToFinishIsTurnedOff() {

		// Slow on Java, whose regexes remember failed attempts in loops, unless there is a
		// backreference: then every way of splitting up the x's is tried
		final String slow = "=(x+)+\\1y";

		assertFalse(TitlePattern.isTooSlow(slow));

		final long start = System.nanoTime();
		assertNoMatch(slow, repeat('x', 40));
		final long elapsedMs = (System.nanoTime() - start) / 1_000_000;

		assertTrue(TitlePattern.isTooSlow(slow));
		assertTrue("Took " + elapsedMs + " ms", elapsedMs < 1000);

		// Left out from then on, even for titles it would match quickly
		assertNoMatch(slow, "xxxy");
	}
}
