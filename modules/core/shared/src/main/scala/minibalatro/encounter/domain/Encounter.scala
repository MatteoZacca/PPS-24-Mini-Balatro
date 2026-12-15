package minibalatro.encounter.domain

import minibalatro.scoring.domain.*
import minibalatro.shared.*

/** Refusal reasons for an invalid play or discard in an active Blind (FR-U03, FR-U05). */
enum EncounterError:
  case WrongCount(count: Int)
  case NoSuchCard(index: Int)
  case DuplicateCard(index: Int)
  case NoDiscardsRemaining

/** Outcome of a valid play in a Blind. */
enum Outcome:
  case Ongoing(encounter: Encounter)

  /** Returned value (no event bus): `handsRemaining` is counted after the play that cleared the
    * Blind.
    */
  case BlindCleared(roundScore: Long, handsRemaining: Int)
  case BlindFailed(roundScore: Long)

/** State of one active Blind with its three disjoint card zones (FR-S02). */
final case class Encounter(
    targetChips: Long,
    roundScore: Long,
    handsRemaining: Int,
    discardsRemaining: Int,
    drawPile: Vector[Card],
    heldHand: Vector[Card],
    discardPile: Vector[Card]
):
  /** Plays 1 to 5 selected hand indices in order, updating score, zones, and Joker counters. */
  def play(
      picks: List[Int],
      jokers: Vector[Joker]
  ): Either[EncounterError, (Outcome, ScoringResult)] = ???

  /** Discards 1 to 5 selected hand indices, refilling the hand and updating discard-reactive
    * Jokers.
    */
  def discard(
      picks: List[Int],
      jokers: Vector[Joker]
  ): Either[EncounterError, (Encounter, Vector[Joker])] = ???

  /** Re-validates all Blind invariants on a deserialised save (FR-S07, FR-U12). */
  def isValid: Boolean = ???

/** Entry point of the Encounter bounded context (Part 2). */
object Encounter:
  val handSize: Int = 8
  val maxPicks: Int = 5
  val hands: Int    = 4
  val discards: Int = 3

  /** Starts a fresh Blind with a deterministically shuffled 52-card deck and 8 dealt cards. */
  def start(targetChips: Long, rng: RngState): (Encounter, RngState) = ???
