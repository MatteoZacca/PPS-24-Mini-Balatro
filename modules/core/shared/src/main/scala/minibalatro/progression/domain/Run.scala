package minibalatro.progression.domain

import minibalatro.economy.domain.*
import minibalatro.encounter.domain.*
import minibalatro.scoring.domain.*
import minibalatro.shared.*

/** Explicit Run state machine phases. Active Blind and Shop sub-states live inside their phase
  * case.
  */
enum Phase:
  case InEncounter(encounter: Encounter)
  case InShop(shop: Shop[Joker], cashOut: CashOut)
  case Victory(score: Long, cashOut: CashOut)
  case GameOver(score: Long)

/** Every player action represented as a value (all indices are 0-based). */
enum Move:
  case NewRun(seed: Long)
  case Play(picks: List[Int])
  case Discard(picks: List[Int])
  case SwapJokers(a: Int, b: Int)
  case Buy(slot: Int)
  case Sell(joker: Int)
  case Reroll
  case LeaveShop

/** Refusal reasons owned by Progression. */
enum RunError:
  case NotNow
  case NoSuchJoker(index: Int)

/** Closed union of every domain refusal returned by [[Run.handle]]. */
type MoveError = EncounterError | ShopError | RunError

/** The single Aggregate Root of the game, holding all persistent Run state (8 Antes, 24 Blinds). */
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
  /** Applies a player [[Move]] according to the phase-by-move state machine, or returns a refusal
    * leaving the Run unchanged.
    */
  def handle(move: Move): Either[MoveError, Run] = ???

  /** Re-validates every domain invariant when loading a saved Run (FR-S07, FR-U12). */
  def isValid: Boolean = ???

/** Entry point of the Progression domain (Part 3). */
object Run:
  val antes: Int          = 8
  val startMoney: Dollars = Dollars(4)

  /** Starts a new Run at Ante 1 Small Blind with `$4`, no Jokers, and a deterministically shuffled
    * deck.
    */
  def start(seed: Long): Run = ???

  /** Computes the target score for `(ante, blind)` using the white-stake Balatro base chips and
    * Blind multipliers.
    */
  def targetChips(ante: Int, blind: BlindType): Long = ???
