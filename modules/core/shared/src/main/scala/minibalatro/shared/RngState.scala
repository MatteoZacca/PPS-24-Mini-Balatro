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

// SplitMix64 (https://prng.di.unimi.it/splitmix.c): identical 64-bit Long math on JVM and JS.
opaque type RngState = Long

object RngState:
  def apply(seed: Long): RngState = seed

  extension (state: RngState)
    def toLong: Long = state

    def nextInt(bound: Int): (Int, RngState) =
      require(bound > 0, s"bound must be positive, got $bound")
      val next = state + 0x9e3779b97f4a7c15L
      val a    = (next ^ (next >>> 30)) * 0xbf58476d1ce4e5b9L
      val b    = (a ^ (a >>> 27)) * 0x94d049bb133111ebL
      ((((b ^ (b >>> 31)) >>> 1) % bound).toInt, next)

    def shuffle[A](items: Vector[A]): (Vector[A], RngState) =
      items.indices.reverse.foldLeft((items, state)) { case ((acc, rng), i) =>
        val (j, next) = rng.nextInt(i + 1)
        (acc.updated(i, acc(j)).updated(j, acc(i)), next)
      }
