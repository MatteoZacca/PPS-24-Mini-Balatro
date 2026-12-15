package minibalatro.scoring.domain

import minibalatro.shared.*

enum PokerHand:
  case HighCard, Pair, TwoPair, ThreeOfAKind, Straight, Flush, FullHouse, FourOfAKind,
    StraightFlush, RoyalFlush

// Budgets are taken before the move (e.g. handsRemaining == 1 means last hand).
final case class ScoringInput(
    playedCards: Vector[Card],
    heldCards: Vector[Card],
    handsRemaining: Int,
    discardsRemaining: Int
)

trait Trigger
trait Condition

enum Amount:
  case Fixed(value: Int)
  case PerDiscard(each: Int)
  case CardChipsTimes(factor: Int)
  case Counter

enum Effect:
  case AddChips(amount: Amount)
  case AddMult(amount: Amount)
  case TimesMult(factor: Double)
  case CounterAdd(delta: Int)

final case class Rule(on: Trigger, when: Condition, effect: Effect)

final case class Joker(id: JokerId, name: String, rules: List[Rule], counter: Int = 0):
  def hasCounter: Boolean = ???

enum Source:
  case Base(hand: PokerHand)
  case Scored(card: Card)
  case Fired(joker: JokerId, card: Option[Card])

final case class Step(source: Source, chips: Int, mult: Double):
  def total: Long = ???

final case class ScoringResult(points: Long, trace: Vector[Step], jokers: Vector[Joker])

object Scoring:
  def classify(cards: Vector[Card]): (PokerHand, Vector[Card])           = ???
  def play(input: ScoringInput, jokers: Vector[Joker]): ScoringResult    = ???
  def discard(input: ScoringInput, jokers: Vector[Joker]): Vector[Joker] = ???

object Jokers:
  def all: Vector[Joker]        = ???
  def name(id: JokerId): String = ???
