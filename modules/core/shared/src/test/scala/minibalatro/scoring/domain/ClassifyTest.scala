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

import minibalatro.scoring.CardSyntax
import minibalatro.shared.*

class ClassifyTest extends munit.FunSuite, CardSyntax:
  private val handCases = List(
    ("RoyalFlush sorted", "10S JS QS KS AS", PokerHand.RoyalFlush, "10S JS QS KS AS"),
    ("RoyalFlush unsorted", "AS QS 10S KS JS", PokerHand.RoyalFlush, "AS QS 10S KS JS"),
    ("StraightFlush mid", "5H 6H 7H 8H 9H", PokerHand.StraightFlush, "5H 6H 7H 8H 9H"),
    ("StraightFlush 9..K", "KS QS 9S JS 10S", PokerHand.StraightFlush, "KS QS 9S JS 10S"),
    ("StraightFlush wheel A-5", "AD 2D 3D 4D 5D", PokerHand.StraightFlush, "AD 2D 3D 4D 5D"),
    ("FourOfAKind with kicker", "QH 2C QS QD QC", PokerHand.FourOfAKind, "QH QS QD QC"),
    ("FullHouse", "KS 9H KD 9C KH", PokerHand.FullHouse, "KS 9H KD 9C KH"),
    ("Flush", "2C 5C 9C JC AC", PokerHand.Flush, "2C 5C 9C JC AC"),
    ("Straight broadway mixed suits", "AS QH 10S KS JS", PokerHand.Straight, "AS QH 10S KS JS"),
    ("Straight descending", "9D 8S 7C 6H 5D", PokerHand.Straight, "9D 8S 7C 6H 5D"),
    ("Straight wheel A-5", "AC 2D 3H 4S 5C", PokerHand.Straight, "AC 2D 3H 4S 5C"),
    ("ThreeOfAKind with kickers", "7H 2S 7D KC 7C", PokerHand.ThreeOfAKind, "7H 7D 7C"),
    ("TwoPair with kicker", "JD 4H JS 9C 4D", PokerHand.TwoPair, "JD 4H JS 4D"),
    ("Pair with kickers", "7D 9C 7S 2H KH", PokerHand.Pair, "7D 7S"),
    (
      "Pair inside 5-rank span (requires 5 distinct ranks)",
      "4H 4S 6D 7C 8H",
      PokerHand.Pair,
      "4H 4S"
    ),
    ("HighCard face tie-break J/Q/K", "JH QS KD 2C 7H", PokerHand.HighCard, "KD"),
    ("HighCard", "2S 9D 4H KC 7C", PokerHand.HighCard, "KC")
  )

  for (label, playedSpec, expectedHand, expectedScoringSpec) <- handCases do
    test(s"classify $label: $playedSpec"):
      assertEquals(Scoring.classify(cards(playedSpec)), (expectedHand, cards(expectedScoringSpec)))

  test("hand type is invariant across all permutations and scoringCards preserves played order"):
    for (_, playedSpec, expectedHand, expectedScoringSpec) <- handCases do
      val expectedSet = cards(expectedScoringSpec).toSet
      for perm <- cards(playedSpec).permutations do
        val (hand, scoring) = Scoring.classify(perm)
        assertEquals(hand, expectedHand)
        assertEquals(scoring, perm.filter(expectedSet.contains))

  test("accepts all ten legal straight sequences and rejects wrap-around Q-K-A-2-3"):
    val ranks       = Rank.values.toVector
    val legalGroups = Vector(Rank.Ace, Rank.Two, Rank.Three, Rank.Four, Rank.Five) +:
      ranks.sliding(5).toVector
    val mixedSuits = Vector(Suit.Spades, Suit.Hearts, Suit.Clubs, Suit.Diamonds, Suit.Spades)
    assertEquals(legalGroups.size, 10)
    for group <- legalGroups do
      val handCards = group.zip(mixedSuits).map(Card.apply)
      assertEquals(Scoring.classify(handCards), (PokerHand.Straight, handCards))
    assertEquals(Scoring.classify(cards("QH KS AC 2D 3H")), (PokerHand.HighCard, cards("AC")))

  test("supports 1..4 played cards without false flush or straight"):
    assertEquals(Scoring.classify(cards("7D")), (PokerHand.HighCard, cards("7D")))
    assertEquals(Scoring.classify(cards("2H 2S")), (PokerHand.Pair, cards("2H 2S")))
    assertEquals(Scoring.classify(cards("2H 3H 4H 5H")), (PokerHand.HighCard, cards("5H")))
    assertEquals(Scoring.classify(cards("8S 8D 8C")), (PokerHand.ThreeOfAKind, cards("8S 8D 8C")))
    assertEquals(Scoring.classify(cards("5H 5D 9C 9S")), (PokerHand.TwoPair, cards("5H 5D 9C 9S")))
    assertEquals(
      Scoring.classify(cards("4H 4D 4C 4S")),
      (PokerHand.FourOfAKind, cards("4H 4D 4C 4S"))
    )

  test("rejects empty hand, more than five cards, or duplicate cards"):
    intercept[IllegalArgumentException](Scoring.classify(Vector.empty))
    intercept[IllegalArgumentException](Scoring.classify(cards("2S 3S 4S 5S 6S 7S")))
    intercept[IllegalArgumentException](Scoring.classify(cards("AS AS")))
    intercept[IllegalArgumentException](Scoring.classify(cards("QH QH QH QH QH")))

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
