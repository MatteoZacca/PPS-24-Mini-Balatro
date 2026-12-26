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

package minibalatro.scoring

import minibalatro.shared.*

// Helper condiviso nei test: cards("10S JS QS KS AS") costruisce un Vector[Card] tipizzato.
trait CardSyntax:
  private val ranksByCode: Map[String, Rank] = Map(
    "2"  -> Rank.Two,
    "3"  -> Rank.Three,
    "4"  -> Rank.Four,
    "5"  -> Rank.Five,
    "6"  -> Rank.Six,
    "7"  -> Rank.Seven,
    "8"  -> Rank.Eight,
    "9"  -> Rank.Nine,
    "10" -> Rank.Ten,
    "J"  -> Rank.Jack,
    "Q"  -> Rank.Queen,
    "K"  -> Rank.King,
    "A"  -> Rank.Ace
  )
  private val suitsByCode: Map[Char, Suit] =
    Suit.values.map(s => s.toString.head -> s).toMap

  protected def cards(spec: String): Vector[Card] =
    val trimmed = spec.trim
    if trimmed.isEmpty then Vector.empty
    else
      trimmed
        .split("\\s+")
        .toVector
        .map: token =>
          require(token.length >= 2, s"invalid card token '$token'")
          val rank = ranksByCode.getOrElse(
            token.init,
            throw IllegalArgumentException(s"unknown rank in card token '$token'")
          )
          val suit = suitsByCode.getOrElse(
            token.last,
            throw IllegalArgumentException(s"unknown suit in card token '$token'")
          )
          Card(rank, suit)
