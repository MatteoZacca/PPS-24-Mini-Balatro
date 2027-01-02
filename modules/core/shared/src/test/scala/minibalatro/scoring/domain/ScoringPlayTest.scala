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
  import Amount.*, Condition.*, Effect.*, PokerHand.*, Trigger.*

  private val containsPair = Set(Pair, TwoPair, ThreeOfAKind, FullHouse, FourOfAKind)
  private val fibRanks     = Set(Rank.Ace, Rank.Two, Rank.Three, Rank.Five, Rank.Eight)

  private def joker(id: String, rules: Rule*): Joker = Joker(JokerId(id), id, rules.toList)

  private def runPlay(
      played: String,
      jokers: Vector[Joker] = Vector.empty,
      held: String = "",
      hands: Int = 4,
      discards: Int = 3
  ): ScoringResult =
    Scoring.play(ScoringInput(cards(played), cards(held), hands, discards), jokers)

  private def runDiscard(
      discarded: String,
      jokers: Vector[Joker],
      held: String = "",
      hands: Int = 3,
      discards: Int = 3
  ): Vector[Joker] =
    Scoring.discard(ScoringInput(cards(discarded), cards(held), hands, discards), jokers)

  private def base(h: PokerHand) = Step(Source.Base(h), h.baseChips, h.baseMult.toDouble)
  private def scored(c: String, ch: Int, m: Double) = Step(Source.Scored(cards(c).head), ch, m)
  private def fired(j: Joker, ch: Int, m: Double, c: String = "") =
    Step(Source.Fired(j.id, cards(c).headOption), ch, m)

  private val plain = joker("j_joker", Rule(EndOfHand, Always, AddMult(Fixed(4))))
  private val jolly = joker("j_jolly", Rule(EndOfHand, HandIn(containsPair), AddMult(Fixed(8))))
  private val duo   = joker("j_duo", Rule(EndOfHand, HandIn(containsPair), TimesMult(2.0)))
  private val lusty = joker("j_lusty", Rule(CardScored, CardSuit(Suit.Hearts), AddMult(Fixed(3))))
  private val fibonacci =
    joker("j_fibonacci", Rule(CardScored, CardRankIn(fibRanks), AddMult(Fixed(8))))
  private val baron = joker("j_baron", Rule(CardHeld, CardRankIn(Set(Rank.King)), TimesMult(1.5)))
  private val raisedFist =
    joker("j_raised_fist", Rule(CardHeld, LowestHeldCard, AddMult(CardChipsTimes(2))))
  private val banner  = joker("j_banner", Rule(EndOfHand, Always, AddChips(PerDiscard(30))))
  private val acrobat = joker("j_acrobat", Rule(EndOfHand, LastHand, TimesMult(3.0)))
  private val half    = joker("j_half", Rule(EndOfHand, MaxPlayedCards(3), AddMult(Fixed(20))))
  private val green   = joker(
    "j_green",
    Rule(HandPlayed, Always, CounterAdd(1)),
    Rule(CardsDiscarded, Always, CounterAdd(-1)),
    Rule(EndOfHand, Always, AddMult(Counter))
  )

  test("Rank.chips matches FR-S02 for all thirteen ranks"):
    assertEquals(Rank.values.map(_.chips).toList, List(2, 3, 4, 5, 6, 7, 8, 9, 10, 10, 10, 10, 11))

  test("Step.total floors fractional products and clamps negatives to zero"):
    val cases = List((15, 1.5, 22L), (45, 3.375, 151L), (16, 5.0625, 81L), (-5, 2.0, 0L))
    for (chips, mult, expected) <- cases do
      assertEquals(Step(Source.Base(HighCard), chips, mult).total, expected)

  test("Joker.hasCounter detects rules that read or modify counter"):
    val chipCounter = joker("j_chip_cnt", Rule(EndOfHand, Always, AddChips(Counter)))
    assert(green.hasCounter && chipCounter.hasCounter && !plain.hasCounter && !duo.hasCounter)

  test("Rule forbids phase-incompatible conditions, amounts, and effects at compile time"):
    assert(typeChecks("Rule(EndOfHand, Always, AddMult(Fixed(1)))"))
    assert(typeChecks("Rule(CardsDiscarded, Always, CounterAdd(-1))"))
    assert(!typeChecks("Rule(EndOfHand, CardSuit(Suit.Hearts), AddMult(Fixed(1)))"))
    assert(!typeChecks("Rule(CardScored, LowestHeldCard, AddMult(Fixed(1)))"))
    assert(!typeChecks("Rule(EndOfHand, Always, AddMult(CardChipsTimes(2)))"))
    assert(!typeChecks("Rule(CardsDiscarded, Always, AddMult(Fixed(1)))"))
    assert(!typeChecks("Rule(CardsDiscarded, LastHand, CounterAdd(-1))"))

  test("base play without jokers excludes kickers and matches trace.last.total"):
    val res = runPlay("7D 9C 7S 2H KH", held = "AS")
    assertEquals(res.points, 48L)
    assertEquals(res.points, res.trace.last.total)
    assertEquals(res.trace, Vector(base(Pair), scored("7D", 17, 2), scored("7S", 24, 2)))

  test("shared worked example: moves 1, 2, 2-bis, 3 and second blind moves 7..10"):
    val move1 = runPlay("5H 5C", Vector(plain, green), held = "KC KS QS 10D QC JH")
    assertEquals(move1.points, 140L)
    assertEquals(move1.jokers.map(_.counter), Vector(0, 1))
    assertEquals(
      move1.trace,
      Vector(
        base(Pair),
        fired(green, 10, 2),
        scored("5H", 15, 2),
        scored("5C", 20, 2),
        fired(plain, 20, 6),
        fired(green, 20, 7)
      )
    )

    val afterMove2 = runDiscard("10D JH", move1.jokers, held = "KC KS QS QC 6C 6D")
    assertEquals(afterMove2.map(_.counter), Vector(0, 0))
    assertEquals(afterMove2.head, plain)
    val afterExtra = runDiscard("6C", afterMove2, held = "KC KS QS QC 6D", discards = 2)
    assertEquals(afterExtra.map(_.counter), Vector(0, 0))

    val move3 = runPlay("KC KS QS 6C QC", afterMove2, held = "6D 4S 9H", hands = 3, discards = 2)
    assertEquals(move3.points, 420L)
    assertEquals(move3.jokers.map(_.counter), Vector(0, 1))
    assertEquals(
      move3.trace,
      Vector(
        base(TwoPair),
        fired(green, 20, 2),
        scored("KC", 30, 2),
        scored("KS", 40, 2),
        scored("QS", 50, 2),
        scored("QC", 60, 2),
        fired(plain, 60, 6),
        fired(green, 60, 7)
      )
    )

    val secondBlind = List(
      ("2C", "JD 4D JC AC 3H 6H 8D", 4, 49L, 7, 2),
      ("3H", "JD 4D JC AC 6H 8D 9S", 3, 64L, 8, 3),
      ("4D", "JD JC AC 6H 8D 9S 5D", 2, 81L, 9, 4),
      ("6H", "JD JC AC 8D 9S 5D QH", 1, 110L, 11, 5)
    )
    val finalJokers = secondBlind.foldLeft(move3.jokers :+ jolly):
      case (jokers, (played, held, handsLeft, expectedPts, expectedChips, expectedCnt)) =>
        val res = runPlay(played, jokers, held = held, hands = handsLeft)
        assertEquals(res.points, expectedPts)
        assertEquals(res.jokers.map(_.counter), Vector(0, expectedCnt, 0))
        assertEquals(
          res.trace,
          Vector(
            base(HighCard),
            fired(green, 5, 1),
            scored(played, expectedChips, 1),
            fired(plain, expectedChips, 5),
            fired(green, expectedChips, 5.0 + expectedCnt)
          )
        )
        res.jokers
    assertEquals(finalJokers.map(_.counter), Vector(0, 5, 0))

  test("joker order is non-commutative (+Mult before xMult vs xMult before +Mult)"):
    assertEquals(runPlay("5H 5C", Vector(plain, duo)).points, 240L) // 20 x ((2 + 4) * 2)
    assertEquals(runPlay("5H 5C", Vector(duo, plain)).points, 160L) // 20 x ((2 * 2) + 4)

  test("CardScored interleaves each scoring card with its jokers and ignores kickers"):
    val res = runPlay("5H KH 5C", Vector(lusty, fibonacci))
    assertEquals(res.points, 420L)
    assertEquals(
      res.trace,
      Vector(
        base(Pair),
        scored("5H", 15, 2),
        fired(lusty, 15, 5, "5H"),
        fired(fibonacci, 15, 13, "5H"),
        scored("5C", 20, 13),
        fired(fibonacci, 20, 21, "5C")
      )
    )

  test("CardHeld triggers Baron multiplicatively and Raised Fist on rightmost lowest rank"):
    // Held [2S, KC, 2H, KS, KD]: KC x1.5, 2H +4 -> 5.5, KS -> 8.25, KD -> 12.375; Chips = 45.
    val res =
      runPlay("10S", Vector(baron, raisedFist, banner), held = "2S KC 2H KS KD", discards = 1)
    assertEquals(res.points, 556L)
    val raisedCard = res.trace.collectFirst:
      case Step(Source.Fired(id, card), _, _) if id == raisedFist.id => card
    assertEquals(raisedCard, Some(Some(Card(Rank.Two, Suit.Hearts))))

    val emptyHeld = runPlay("2S", Vector(raisedFist, banner), discards = 0)
    assertEquals((emptyHeld.points, emptyHeld.trace.size), (7L, 2))

  test("EndOfHand conditions: Half Joker (<= 3 played) and Acrobat (last hand)"):
    assertEquals(runPlay("2S 5D 9C", Vector(half, acrobat), hands = 1).points, 882L)
    val fourCards = runPlay("2S 5D 9C KH", Vector(half, acrobat), hands = 2)
    assertEquals((fourCards.points, fourCards.trace.size), (15L, 2))

  test("multiple rules on one joker run in order and clamped no-op emits no step"):
    val multi = joker(
      "j_multi",
      Rule(EndOfHand, Always, AddMult(Fixed(2))),
      Rule(EndOfHand, Always, TimesMult(3.0))
    )
    val drain = joker(
      "j_drain",
      Rule(EndOfHand, Always, AddChips(Fixed(-100))),
      Rule(EndOfHand, Always, AddChips(Fixed(-5)))
    )
    assertEquals(runPlay("2S", Vector(multi)).points, 63L) // 7 x ((1 + 2) * 3)
    val drained = runPlay("2S", Vector(drain))
    assertEquals((drained.points, drained.trace.size), (0L, 3))

  test("play, discard, and Joker reject invalid budgets, cards, or negative counters"):
    val invalidCalls: List[() => Any] = List(
      () => runPlay("2S", hands = 0, discards = 0),
      () => runPlay("2S", hands = 1, discards = -1),
      () => runDiscard("2S", Vector.empty, hands = 0, discards = 0),
      () => runDiscard("2S", Vector.empty, hands = 0, discards = 1),
      () => runDiscard("", Vector.empty, hands = 2, discards = 1),
      () => runDiscard("2S 2S", Vector.empty, hands = 2, discards = 1),
      () => runDiscard("2S 3S 4S 5S 6S 7S", Vector.empty, hands = 2, discards = 1),
      () => Joker(JokerId("j_bad"), "Bad", Nil, counter = -1)
    )
    for call <- invalidCalls do intercept[IllegalArgumentException](call())
