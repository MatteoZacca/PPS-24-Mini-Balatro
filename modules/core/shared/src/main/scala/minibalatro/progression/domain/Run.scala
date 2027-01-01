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

import minibalatro.economy.domain.*
import minibalatro.encounter.domain.*
import minibalatro.scoring.domain.*
import minibalatro.shared.*

enum Phase:
  case InEncounter(encounter: Encounter)
  case InShop(shop: Shop[Joker], cashOut: CashOut)
  case Victory(score: Long, cashOut: CashOut)
  case GameOver(score: Long)

enum Move:
  case NewRun(seed: Long)
  case Play(picks: List[Int])
  case Discard(picks: List[Int])
  case SwapJokers(a: Int, b: Int)
  case Buy(slot: Int)
  case Sell(joker: Int)
  case Reroll
  case LeaveShop

enum RunError:
  case NotNow
  case NoSuchJoker(index: Int)

type MoveError = EncounterError | ShopError | RunError

final case class Run(
    seed: Long,
    rng: RngState,
    ante: Int,
    blind: BlindType,
    bankroll: Dollars,
    jokers: Vector[Joker],
    phase: Phase,
    trace: Vector[Step]
):
  /** Applies a move according to the current run phase.
    *
    * @param move
    *   the action requested by the player
    * @return
    *   the updated run or a domain error if the move is rejected
    */
  def handle(move: Move): Either[MoveError, Run] =
    (phase, move) match
      case (_, Move.NewRun(newSeed)) =>
        Right(Run.start(newSeed))

      case (Phase.InEncounter(_), Move.Play(_)) =>
        ???

      case (Phase.InEncounter(encounter), Move.Discard(picks)) =>
        discardWith(picks)(encounter.discard)

      case (Phase.InEncounter(_), Move.SwapJokers(a, b)) =>
        swapJokers(a, b)

      case (Phase.InShop(_, _), Move.SwapJokers(a, b)) =>
        swapJokers(a, b)

      case (Phase.InShop(_, _), Move.Buy(_)) =>
        ???

      case (Phase.InShop(_, _), Move.Sell(_)) =>
        ???

      case (Phase.InShop(_, _), Move.Reroll) =>
        ???

      case (Phase.InShop(_, _), Move.LeaveShop) =>
        ???

      case _ =>
        Left(RunError.NotNow)

  /** Swaps two owned Jokers while preserving the original run. */
  private def swapJokers(a: Int, b: Int): Either[RunError, Run] =
    for
      first  <- jokers.lift(a).toRight(RunError.NoSuchJoker(a))
      second <- jokers.lift(b).toRight(RunError.NoSuchJoker(b))
    yield copy(
      jokers = jokers.updated(a, second).updated(b, first)
    )

  /** Applies a discard using the supplied encounter operation.
    *
    * @param picks
    *   the positions of the cards selected for discard
    * @param discard
    *   the operation responsible for processing the discard
    * @return
    *   the updated run or an encounter error
    */
  private[domain] def discardWith(picks: List[Int])(
      discard: (List[Int], Vector[Joker]) => Either[EncounterError, (Encounter, Vector[Joker])]
  ): Either[EncounterError, Run] =
    discard(picks, jokers).map { case (updatedEncounter, updatedJokers) =>
      copy(
        phase = Phase.InEncounter(updatedEncounter),
        jokers = updatedJokers
      )
    }

  def isValid: Boolean = ???

object Run:
  val antes: Int          = 8
  val startMoney: Dollars = Dollars(4)

  private val anteBases: Vector[Long] =
    Vector(
      300L, 800L, 2000L, 5000L, 11000L, 20000L, 35000L, 50000L
    )

  /** Starts a new run using the provided seed.
    *
    * @param seed
    *   the seed used to initialize the random number generator
    * @return
    *   a newly initialized run
    */
  def start(seed: Long): Run =
    startWith(seed)(Encounter.start)

  /** Initializes a run using the supplied encounter factory.
    *
    * @param seed
    *   the initial run seed
    * @param createEncounter
    *   the function responsible for creating the initial encounter
    * @return
    *   a newly initialized run
    */
  private[domain] def startWith(seed: Long)(
      createEncounter: (Long, RngState) => (Encounter, RngState)
  ): Run =
    val initialAnte  = 1
    val initialBlind = BlindType.Small
    val initialRng   = RngState(seed)

    val (encounter, nextRng) =
      createEncounter(
        targetChips(initialAnte, initialBlind),
        initialRng
      )

    Run(
      seed = seed,
      rng = nextRng,
      ante = initialAnte,
      blind = initialBlind,
      bankroll = startMoney,
      jokers = Vector.empty,
      phase = Phase.InEncounter(encounter),
      trace = Vector.empty
    )

  /** Computes the target score for the given Ante and Blind.
    *
    * @param ante
    *   the current Ante, between 1 and 8
    * @param blind
    *   the type of Blind
    * @return
    *   the score required to clear the Blind
    * @throws IllegalArgumentException
    *   if the Ante is outside the supported range
    */
  def targetChips(ante: Int, blind: BlindType): Long = {
    require(ante >= 1 && ante <= antes, s"Ante must be between 1 and $antes")

    val base = anteBases(ante - 1)

    blind match
      case BlindType.Small => base
      case BlindType.Big   => base * 3L / 2L
      case BlindType.Boss  => base * 2L
  }
