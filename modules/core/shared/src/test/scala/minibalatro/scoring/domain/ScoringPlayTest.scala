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

import scala.compiletime.testing.typeChecks

class ScoringPlayTest extends munit.FunSuite, CardSyntax:
  private val containsPair: Set[PokerHand] = Set(
    PokerHand.Pair,
    PokerHand.TwoPair,
    PokerHand.ThreeOfAKind,
    PokerHand.FullHouse,
    PokerHand.FourOfAKind
  )

  private def joker(id: String, rules: Rule*): Joker =
    Joker(JokerId(id), id, rules.toList)

  private val plainJoker = joker(
    "j_joker",
    Rule(Trigger.EndOfHand, Condition.Always, Effect.AddMult(Amount.Fixed(4)))
  )

  private val jollyJoker = joker(
    "j_jolly",
    Rule(Trigger.EndOfHand, Condition.HandIn(containsPair), Effect.AddMult(Amount.Fixed(8)))
  )

  private val duoJoker = joker(
    "j_duo",
    Rule(Trigger.EndOfHand, Condition.HandIn(containsPair), Effect.TimesMult(2.0))
  )

  private val greenJoker = joker(
    "j_green",
    Rule(Trigger.HandPlayed, Condition.Always, Effect.CounterAdd(1)),
    Rule(Trigger.CardsDiscarded, Condition.Always, Effect.CounterAdd(-1)),
    Rule(Trigger.EndOfHand, Condition.Always, Effect.AddMult(Amount.Counter))
  )

  private val lustyJoker = joker(
    "j_lusty",
    Rule(Trigger.CardScored, Condition.CardSuit(Suit.Hearts), Effect.AddMult(Amount.Fixed(3)))
  )

  private val fibonacciJoker = joker(
    "j_fibonacci",
    Rule(
      Trigger.CardScored,
      Condition.CardRankIn(Set(Rank.Ace, Rank.Two, Rank.Three, Rank.Five, Rank.Eight)),
      Effect.AddMult(Amount.Fixed(8))
    )
  )

  private val baronJoker = joker(
    "j_baron",
    Rule(Trigger.CardHeld, Condition.CardRankIn(Set(Rank.King)), Effect.TimesMult(1.5))
  )

  private val raisedFistJoker = joker(
    "j_raised_fist",
    Rule(Trigger.CardHeld, Condition.LowestHeldCard, Effect.AddMult(Amount.CardChipsTimes(2)))
  )

  private val bannerJoker = joker(
    "j_banner",
    Rule(Trigger.EndOfHand, Condition.Always, Effect.AddChips(Amount.PerDiscard(30)))
  )

  private val acrobatJoker = joker(
    "j_acrobat",
    Rule(Trigger.EndOfHand, Condition.LastHand, Effect.TimesMult(3.0))
  )

  private val halfJoker = joker(
    "j_half",
    Rule(Trigger.EndOfHand, Condition.MaxPlayedCards(3), Effect.AddMult(Amount.Fixed(20)))
  )

  test("Rank.chips matches FR-S02 for all thirteen ranks"):
    val expected = List(
      Rank.Two   -> 2,
      Rank.Three -> 3,
      Rank.Four  -> 4,
      Rank.Five  -> 5,
      Rank.Six   -> 6,
      Rank.Seven -> 7,
      Rank.Eight -> 8,
      Rank.Nine  -> 9,
      Rank.Ten   -> 10,
      Rank.Jack  -> 10,
      Rank.Queen -> 10,
      Rank.King  -> 10,
      Rank.Ace   -> 11
    )
    for (rank, chips) <- expected do assertEquals(rank.chips, chips)

  test("Step.total floors fractional products and clamps negatives to zero"):
    assertEquals(Step(Source.Base(PokerHand.HighCard), 15, 1.5).total, 22L)
    assertEquals(Step(Source.Base(PokerHand.HighCard), 45, 3.375).total, 151L)
    assertEquals(Step(Source.Base(PokerHand.HighCard), 16, 5.0625).total, 81L)
    assertEquals(Step(Source.Base(PokerHand.HighCard), -5, 2.0).total, 0L)

  test("Joker.hasCounter detects rules that read or modify counter"):
    val chipCounter = joker(
      "j_chip_cnt",
      Rule(Trigger.EndOfHand, Condition.Always, Effect.AddChips(Amount.Counter))
    )
    assert(greenJoker.hasCounter)
    assert(chipCounter.hasCounter)
    assert(!plainJoker.hasCounter)
    assert(!duoJoker.hasCounter)

  test("Rule forbids phase-incompatible conditions, amounts, and effects at compile time"):
    // Positive controls verify the names and signatures inside typeChecks remain valid.
    assert(
      typeChecks(
        "Rule(Trigger.EndOfHand, Condition.Always, Effect.AddMult(Amount.Fixed(1)))"
      )
    )
    assert(
      typeChecks(
        "Rule(Trigger.CardsDiscarded, Condition.Always, Effect.CounterAdd(-1))"
      )
    )
    assert(
      !typeChecks(
        "Rule(Trigger.EndOfHand, Condition.CardSuit(Suit.Hearts), Effect.AddMult(Amount.Fixed(1)))"
      )
    )
    assert(
      !typeChecks(
        "Rule(Trigger.CardScored, Condition.LowestHeldCard, Effect.AddMult(Amount.Fixed(1)))"
      )
    )
    assert(
      !typeChecks(
        "Rule(Trigger.EndOfHand, Condition.Always, Effect.AddMult(Amount.CardChipsTimes(2)))"
      )
    )
    assert(
      !typeChecks(
        "Rule(Trigger.CardsDiscarded, Condition.Always, Effect.AddMult(Amount.Fixed(1)))"
      )
    )
    assert(
      !typeChecks(
        "Rule(Trigger.CardsDiscarded, Condition.LastHand, Effect.CounterAdd(-1))"
      )
    )

  test("base play without jokers excludes kickers and matches trace.last.total"):
    val input =
      ScoringInput(cards("7D 9C 7S 2H KH"), cards("AS"), handsRemaining = 4, discardsRemaining = 3)
    val result = Scoring.play(input, Vector.empty)
    assertEquals(result.points, 48L) // Pair (10 x 2) + 7 + 7 = 24 x 2
    assertEquals(result.points, result.trace.last.total)
    assertEquals(
      result.trace,
      Vector(
        Step(Source.Base(PokerHand.Pair), 10, 2.0),
        Step(Source.Scored(Card(Rank.Seven, Suit.Diamonds)), 17, 2.0),
        Step(Source.Scored(Card(Rank.Seven, Suit.Spades)), 24, 2.0)
      )
    )

  test("shared worked example: moves 1, 2, 2-bis, 3 and second blind moves 7..10"):
    val startJokers = Vector(plainJoker, greenJoker)

    // Move 1: play 5H 5C -> Pair, 20 x 7 = 140, Green Joker counter 0 -> 1.
    val move1 = Scoring.play(
      ScoringInput(
        cards("5H 5C"),
        cards("KC KS QS 10D QC JH"),
        handsRemaining = 4,
        discardsRemaining = 3
      ),
      startJokers
    )
    assertEquals(move1.points, 140L)
    assertEquals(move1.jokers.map(_.counter), Vector(0, 1))
    assertEquals(
      move1.trace,
      Vector(
        Step(Source.Base(PokerHand.Pair), 10, 2.0),
        Step(Source.Fired(greenJoker.id, None), 10, 2.0),
        Step(Source.Scored(Card(Rank.Five, Suit.Hearts)), 15, 2.0),
        Step(Source.Scored(Card(Rank.Five, Suit.Clubs)), 20, 2.0),
        Step(Source.Fired(plainJoker.id, None), 20, 6.0),
        Step(Source.Fired(greenJoker.id, None), 20, 7.0)
      )
    )

    // Move 2: discard 10D JH -> counter 1 -> 0; an immediate extra discard stays clamped at 0.
    val afterMove2 = Scoring.discard(
      ScoringInput(
        cards("10D JH"),
        cards("KC KS QS QC 6C 6D"),
        handsRemaining = 3,
        discardsRemaining = 3
      ),
      move1.jokers
    )
    assertEquals(afterMove2.map(_.counter), Vector(0, 0))
    assertEquals(afterMove2.head, plainJoker)

    val afterExtraDiscard = Scoring.discard(
      ScoringInput(cards("6C"), cards("KC KS QS QC 6D"), handsRemaining = 3, discardsRemaining = 2),
      afterMove2
    )
    assertEquals(afterExtraDiscard.map(_.counter), Vector(0, 0))

    // Move 3: play KC KS QS 6C QC -> Two Pair (6C kicker excluded), 60 x 7 = 420, counter 0 -> 1.
    val move3 = Scoring.play(
      ScoringInput(
        cards("KC KS QS 6C QC"),
        cards("6D 4S 9H"),
        handsRemaining = 3,
        discardsRemaining = 2
      ),
      afterMove2
    )
    assertEquals(move3.points, 420L)
    assertEquals(move3.jokers.map(_.counter), Vector(0, 1))
    assertEquals(
      move3.trace,
      Vector(
        Step(Source.Base(PokerHand.TwoPair), 20, 2.0),
        Step(Source.Fired(greenJoker.id, None), 20, 2.0),
        Step(Source.Scored(Card(Rank.King, Suit.Clubs)), 30, 2.0),
        Step(Source.Scored(Card(Rank.King, Suit.Spades)), 40, 2.0),
        Step(Source.Scored(Card(Rank.Queen, Suit.Spades)), 50, 2.0),
        Step(Source.Scored(Card(Rank.Queen, Suit.Clubs)), 60, 2.0),
        Step(Source.Fired(plainJoker.id, None), 60, 6.0),
        Step(Source.Fired(greenJoker.id, None), 60, 7.0)
      )
    )

    // Moves 7..10 (Big Blind, Jolly Joker bought in position 2): High Card each move, Jolly never fires.
    val secondBlindMoves = List(
      ("2C", "JD 4D JC AC 3H 6H 8D", 4, 49L, 7, 2),
      ("3H", "JD 4D JC AC 6H 8D 9S", 3, 64L, 8, 3),
      ("4D", "JD JC AC 6H 8D 9S 5D", 2, 81L, 9, 4),
      ("6H", "JD JC AC 8D 9S 5D QH", 1, 110L, 11, 5)
    )
    val finalJokers = secondBlindMoves.foldLeft(move3.jokers :+ jollyJoker):
      case (jokers, (played, held, handsLeft, expectedPoints, expectedChips, expectedCounter)) =>
        val playedCard = cards(played).head
        val res        = Scoring.play(
          ScoringInput(
            cards(played),
            cards(held),
            handsRemaining = handsLeft,
            discardsRemaining = 3
          ),
          jokers
        )
        assertEquals(res.points, expectedPoints)
        assertEquals(res.jokers.map(_.counter), Vector(0, expectedCounter, 0))
        assertEquals(
          res.trace,
          Vector(
            Step(Source.Base(PokerHand.HighCard), 5, 1.0),
            Step(Source.Fired(greenJoker.id, None), 5, 1.0),
            Step(Source.Scored(playedCard), expectedChips, 1.0),
            Step(Source.Fired(plainJoker.id, None), expectedChips, 5.0),
            Step(Source.Fired(greenJoker.id, None), expectedChips, 5.0 + expectedCounter.toDouble)
          )
        )
        res.jokers
    assertEquals(finalJokers.map(_.counter), Vector(0, 5, 0))

  test("joker order is non-commutative (+Mult before xMult vs xMult before +Mult)"):
    val input =
      ScoringInput(cards("5H 5C"), Vector.empty, handsRemaining = 4, discardsRemaining = 3)
    val addThenTimes = Scoring.play(input, Vector(plainJoker, duoJoker)) // 20 x ((2 + 4) * 2) = 240
    val timesThenAdd = Scoring.play(input, Vector(duoJoker, plainJoker)) // 20 x ((2 * 2) + 4) = 160
    assertEquals(addThenTimes.points, 240L)
    assertEquals(timesThenAdd.points, 160L)

  test("CardScored interleaves each scoring card with its jokers and ignores kickers"):
    // Pair of 5s (5H, 5C) with a Hearts kicker (KH): Lusty fires once on 5H, never on KH;
    // Fibonacci fires right after 5H (+8) and right after 5C (+8).
    val input = ScoringInput(
      cards("5H KH 5C"),
      Vector.empty,
      handsRemaining = 4,
      discardsRemaining = 3
    )
    val result = Scoring.play(input, Vector(lustyJoker, fibonacciJoker))
    assertEquals(result.points, 20L * 21L)
    assertEquals(
      result.trace,
      Vector(
        Step(Source.Base(PokerHand.Pair), 10, 2.0),
        Step(Source.Scored(Card(Rank.Five, Suit.Hearts)), 15, 2.0),
        Step(Source.Fired(lustyJoker.id, Some(Card(Rank.Five, Suit.Hearts))), 15, 5.0),
        Step(Source.Fired(fibonacciJoker.id, Some(Card(Rank.Five, Suit.Hearts))), 15, 13.0),
        Step(Source.Scored(Card(Rank.Five, Suit.Clubs)), 20, 13.0),
        Step(Source.Fired(fibonacciJoker.id, Some(Card(Rank.Five, Suit.Clubs))), 20, 21.0)
      )
    )

  test("CardHeld triggers Baron multiplicatively and Raised Fist on rightmost lowest rank"):
    // High Card 10S (5 + 10 = 15 Chips, Mult 1):
    // Held [2S, KC, 2H, KS, KD]: three Kings -> Baron x1.5^3;
    // rightmost lowest is 2H (idx 2, after KC -> 1.5 + 4 = 5.5, then KS -> 8.25, KD -> 12.375).
    val input = ScoringInput(
      cards("10S"),
      cards("2S KC 2H KS KD"),
      handsRemaining = 4,
      discardsRemaining = 1
    )
    val result = Scoring.play(input, Vector(baronJoker, raisedFistJoker, bannerJoker))
    // Chips: 5 + 10 + 30 = 45. Mult: 12.375. floor(45 * 12.375) = 556.
    assertEquals(result.points, 556L)
    val raisedCard = result.trace.collectFirst:
      case Step(Source.Fired(id, card), _, _) if id == raisedFistJoker.id => card
    assertEquals(raisedCard, Some(Some(Card(Rank.Two, Suit.Hearts))))

    val emptyHeld = Scoring.play(
      ScoringInput(cards("2S"), Vector.empty, handsRemaining = 4, discardsRemaining = 0),
      Vector(raisedFistJoker, bannerJoker)
    )
    assertEquals(emptyHeld.points, 7L)
    assertEquals(emptyHeld.trace.size, 2)

  test("EndOfHand conditions: Half Joker (<= 3 played) and Acrobat (last hand)"):
    val threeCards = Scoring.play(
      ScoringInput(cards("2S 5D 9C"), Vector.empty, handsRemaining = 1, discardsRemaining = 3),
      Vector(halfJoker, acrobatJoker)
    )
    assertEquals(threeCards.points, (5L + 9L) * (1L + 20L) * 3L)

    val fourCards = Scoring.play(
      ScoringInput(cards("2S 5D 9C KH"), Vector.empty, handsRemaining = 2, discardsRemaining = 3),
      Vector(halfJoker, acrobatJoker)
    )
    assertEquals(fourCards.points, (5L + 10L) * 1L)
    assertEquals(fourCards.trace.size, 2)

  test("multiple rules on one joker run in order and clamped no-op emits no step"):
    val multiRule = joker(
      "j_multi",
      Rule(Trigger.EndOfHand, Condition.Always, Effect.AddMult(Amount.Fixed(2))),
      Rule(Trigger.EndOfHand, Condition.Always, Effect.TimesMult(3.0))
    )
    val clampNoOp = joker(
      "j_drain",
      Rule(Trigger.EndOfHand, Condition.Always, Effect.AddChips(Amount.Fixed(-100))),
      Rule(Trigger.EndOfHand, Condition.Always, Effect.AddChips(Amount.Fixed(-5)))
    )
    val res1 = Scoring.play(
      ScoringInput(cards("2S"), Vector.empty, handsRemaining = 4, discardsRemaining = 3),
      Vector(multiRule)
    )
    // Mult: (1 + 2) * 3 = 9 (not 1 * 3 + 2 = 5)
    assertEquals(res1.points, 7L * 9L)

    val res2 = Scoring.play(
      ScoringInput(cards("2S"), Vector.empty, handsRemaining = 4, discardsRemaining = 3),
      Vector(clampNoOp)
    )
    assertEquals(res2.points, 0L)
    // Base + Scored(2S) + first drain (7 -> 0); second drain (-5 at 0) emits no extra Step.
    assertEquals(res2.trace.size, 3)

  test("play, discard, and Joker reject invalid budgets, cards, or negative counters"):
    val badBudget =
      ScoringInput(cards("2S"), Vector.empty, handsRemaining = 0, discardsRemaining = 0)
    intercept[IllegalArgumentException](Scoring.play(badBudget, Vector.empty))
    intercept[IllegalArgumentException](Scoring.discard(badBudget, Vector.empty))
    intercept[IllegalArgumentException](
      Scoring.play(badBudget.copy(handsRemaining = 1, discardsRemaining = -1), Vector.empty)
    )
    intercept[IllegalArgumentException](
      Scoring.discard(badBudget.copy(handsRemaining = 0, discardsRemaining = 1), Vector.empty)
    )
    intercept[IllegalArgumentException](
      Joker(JokerId("j_bad"), "Bad", Nil, counter = -1)
    )
    intercept[IllegalArgumentException](
      Scoring.discard(
        ScoringInput(Vector.empty, Vector.empty, handsRemaining = 2, discardsRemaining = 1),
        Vector.empty
      )
    )
    intercept[IllegalArgumentException](
      Scoring.discard(
        ScoringInput(cards("2S 2S"), Vector.empty, handsRemaining = 2, discardsRemaining = 1),
        Vector.empty
      )
    )
    intercept[IllegalArgumentException](
      Scoring.discard(
        ScoringInput(
          cards("2S 3S 4S 5S 6S 7S"),
          Vector.empty,
          handsRemaining = 2,
          discardsRemaining = 1
        ),
        Vector.empty
      )
    )
