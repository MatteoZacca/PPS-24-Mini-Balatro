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

package minibalatro.progression.application

import minibalatro.progression.domain.*

final case class SaveFailed(reason: String)

trait RunRepository:
  def load(): Either[String, Option[Run]]
  def save(run: Run): Either[SaveFailed, Unit]

final class Game(val repo: RunRepository):
  def open(seed: => Long): (Run, Option[String])                     = ???
  def act(run: Run, move: Move): Either[MoveError | SaveFailed, Run] = ???
