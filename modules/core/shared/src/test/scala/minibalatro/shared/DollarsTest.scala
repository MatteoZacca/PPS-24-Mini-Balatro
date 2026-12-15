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

class DollarsTest extends munit.FunSuite:
  test("from accepts non-negative amounts and rejects negative ones"):
    assertEquals(Dollars.from(0).map(_.toInt), Some(0))
    assertEquals(Dollars.from(15).map(_.toInt), Some(15))
    assertEquals(Dollars.from(-1), None)

  test("pay succeeds when funds cover price and refuses otherwise"):
    assertEquals(Dollars(10).pay(Dollars(4)), Some(Dollars(6)))
    assertEquals(Dollars(4).pay(Dollars(4)), Some(Dollars(0)))
    assertEquals(Dollars(3).pay(Dollars(4)), None)

  test("addition sums two amounts"):
    assertEquals((Dollars(4) + Dollars(5)).toInt, 9)

  test("division rounds down and clamps non-positive divisors"):
    assertEquals((Dollars(5) / 2).toInt, 2)
    assertEquals((Dollars(5) / 0).toInt, 5)
