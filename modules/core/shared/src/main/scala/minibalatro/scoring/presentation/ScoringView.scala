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

package minibalatro.scoring.presentation

import minibalatro.scoring.domain.*
import minibalatro.shared.*

/** Formattazione testuale di carte e tracce di punteggio, condivisa tra JVM e Scala.js (FR-U02,
  * FR-U04).
  */
object ScoringView:
  private def rankCode(rank: Rank): String = rank match
    case Rank.Ace   => "A"
    case Rank.King  => "K"
    case Rank.Queen => "Q"
    case Rank.Jack  => "J"
    case other      => (other.ordinal + 2).toString

  private def suitCode(suit: Suit): String = suit match
    case Suit.Spades   => "S"
    case Suit.Hearts   => "H"
    case Suit.Clubs    => "C"
    case Suit.Diamonds => "D"

  private def shortCard(card: Card): String =
    s"${rankCode(card.rank)}${suitCode(card.suit)}"

  private def handLabel(hand: PokerHand): String = hand match
    case PokerHand.HighCard      => "High Card"
    case PokerHand.Pair          => "Pair"
    case PokerHand.TwoPair       => "Two Pair"
    case PokerHand.ThreeOfAKind  => "Three of a Kind"
    case PokerHand.Straight      => "Straight"
    case PokerHand.Flush         => "Flush"
    case PokerHand.FullHouse     => "Full House"
    case PokerHand.FourOfAKind   => "Four of a Kind"
    case PokerHand.StraightFlush => "Straight Flush"
    case PokerHand.RoyalFlush    => "Royal Flush"

  // Formatta Mult senza troncamenti e uguale su JVM e Scala.js (es. 2.0 -> "2", 3.375 -> "3.375").
  private def formatMult(mult: Double): String =
    if mult.isWhole then mult.toLong.toString
    else BigDecimal(mult).bigDecimal.stripTrailingZeros.toPlainString

  /** Formatta una carta in mano con il proprio indice posizionale e i Chips base (es.
    * `"[0] 7D (+7)"`).
    */
  def card(card: Card, index: Int): String =
    s"[$index] ${shortCard(card)} (+${card.rank.chips})"

  /** Formatta la traccia di una giocata: una riga per ogni [[minibalatro.scoring.domain.Step]] più
    * la riga finale `"Total: ..."`.
    *
    * Il moltiplicatore è reso in forma esatta senza zeri finali, coerente con il totale intero.
    * Restituisce `Nil` se `steps` è vuoto.
    */
  def trace(steps: Vector[Step]): List[String] =
    steps.lastOption.fold(Nil): last =>
      val lines = steps.toList.map: step =>
        val score  = s"${step.chips} x ${formatMult(step.mult)}"
        val origin = step.source match
          case Source.Base(hand)         => handLabel(hand)
          case Source.Scored(c)          => s"${shortCard(c)} (+${c.rank.chips} Chips)"
          case Source.Fired(id, None)    => Jokers.name(id)
          case Source.Fired(id, Some(c)) => s"${Jokers.name(id)} (${shortCard(c)})"
        s"$origin: $score"
      lines :+ s"Total: ${last.total}"
