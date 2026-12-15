package minibalatro.scoring.domain

import minibalatro.shared.*

/** The ten standard poker hand categories in ascending strength (FR-S03). */
enum PokerHand:
  case HighCard, Pair, TwoPair, ThreeOfAKind, Straight, Flush, FullHouse, FourOfAKind,
    StraightFlush, RoyalFlush

/** Context data passed by Encounter to Scoring for a play or a discard.
  *
  * Budgets (`handsRemaining`, `discardsRemaining`) reflect the Blind state immediately before the
  * move.
  */
final case class ScoringInput(
    playedCards: Vector[Card],
    heldCards: Vector[Card],
    handsRemaining: Int,
    discardsRemaining: Int
)

/** When a Joker rule can fire during a play or discard. Concrete trigger cases belong to Scoring.
  */
trait Trigger

/** Predicate deciding whether a Joker rule fires. Concrete condition cases belong to Scoring. */
trait Condition

/** Quantity produced by a scoring effect: a fixed number, a state-based amount (Banner, Raised
  * Fist), or the Joker's own counter (Green Joker).
  */
enum Amount:
  case Fixed(value: Int)
  case PerDiscard(each: Int)
  case CardChipsTimes(factor: Int)
  case Counter

/** Declarative rule effects interpreted by Scoring (constructed via Part 1's internal Scala 3 Joker
  * DSL).
  */
enum Effect:
  case AddChips(amount: Amount)
  case AddMult(amount: Amount)
  case TimesMult(factor: Double)
  case CounterAdd(delta: Int)

/** Single declarative rule attached to a Joker. */
final case class Rule(on: Trigger, when: Condition, effect: Effect)

/** A Joker instance with its stable ID, display name, declarative rules, and stateful counter
  * (FR-S05).
  */
final case class Joker(id: JokerId, name: String, rules: List[Rule], counter: Int = 0):
  /** True when this Joker maintains a visible counter (such as Green Joker). */
  def hasCounter: Boolean = ???

/** Cause of a single step in the scoring trace (FR-U04). */
enum Source:
  case Base(hand: PokerHand)
  case Scored(card: Card)
  case Fired(joker: JokerId, card: Option[Card])

/** One line of the scoring trace showing the cause and the running Chips and Mult immediately after
  * it.
  */
final case class Step(source: Source, chips: Int, mult: Double):
  /** Hand score at this step: `floor(max(0, chips) * max(0, mult))`. */
  def total: Long = ???

/** Result of scoring a play: final points, ordered trace steps, and Jokers with updated counters.
  */
final case class ScoringResult(points: Long, trace: Vector[Step], jokers: Vector[Joker])

/** Entry point of the Scoring bounded context (Part 1). */
object Scoring:
  /** Recognises the best [[PokerHand]] of 1 to 5 played cards and extracts the scoring cards in
    * player order.
    */
  def classify(cards: Vector[Card]): (PokerHand, Vector[Card]) = ???

  /** Evaluates a play through the four ordered scoring phases (FR-S04). */
  def play(input: ScoringInput, jokers: Vector[Joker]): ScoringResult = ???

  /** Applies discard-triggered counter updates (FR-U05) and returns the updated Jokers. */
  def discard(input: ScoringInput, jokers: Vector[Joker]): Vector[Joker] = ???

/** Catalog definitions owned by Scoring (without shop prices). */
object Jokers:
  /** All Jokers defined in Scoring, each starting with `counter = 0`. */
  def all: Vector[Joker] = ???

  /** Display name associated with a stable [[JokerId]]. */
  def name(id: JokerId): String = ???
