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

package minibalatro.shared

import scala.compiletime.error

opaque type Dollars = Int

object Dollars:
  inline def apply(inline amount: Int): Dollars =
    inline if amount >= 0 then amount else error("Dollars cannot be negative")

  def from(amount: Int): Option[Dollars] =
    Option.when(amount >= 0)(amount)

  extension (self: Dollars)
    def toInt: Int = self

    def +(other: Dollars): Dollars =
      self + other

    def /(parts: Int): Dollars =
      self / parts.max(1)

    def min(other: Dollars): Dollars =
      math.min(self, other)

    def max(other: Dollars): Dollars =
      math.max(self, other)

    def pay(price: Dollars): Option[Dollars] =
      Option.when(self >= price)(self - price)
