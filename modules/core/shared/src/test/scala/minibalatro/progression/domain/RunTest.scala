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

package minibalatro.progression.domain

import minibalatro.encounter.domain.Encounter
import minibalatro.shared.BlindType
import minibalatro.shared.Card
import minibalatro.shared.Dollars
import minibalatro.shared.Rank
import minibalatro.shared.RngState
import minibalatro.shared.Suit

class RunTest extends munit.FunSuite {

  private val testDeck: Vector[Card] =
    (for
      suit <- Suit.values
      rank <- Rank.values
    yield Card(rank, suit)).toVector

  private def stubEncounter(
      target: Long,
      rng: RngState
  ): (Encounter, RngState) =
    val encounter = Encounter(
      targetChips = target,
      roundScore = 0L,
      handsRemaining = Encounter.hands,
      discardsRemaining = Encounter.discards,
      drawPile = testDeck.drop(Encounter.handSize),
      heldHand = testDeck.take(Encounter.handSize),
      discardPile = Vector.empty
    )

    val (_, nextRng) = rng.nextInt(52)

    (encounter, nextRng)

  private def startTestRun(seed: Long): Run =
    Run.startWith(seed)(stubEncounter)

  private val targets = Vector(
    (1, 300L, 450L, 600L),
    (2, 800L, 1200L, 1600L),
    (3, 2000L, 3000L, 4000L),
    (4, 5000L, 7500L, 10000L),
    (5, 11000L, 16500L, 22000L),
    (6, 20000L, 30000L, 40000L),
    (7, 35000L, 52500L, 70000L),
    (8, 50000L, 75000L, 100000L)
  )

  targets.foreach { case (ante, small, big, boss) =>

    test(s"Small Blind target at Ante $ante"):
      assertEquals(
        Run.targetChips(ante, BlindType.Small),
        small
      )

    test(s"Big Blind target at Ante $ante"):
      assertEquals(
        Run.targetChips(ante, BlindType.Big),
        big
      )

    test(s"Boss Blind target at Ante $ante"):
      assertEquals(
        Run.targetChips(ante, BlindType.Boss),
        boss
      )
  }

  test("targetChips rejects an Ante below the minimum"):
    intercept[IllegalArgumentException]:
      Run.targetChips(0, BlindType.Small)

  test("targetChips rejects an Ante above the maximum"):
    intercept[IllegalArgumentException]:
      Run.targetChips(9, BlindType.Small)

  test("Run.startWith preserves the provided seed"):
    val run = startTestRun(42L)

    assertEquals(run.seed, 42L)

  test("Run.startWith begins at Ante 1"):
    val run = startTestRun(42L)

    assertEquals(run.ante, 1)

  test("Run.startWith begins with Small Blind"):
    val run = startTestRun(42L)

    assertEquals(run.blind, BlindType.Small)

  test("Run.startWith initializes bankroll to 4 Dollars"):
    val run = startTestRun(42L)

    assertEquals(run.bankroll, Dollars(4))

  test("Run.startWith initializes an empty Joker inventory"):
    val run = startTestRun(42L)

    assert(run.jokers.isEmpty)

  test("Run.startWith initializes an empty scoring trace"):
    val run = startTestRun(42L)

    assert(run.trace.isEmpty)

  test("Run.startWith begins an encounter with a target of 300 chips"):
    val run = startTestRun(42L)

    run.phase match
      case Phase.InEncounter(encounter) =>
        assertEquals(encounter.targetChips, 300L)
      case unexpectedPhase =>
        fail(s"Expected InEncounter, got $unexpectedPhase")

  test("Run.startWith preserves the initial hand returned by Encounter"):
    val run = startTestRun(42L)

    run.phase match
      case Phase.InEncounter(encounter) =>
        assertEquals(encounter.heldHand, testDeck.take(8))
      case unexpectedPhase =>
        fail(s"Expected InEncounter, got $unexpectedPhase")

  test("Run.startWith produces identical runs for the same seed"):
    val run1 = startTestRun(123L)
    val run2 = startTestRun(123L)

    assertEquals(run1, run2)

  test("Run.startWith preserves the updated RNG state"):
    val seed             = 42L
    val (_, expectedRng) = RngState(seed).nextInt(52)

    val run = startTestRun(seed)

    assertEquals(run.rng, expectedRng)

}
