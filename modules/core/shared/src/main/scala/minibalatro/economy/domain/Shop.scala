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

package minibalatro.economy.domain

import minibalatro.shared.*

// Generic in J so Economy stays independent from Scoring.
final case class ShopItem[J](joker: J, price: Dollars, text: String):
  def sellValue: Dollars = ???

final case class CashOut(blindReward: Dollars, unusedHandsBonus: Dollars, interestBonus: Dollars):
  def total: Dollars = ???

object CashOut:
  def of(blind: BlindType, handsRemaining: Int, bankroll: Dollars): CashOut = ???

enum ShopError:
  case NoSuchOffer(slot: Int)
  case JokerSlotsFull
  case CannotAfford(price: Dollars)

final case class JokerBought[J](joker: J, bankroll: Dollars, shop: Shop[J])

final case class Shop[J](offers: Vector[Option[ShopItem[J]]], rerollCost: Dollars):
  def buy(slot: Int, bankroll: Dollars, owned: Int): Either[ShopError, JokerBought[J]] = ???

  def reroll(
      pool: Vector[ShopItem[J]],
      bankroll: Dollars,
      rng: RngState
  ): Either[ShopError, (Shop[J], Dollars, RngState)] = ???

object Shop:
  val slots: Int           = 2
  val firstReroll: Dollars = Dollars(5)
  val maxJokers: Int       = 5

  def open[J](pool: Vector[ShopItem[J]], rng: RngState): (Shop[J], RngState) = ???
