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

package minibalatro.scoring.presentation

import minibalatro.scoring.CardSyntax
import minibalatro.scoring.domain.*
import minibalatro.shared.*

class ScoringViewTest extends munit.FunSuite, CardSyntax:
  test("card formats index, rank, suit and base chips"):
    assertEquals(ScoringView.card(Card(Rank.Seven, Suit.Diamonds), 0), "[0] 7D (+7)")
    assertEquals(ScoringView.card(Card(Rank.Ten, Suit.Clubs), 3), "[3] 10C (+10)")
    assertEquals(ScoringView.card(Card(Rank.King, Suit.Hearts), 5), "[5] KH (+10)")
    assertEquals(ScoringView.card(Card(Rank.Ace, Suit.Spades), 7), "[7] AS (+11)")

  test("trace returns Nil when empty"):
    assertEquals(ScoringView.trace(Vector.empty), Nil)

  test("trace formats exact multipliers without contradicting Total on JVM and JS"):
    val steps = Vector(
      Step(Source.Base(PokerHand.HighCard), 5, 1.0),
      Step(Source.Scored(Card(Rank.Ten, Suit.Spades)), 15, 1.0),
      Step(Source.Fired(JokerId("j_unknown_card"), Some(Card(Rank.King, Suit.Spades))), 15, 1.5),
      Step(Source.Fired(JokerId("j_unknown_card"), Some(Card(Rank.King, Suit.Clubs))), 15, 2.25),
      Step(Source.Fired(JokerId("j_unknown_card"), Some(Card(Rank.King, Suit.Hearts))), 15, 3.375),
      Step(Source.Fired(JokerId("j_unknown_banner"), None), 45, 3.375)
    )
    assertEquals(
      ScoringView.trace(steps),
      List(
        "High Card: 5 x 1",
        "10S (+10 Chips): 15 x 1",
        "j_unknown_card (KS): 15 x 1.5",
        "j_unknown_card (KC): 15 x 2.25",
        "j_unknown_card (KH): 15 x 3.375",
        "j_unknown_banner: 45 x 3.375",
        "Total: 151"
      )
    )

  test("trace formats 4-King Baron (5.0625) and zero Mult consistently"):
    val fourKings = Vector(
      Step(Source.Base(PokerHand.HighCard), 16, 5.0625)
    )
    assertEquals(
      ScoringView.trace(fourKings),
      List("High Card: 16 x 5.0625", "Total: 81")
    )
    val zeroMult = Vector(
      Step(Source.Base(PokerHand.HighCard), 10, 0.0)
    )
    assertEquals(
      ScoringView.trace(zeroMult),
      List("High Card: 10 x 0", "Total: 0")
    )

  test("trace formats real Scoring.play output for Move 3 (8 steps + Total: 420)"):
    // Step conserva solo JokerId: ScoringView risolve il nome tramite Jokers.name(id),
    // ripiegando su id.value per Joker fuori dal catalogo Jokers.all.
    val plusFour = Joker(
      JokerId("j_unknown_plus4"),
      "Ignored label outside catalog",
      List(Rule(Trigger.EndOfHand, Condition.Always, Effect.AddMult(Amount.Fixed(4))))
    )
    val green = Joker(
      JokerId("j_unknown_green"),
      "Ignored label outside catalog",
      List(
        Rule(Trigger.HandPlayed, Condition.Always, Effect.CounterAdd(1)),
        Rule(Trigger.EndOfHand, Condition.Always, Effect.AddMult(Amount.Counter))
      )
    )
    val result = Scoring.play(
      ScoringInput(
        cards("KC KS QS 6C QC"),
        cards("6D 4S 9H"),
        handsRemaining = 3,
        discardsRemaining = 2
      ),
      Vector(plusFour, green)
    )
    assertEquals(
      ScoringView.trace(result.trace),
      List(
        "Two Pair: 20 x 2",
        "j_unknown_green: 20 x 2",
        "KC (+10 Chips): 30 x 2",
        "KS (+10 Chips): 40 x 2",
        "QS (+10 Chips): 50 x 2",
        "QC (+10 Chips): 60 x 2",
        "j_unknown_plus4: 60 x 6",
        "j_unknown_green: 60 x 7",
        "Total: 420"
      )
    )
