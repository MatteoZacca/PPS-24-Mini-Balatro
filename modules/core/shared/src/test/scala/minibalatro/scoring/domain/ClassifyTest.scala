/*
 * Mini-Balatro - A cross-platform Scala 3 roguelike poker deckbuilder.
 * Copyright (C) 2026 Matteo Zaccarini, Yosberto Baro, Eleonora Falconi
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package minibalatro.scoring.domain

import minibalatro.shared.*

class ClassifyTest extends munit.FunSuite:
  private val ranksByCode = Map(
    "2"  -> Rank.Two,
    "3"  -> Rank.Three,
    "4"  -> Rank.Four,
    "5"  -> Rank.Five,
    "6"  -> Rank.Six,
    "7"  -> Rank.Seven,
    "8"  -> Rank.Eight,
    "9"  -> Rank.Nine,
    "10" -> Rank.Ten,
    "J"  -> Rank.Jack,
    "Q"  -> Rank.Queen,
    "K"  -> Rank.King,
    "A"  -> Rank.Ace
  )
  private val suitsByCode = Map(
    'S' -> Suit.Spades,
    'H' -> Suit.Hearts,
    'C' -> Suit.Clubs,
    'D' -> Suit.Diamonds
  )

  // Helper solo per i test: cards"10S JS ..." costruisce un vero Vector[Card] tipizzato.
  extension (sc: StringContext)
    private def cards(args: Any*): Vector[Card] =
      sc.s(args*)
        .trim
        .split("\\s+")
        .toVector
        .map: token =>
          Card(ranksByCode(token.init), suitsByCode(token.last))

  test("classifies all ten poker hands and excludes kickers"):
    val cases = List(
      (cards"10S JS QS KS AS", PokerHand.RoyalFlush, cards"10S JS QS KS AS"),
      (cards"5H 6H 7H 8H 9H", PokerHand.StraightFlush, cards"5H 6H 7H 8H 9H"),
      (cards"AD 2D 3D 4D 5D", PokerHand.StraightFlush, cards"AD 2D 3D 4D 5D"),
      (cards"QH 2C QS QD QC", PokerHand.FourOfAKind, cards"QH QS QD QC"),
      (cards"KS 9H KD 9C KH", PokerHand.FullHouse, cards"KS 9H KD 9C KH"),
      (cards"2C 5C 9C JC AC", PokerHand.Flush, cards"2C 5C 9C JC AC"),
      (cards"9D 8S 7C 6H 5D", PokerHand.Straight, cards"9D 8S 7C 6H 5D"),
      (cards"AC 2D 3H 4S 5C", PokerHand.Straight, cards"AC 2D 3H 4S 5C"),
      (cards"7H 2S 7D KC 7C", PokerHand.ThreeOfAKind, cards"7H 7D 7C"),
      (cards"JD 4H JS 9C 4D", PokerHand.TwoPair, cards"JD 4H JS 4D"),
      (cards"7D 9C 7S 2H KH", PokerHand.Pair, cards"7D 7S"),
      (cards"2S 9D 4H KC 7C", PokerHand.HighCard, cards"KC")
    )
    for (played, expectedHand, expectedScoring) <- cases do
      assertEquals(Scoring.classify(played), (expectedHand, expectedScoring))

  test("rejects wrap-around straight Q-K-A-2-3"):
    assertEquals(Scoring.classify(cards"QH KS AC 2D 3H"), (PokerHand.HighCard, cards"AC"))

  test("supports fewer than five played cards without false flush or straight"):
    assertEquals(Scoring.classify(cards"7D"), (PokerHand.HighCard, cards"7D"))
    assertEquals(Scoring.classify(cards"2H 3H 4H 5H"), (PokerHand.HighCard, cards"5H"))
    assertEquals(Scoring.classify(cards"8S 8D 8C"), (PokerHand.ThreeOfAKind, cards"8S 8D 8C"))

  test("rejects empty hand or more than five cards"):
    intercept[IllegalArgumentException](Scoring.classify(Vector.empty))
    intercept[IllegalArgumentException](Scoring.classify(cards"2S 3S 4S 5S 6S 7S"))

  test("base Chips and Mult match FR-S03 for every PokerHand"):
    val expected = Map(
      PokerHand.RoyalFlush    -> (100, 8),
      PokerHand.StraightFlush -> (100, 8),
      PokerHand.FourOfAKind   -> (60, 7),
      PokerHand.FullHouse     -> (40, 4),
      PokerHand.Flush         -> (35, 4),
      PokerHand.Straight      -> (30, 4),
      PokerHand.ThreeOfAKind  -> (30, 3),
      PokerHand.TwoPair       -> (20, 2),
      PokerHand.Pair          -> (10, 2),
      PokerHand.HighCard      -> (5, 1)
    )
    for hand <- PokerHand.values do assertEquals((hand.baseChips, hand.baseMult), expected(hand))
