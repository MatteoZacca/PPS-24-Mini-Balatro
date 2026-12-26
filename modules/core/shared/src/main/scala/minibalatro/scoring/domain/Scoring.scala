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

// Chips e Mult base per ogni mano (FR-S03).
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

  // Combina più estrattori sullo stesso valore (es. Flush() & Straight() verifica entrambi).
  // unapply decostruisce/testa nel match: https://docs.scala-lang.org/tour/extractor-objects.html
  // Ordine su Flush() & Straight() & Royal() (fuori -> dentro, stop al primo false):
  //   cards
  //     1. & esterno -> (cards, cards)
  //       2. & interno -> (cards, cards)
  //         3. Flush.unapply(cards)
  //         4. Straight.unapply(cards)
  //       5. Royal.unapply(cards)
  private object & {
    def unapply[A](a: A): Some[(A, A)] = Some((a, a))
  }

  private object Flush:
    def unapply(cards: Vector[Card]): Boolean =
      cards.size == 5 && cards.forall(_.suit == cards.head.suit)

  private object Straight:
    // Scala bassa A-2-3-4-5: l'Asso è in fondo (ordinal 12), quindi non passa last - head == 4.
    private val Wheel = Vector(Rank.Two, Rank.Three, Rank.Four, Rank.Five, Rank.Ace)
    def unapply(cards: Vector[Card]): Boolean =
      val sorted = cards.map(_.rank).distinct.sorted
      sorted.size == 5 && (sorted.last.ordinal - sorted.head.ordinal == 4 || sorted == Wheel)

  private object Royal:
    private val Ranks = Vector(Rank.Ten, Rank.Jack, Rank.Queen, Rank.King, Rank.Ace)
    def unapply(cards: Vector[Card]): Boolean =
      cards.map(_.rank).sorted == Ranks

  // Mano migliore + sole carte che fanno punti (nell'ordine giocato).
  def classify(cards: Vector[Card]): (PokerHand, Vector[Card]) =
    require(cards.nonEmpty && cards.size <= 5, s"expected 1..5 cards, got ${cards.size}")
    // Traccia dati: QH 2C QS QD QC -> counts = Map(Q -> 4, 2 -> 1) -> pattern = List(4, 1)
    // 4 :: _ = un rango 4 volte, 3 :: 2 :: Nil = Full House.
    val counts  = cards.groupMapReduce(_.rank)(_ => 1)(_ + _)
    val pattern = counts.values.toList.sorted(using Ordering[Int].reverse)
    val hand    = (cards, pattern) match
      case (Flush() & Straight() & Royal(), _) => PokerHand.RoyalFlush
      case (Flush() & Straight(), _)           => PokerHand.StraightFlush
      case (_, 4 :: _)                         => PokerHand.FourOfAKind
      case (_, 3 :: 2 :: Nil)                  => PokerHand.FullHouse
      case (Flush(), _)                        => PokerHand.Flush
      case (Straight(), _)                     => PokerHand.Straight
      case (_, 3 :: _)                         => PokerHand.ThreeOfAKind
      case (_, 2 :: 2 :: _)                    => PokerHand.TwoPair
      case (_, 2 :: _)                         => PokerHand.Pair
      case _                                   => PokerHand.HighCard
    // Scarta i kicker: su Pair/TwoPair/ThreeOfAKind/FourOfAKind contano solo i ranghi >= 2.
    val scoringCards = hand match
      case PokerHand.HighCard => Vector(cards.maxBy(_.rank))
      case PokerHand.Pair | PokerHand.TwoPair | PokerHand.ThreeOfAKind | PokerHand.FourOfAKind =>
        cards.filter(c => counts(c.rank) >= 2)
      case _ => cards
    (hand, scoringCards)

  def play(input: ScoringInput, jokers: Vector[Joker]): ScoringResult    = ???
  def discard(input: ScoringInput, jokers: Vector[Joker]): Vector[Joker] = ???

object Jokers:
  def all: Vector[Joker]        = ???
  def name(id: JokerId): String = ???
