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

package minibalatro.scoring.domain

import minibalatro.shared.*

/** Mani di poker riconosciute da [[Scoring.classify]], con Chips e Mult base (FR-S03). */
enum PokerHand(val baseChips: Int, val baseMult: Int):
  case HighCard      extends PokerHand(5, 1)
  case Pair          extends PokerHand(10, 2)
  case TwoPair       extends PokerHand(20, 2)
  case ThreeOfAKind  extends PokerHand(30, 3)
  case Straight      extends PokerHand(30, 4)
  case Flush         extends PokerHand(35, 4)
  case FullHouse     extends PokerHand(40, 4)
  case FourOfAKind   extends PokerHand(60, 7)
  case StraightFlush extends PokerHand(100, 8)
  case RoyalFlush    extends PokerHand(100, 8)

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
  private given Ordering[Rank] = Ordering.by(_.ordinal)

  // Scala bassa A-2-3-4-5: l'Asso ha ordinal 12, quindi non passa last - head == 4.
  private val WheelRanks = Vector(Rank.Two, Rank.Three, Rank.Four, Rank.Five, Rank.Ace)
  private val RoyalRanks = Vector(Rank.Ten, Rank.Jack, Rank.Queen, Rank.King, Rank.Ace)

  private def isStraight(distinctSortedRanks: Vector[Rank]): Boolean =
    distinctSortedRanks.size == 5 &&
      (distinctSortedRanks.last.ordinal - distinctSortedRanks.head.ordinal == 4 ||
        distinctSortedRanks == WheelRanks)

  /** Classifica la mano migliore e isola le sole carte che fanno punti, mantenendo l'ordine
    * giocato.
    *
    * @param cards
    *   da 1 a 5 carte distinte, nell'ordine selezionato dal giocatore (garantito da `Encounter`).
    * @return
    *   la [[PokerHand]] migliore (FR-S03) e il sottoinsieme di carte che contribuiscono allo
    *   scoring, senza kicker.
    * @throws IllegalArgumentException
    *   se `cards` è vuoto, contiene più di 5 carte o contiene duplicati.
    */
  def classify(cards: Vector[Card]): (PokerHand, Vector[Card]) =
    require(cards.nonEmpty && cards.size <= 5, s"expected 1..5 cards, got ${cards.size}")
    require(cards.distinct.size == cards.size, "expected distinct cards")
    // Traccia dati: QH 2C QS QD QC -> counts = Map(Q -> 4, 2 -> 1) -> pattern = List(4, 1)
    // 4 :: _ = un rango ripetuto 4 volte, 3 :: 2 :: Nil = Full House.
    val counts        = cards.groupMapReduce(_.rank)(_ => 1)(_ + _)
    val pattern       = counts.values.toList.sorted(using Ordering[Int].reverse)
    val distinctRanks = counts.keys.toVector.sorted
    val flush         = cards.size == 5 && cards.forall(_.suit == cards.head.suit)
    val straight      = isStraight(distinctRanks)
    val hand          = (flush, straight, pattern) match
      case (true, true, _) if distinctRanks == RoyalRanks => PokerHand.RoyalFlush
      case (true, true, _)                                => PokerHand.StraightFlush
      case (_, _, 4 :: _)                                 => PokerHand.FourOfAKind
      case (_, _, 3 :: 2 :: Nil)                          => PokerHand.FullHouse
      case (true, _, _)                                   => PokerHand.Flush
      case (_, true, _)                                   => PokerHand.Straight
      case (_, _, 3 :: _)                                 => PokerHand.ThreeOfAKind
      case (_, _, 2 :: 2 :: _)                            => PokerHand.TwoPair
      case (_, _, 2 :: _)                                 => PokerHand.Pair
      case _                                              => PokerHand.HighCard
    // Scarta i kicker: su Pair/TwoPair/ThreeOfAKind/FourOfAKind contano solo le carte con conteggio >= 2.
    val scoringCards = hand match
      case PokerHand.HighCard =>
        Vector(cards.maxBy(_.rank))
      case PokerHand.Pair | PokerHand.TwoPair | PokerHand.ThreeOfAKind | PokerHand.FourOfAKind =>
        cards.filter(c => counts(c.rank) >= 2)
      case PokerHand.Straight | PokerHand.Flush | PokerHand.FullHouse | PokerHand.StraightFlush |
          PokerHand.RoyalFlush =>
        cards
    (hand, scoringCards)

  def play(input: ScoringInput, jokers: Vector[Joker]): ScoringResult    = ???
  def discard(input: ScoringInput, jokers: Vector[Joker]): Vector[Joker] = ???

object Jokers:
  def all: Vector[Joker]        = ???
  def name(id: JokerId): String = ???
