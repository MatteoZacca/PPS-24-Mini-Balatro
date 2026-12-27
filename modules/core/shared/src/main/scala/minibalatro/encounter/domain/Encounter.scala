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

  def isValid: Boolean =
    val allCards = drawPile ++ heldHand ++ discardPile
    targetChips > 0L &&
    roundScore >= 0L &&
    handsRemaining >= 0 && handsRemaining <= Encounter.hands &&
    discardsRemaining >= 0 && discardsRemaining <= Encounter.discards &&
    heldHand.size <= Encounter.handSize &&
    allCards.size == Encounter.standardDeck.size &&
    allCards.toSet == Encounter.standardDeckSet

object Encounter:
  val handSize: Int = 8
  val maxPicks: Int = 5
  val hands: Int    = 4
  val discards: Int = 3

  /** Immutable 52-card standard deck (4 suits × 13 ranks). */
  val standardDeck: Vector[Card] =
    for
      suit <- Suit.values.toVector
      rank <- Rank.values
    yield Card(rank, suit)

  private val standardDeckSet: Set[Card] = standardDeck.toSet

  /** Creates a fresh Blind by shuffling the 52-card deck with `rng` and dealing 8 cards. */
  def start(targetChips: Long, rng: RngState): (Encounter, RngState) =
    require(targetChips > 0L, s"targetChips must be positive, got $targetChips")
    val (shuffled, nextRng)  = rng.shuffle(standardDeck)
    val (heldHand, drawPile) = shuffled.splitAt(handSize)
    val encounter            = Encounter(
      targetChips = targetChips,
      roundScore = 0L,
      handsRemaining = hands,
      discardsRemaining = discards,
      drawPile = drawPile,
      heldHand = heldHand,
      discardPile = Vector.empty
    )
    (encounter, nextRng)
