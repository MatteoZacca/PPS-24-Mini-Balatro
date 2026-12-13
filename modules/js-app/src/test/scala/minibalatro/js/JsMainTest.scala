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

package minibalatro.js

import com.raquo.laminar.api.L.*
import org.scalajs.dom

class JsMainTest extends munit.FunSuite:

  test("js app sees the shared core"):
    assertEquals(JsMain.greeting, "Mini Balatro on JS")

  test("the view renders into the DOM"):
    val container = dom.document.createElement("div")
    dom.document.body.appendChild(container)
    val root = render(container, JsMain.view)
    assertEquals(container.querySelector("h1").textContent, "Mini Balatro on JS")
    root.unmount()
