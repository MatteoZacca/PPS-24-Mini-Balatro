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

class RngStateTest extends munit.FunSuite:
  test("same seed produces the same sequence on JVM and JS"):
    val seed                = 42L
    val (draws, finalState) = (1 to 8).foldLeft((Vector.empty[Int], RngState(seed))) {
      case ((acc, rng), _) =>
        val (n, next) = rng.nextInt(52)
        (acc :+ n, next)
    }
    assertEquals(draws, Vector(30, 13, 5, 34, 49, 23, 50, 6))
    assertEquals(finalState.toLong, 42L + 8L * 0x9e3779b97f4a7c15L)

  test("shuffle preserves every card once and is deterministic across JVM and JS"):
    val deck = for suit <- Suit.values.toVector; rank <- Rank.values yield Card(rank, suit)
    val (shuffled1, next1) = RngState(12345L).shuffle(deck)
    val (shuffled2, next2) = RngState(12345L).shuffle(deck)
    assertEquals(shuffled1, shuffled2)
    assertEquals(next1, next2)
    assertEquals(shuffled1.size, 52)
    assertEquals(shuffled1.toSet, deck.toSet)
    assertNotEquals(shuffled1, deck)
    assertEquals(
      shuffled1.take(4),
      Vector(
        Card(Rank.Seven, Suit.Clubs),
        Card(Rank.Nine, Suit.Spades),
        Card(Rank.Six, Suit.Spades),
        Card(Rank.Jack, Suit.Diamonds)
      )
    )

  test("nextInt stays within bounds"):
    val values = (1 to 200)
      .foldLeft((Vector.empty[Int], RngState(999L))) { case ((acc, rng), _) =>
        val (n, next) = rng.nextInt(7)
        (acc :+ n, next)
      }
      ._1
    assert(values.forall(n => n >= 0 && n < 7))

  test("nextInt rejects non-positive bounds"):
    intercept[IllegalArgumentException](RngState(1L).nextInt(0))
    intercept[IllegalArgumentException](RngState(1L).nextInt(-5))
