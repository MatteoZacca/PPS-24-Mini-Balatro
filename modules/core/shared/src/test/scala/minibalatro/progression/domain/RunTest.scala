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

package minibalatro.progression.domain

import minibalatro.shared.BlindType

class RunTest extends munit.FunSuite {

  private val targets = Vector(
    (1, 300L, 450L, 600L),
    (2, 800L, 1200L, 1600L),
    (3, 2000L, 3000L, 4000L),
    (4, 5000L, 7500L, 10000L),
    (5, 11000L, 16500L, 22000L),
    (6, 20000L, 30000L, 40000L),
    (7, 35000L, 52500L, 70000L),
    (8, 50000L, 75000L, 100000L)
  )

  targets.foreach { case (ante, small, big, boss) =>

    test(s"Small Blind target at Ante $ante"):
      assertEquals(
        Run.targetChips(ante, BlindType.Small),
        small
      )

    test(s"Big Blind target at Ante $ante"):
      assertEquals(
        Run.targetChips(ante, BlindType.Big),
        big
      )

    test(s"Boss Blind target at Ante $ante"):
      assertEquals(
        Run.targetChips(ante, BlindType.Boss),
        boss
      )
  }

  test("targetChips rejects an Ante below the minimum"):
    intercept[IllegalArgumentException]:
      Run.targetChips(0, BlindType.Small)

  test("targetChips rejects an Ante above the maximum"):
    intercept[IllegalArgumentException]:
      Run.targetChips(9, BlindType.Small)
}
