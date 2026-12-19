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

package minibalatro.encounter.domain

import minibalatro.scoring.domain.*
import minibalatro.shared.*

enum EncounterError:
  case WrongCount(count: Int)
  case NoSuchCard(index: Int)
  case DuplicateCard(index: Int)
  case NoDiscardsRemaining

enum Outcome:
  case Ongoing(encounter: Encounter)
  // handsRemaining is counted after the play that cleared the Blind.
  case BlindCleared(roundScore: Long, handsRemaining: Int)
  case BlindFailed(roundScore: Long)

final case class Encounter(
    targetChips: Long,
    roundScore: Long,
    handsRemaining: Int,
    discardsRemaining: Int,
    drawPile: Vector[Card],
    heldHand: Vector[Card],
    discardPile: Vector[Card]
):
  def play(
      picks: List[Int],
      jokers: Vector[Joker]
  ): Either[EncounterError, (Outcome, ScoringResult)] = ???
  def discard(
      picks: List[Int],
      jokers: Vector[Joker]
  ): Either[EncounterError, (Encounter, Vector[Joker])] = ???
  def isValid: Boolean                                  = ???

object Encounter:
  val handSize: Int = 8
  val maxPicks: Int = 5
  val hands: Int    = 4
  val discards: Int = 3

  def start(targetChips: Long, rng: RngState): (Encounter, RngState) = ???
