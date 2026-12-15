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
  def handle(move: Move): Either[MoveError, Run] = ???
  def isValid: Boolean                           = ???

object Run:
  val antes: Int          = 8
  val startMoney: Dollars = Dollars(4)

  def start(seed: Long): Run                         = ???
  def targetChips(ante: Int, blind: BlindType): Long = ???
