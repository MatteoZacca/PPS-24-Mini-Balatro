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

import minibalatro.economy.domain.CashOut
import minibalatro.economy.domain.Shop
import minibalatro.encounter.domain.Encounter
import minibalatro.encounter.domain.EncounterError
import minibalatro.scoring.domain.Joker
import minibalatro.shared.BlindType
import minibalatro.shared.Card
import minibalatro.shared.Dollars
import minibalatro.shared.JokerId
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

  private val firstJoker: Joker =
    Joker(JokerId("j_joker"), "Joker", List.empty)

  private val secondJoker: Joker =
    Joker(JokerId("j_jolly"), "Jolly Joker", List.empty)

  private def runWithJokers: Run =
    startTestRun(42L).copy(
      jokers = Vector(firstJoker, secondJoker)
    )
  private def shopRun: Run =
    val cashOut = CashOut(
      blindReward = Dollars(3),
      unusedHandsBonus = Dollars(2),
      interestBonus = Dollars(0)
    )

    val shop = Shop[Joker](
      offers = Vector(None, None),
      rerollCost = Dollars(5)
    )

    runWithJokers.copy(
      phase = Phase.InShop(shop, cashOut)
    )

  private def victoryRun: Run =
    val cashOut = CashOut(
      blindReward = Dollars(5),
      unusedHandsBonus = Dollars(0),
      interestBonus = Dollars(0)
    )

    startTestRun(42L).copy(
      ante = Run.antes,
      blind = BlindType.Boss,
      bankroll = Dollars(9),
      phase = Phase.Victory(100000L, cashOut)
    )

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

  private val shopMoves: Vector[Move] = Vector(
    Move.Buy(0),
    Move.Sell(0),
    Move.Reroll,
    Move.LeaveShop
  )

  shopMoves.foreach { move =>
    test(s"Run.handle rejects $move during an encounter"):
      val run = startTestRun(42L)

      val result = run.handle(move)

      assertEquals(result, Left(RunError.NotNow))
  }

  private val gameplayMoves: Vector[Move] = Vector(
    Move.Play(List(0)),
    Move.Discard(List(0)),
    Move.SwapJokers(0, 1)
  )

  private val nonRestartMoves: Vector[Move] =
    gameplayMoves ++ shopMoves

  nonRestartMoves.foreach { move =>
    test(s"Run.handle rejects $move after GameOver"):
      val run = startTestRun(42L).copy(
        phase = Phase.GameOver(200L)
      )

      val result = run.handle(move)

      assertEquals(result, Left(RunError.NotNow))
  }

  test("Run.handle rejects a swap when no Jokers are owned"):
    val run = startTestRun(42L)

    val result = run.handle(Move.SwapJokers(0, 1))

    assertEquals(result, Left(RunError.NoSuchJoker(0)))

  test("Run.handle swaps two owned Jokers during an encounter"):
    val run = runWithJokers

    val result = run.handle(Move.SwapJokers(0, 1))

    val expected = run.copy(
      jokers = Vector(secondJoker, firstJoker)
    )

    assertEquals(result, Right(expected))

  nonRestartMoves.foreach { move =>
    test(s"Run.handle rejects $move after Victory"):
      val run = victoryRun

      val result = run.handle(move)

      assertEquals(result, Left(RunError.NotNow))
  }

  private val encounterOnlyMoves: Vector[Move] = Vector(
    Move.Play(List(0)),
    Move.Discard(List(0))
  )

  encounterOnlyMoves.foreach { move =>
    test(s"Run.handle rejects $move during a shop visit"):
      val run = shopRun

      val result = run.handle(move)

      assertEquals(result, Left(RunError.NotNow))
  }

  test("Run.handle swaps two owned Jokers during a shop visit"):
    val run = shopRun

    val result = run.handle(Move.SwapJokers(0, 1))

    val expected = run.copy(
      jokers = Vector(secondJoker, firstJoker)
    )

    assertEquals(result, Right(expected))

  test("Run.handle rejects a negative first joker index"):
    val run = runWithJokers

    val result = run.handle(Move.SwapJokers(-1, 0))

    assertEquals(result, Left(RunError.NoSuchJoker(-1)))

  test("Run.handle rejects an out-of-range second joker index"):
    val run = runWithJokers

    val result = run.handle(Move.SwapJokers(0, 2))

    assertEquals(result, Left(RunError.NoSuchJoker(2)))

  test("Run.handle preserves the run when swapping the same Joker index"):
    val run = runWithJokers

    val result = run.handle(Move.SwapJokers(0, 0))

    assertEquals(result, Right(run))

  test("Run.discardWith updates the current encounter after a valid discard"):
    val run = runWithJokers

    val updatedEncounter = Encounter(
      targetChips = 300L,
      roundScore = 0L,
      handsRemaining = 4,
      discardsRemaining = 2,
      drawPile = testDeck.drop(9),
      heldHand = testDeck.slice(1, 9),
      discardPile = testDeck.take(1)
    )

    val result = run.discardWith(List(0)) { (_, jokers) =>
      Right((updatedEncounter, jokers))
    }

    val expected = run.copy(
      phase = Phase.InEncounter(updatedEncounter)
    )

    assertEquals(result, Right(expected))

  test("Run.discardWith propagates encounter errors"):
    val run = runWithJokers

    val error = EncounterError.NoDiscardsRemaining

    val result = run.discardWith(List(0)) { (_, _) =>
      Left(error)
    }

    assertEquals(result, Left(error))

  test("Run.discardWith forwards selected positions and owned Jokers"):
    val run   = runWithJokers
    val picks = List(0, 2, 4)

    val result = run.discardWith(picks) { (receivedPicks, receivedJokers) =>
      assertEquals(receivedPicks, picks)
      assertEquals(receivedJokers, run.jokers)
      Left(EncounterError.NoDiscardsRemaining)
    }

    assertEquals(result, Left(EncounterError.NoDiscardsRemaining))

  test("Run.discardWith preserves the updated Jokers returned by Encounter"):
    val greenJoker = Joker(
      JokerId("j_green"),
      "Green Joker",
      List.empty,
      counter = 2
    )

    val run = startTestRun(42L).copy(
      jokers = Vector(greenJoker)
    )

    val updatedJokers = Vector(greenJoker.copy(counter = 1))

    val (encounter, _) = stubEncounter(300L, RngState(42L))

    val result = run.discardWith(List(0)) { (_, _) =>
      Right((encounter, updatedJokers))
    }

    assertEquals(result.map(_.jokers), Right(updatedJokers))
}
