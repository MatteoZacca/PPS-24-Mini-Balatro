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
