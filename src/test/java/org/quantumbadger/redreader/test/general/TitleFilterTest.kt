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

package org.quantumbadger.redreader.test.general

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.quantumbadger.redreader.common.TitleFilter
import org.quantumbadger.redreader.common.TitleFilter.Problem

class TitleFilterTest {

	private fun assertMatches(filter: String, vararg titles: String) = titles.forEach {
		assertTrue("'$filter' should match '$it'", TitleFilter.of(listOf(filter)).matches(it))
	}

	private fun assertNoMatch(filter: String, vararg titles: String) = titles.forEach {
		assertFalse("'$filter' shouldn't match '$it'", TitleFilter.of(listOf(filter)).matches(it))
	}

	private fun assertRefused(problem: Problem, vararg filters: String) = filters.forEach {
		assertEquals("'$it'", problem, TitleFilter.check(it)?.problem)
	}

	@Test
	fun unusableFiltersAreRefused() {
		assertRefused(Problem.BLANK, "", "   ")
		assertRefused(Problem.BLANK_REGEX, "=", "=  ")
		assertRefused(Problem.INVALID_REGEX, "=(", "=[a-", "=*x")
		assertRefused(Problem.MATCHES_EVERYTHING, "*", "**", "=.*", "=x?", "=^")
	}

	@Test
	fun errorPositionCountsTheEqualsSign() {
		// The "*" is the 2nd character typed
		assertEquals(2, TitleFilter.check("=*x")?.position)
	}

	@Test
	fun usableFiltersAreAccepted() {
		listOf("sponsor", "(", "*x", "C++ [AD] $5 \\o/", "=^\\[ad\\]", "=\\D+ deals?$").forEach {
			assertNull(it, TitleFilter.check(it))
		}
	}

	@Test
	fun wordsMatchAsTypedIgnoringCase() {
		assertMatches("sponsor", "SPONSOR: a new phone")
		assertMatches("Sponsor", "Our sponsor")
		assertMatches("bird", "A rare bird.")
		assertMatches("nice bird", "A nice bird sings")
		assertMatches("C++", "C++ news")
		assertMatches(".NET", "What's new in .NET 10")
		assertMatches("[AD]", "[ad] Buy now")
		assertMatches("(sponsored)", "Phones (Sponsored)")
		assertMatches("$5", "Lunch for $5")
		assertMatches("a_b", "What is a_b?")
		assertMatches("\uD83D\uDE00", "Good news \uD83D\uDE00")
	}

	@Test
	fun onlyWholeWordsMatchAndSymbolsAreLiteral() {
		assertNoMatch("bird", "Birdsong is back", "Blackbird sings", "bird_house", "bird2")
		assertNoMatch("C++", "C++20 arrives")
		assertNoMatch(".NET", "ASP.NET Core")
		assertNoMatch("a.b", "axb")
		assertNoMatch("^ad$", "Ad")
	}

	@Test
	fun starMatchesLettersWithinAWord() {
		assertMatches("bird*", "Birdsong is back", "Bird flu")
		assertMatches("*coin", "Bitcoin price rises")
		assertMatches("*bird*", "Blackbirds sing")
		assertMatches("nice *bird", "A nice songbird", "A nice bird")
		assertMatches("go*gle", "Google news")

		assertNoMatch("bird*", "Blackbird sings")
		assertNoMatch("bird* flu", "Birdsong and the flu")
		assertNoMatch("*coin", "Coins found")
	}

	@Test
	fun spacesMatchAnyRunOfSpaces() {
		assertMatches("nice bird", "A nice  bird", "A nice\u00A0bird")
		assertMatches("  nice   bird ", "A nice bird")
	}

	@Test
	fun accentedAndNonLatinLettersAreLetters() {
		assertMatches("caf*", "Le Café")
		assertMatches("ÉCOLE", "Une école")
		assertMatches("нов*", "Новости дня")
		assertNoMatch("caf", "Le Café")
		assertNoMatch("cole", "Une école")
	}

	@Test
	fun regexIsUsedExactlyIgnoringCase() {
		assertMatches("=bird", "Birdsong is back")
		assertMatches("=bird.*|cat.*", "Catalogue")
		assertMatches("=^\\[AD\\]", "[ad] Buy now")
		assertMatches("=\\bbird\\b", "A bird sings")
		assertMatches("= bird", "A bird")

		assertNoMatch("=^sponsor", "Our sponsor")
		assertNoMatch("=\\bbird\\b", "Birdsong")
		assertNoMatch("=deal", "News")
	}

	@Test
	fun anyFilterCanMatchAndUnusableOnesAreSkipped() {
		val filter = TitleFilter.of(listOf("=(", "*", "", "sponsor", "=deal"))
		assertTrue(filter.matches("Today's deals"))
		assertTrue(filter.matches("Sponsor post"))
		assertFalse(filter.matches("News"))

		assertFalse(TitleFilter.NONE.matches("Anything"))
	}
}
