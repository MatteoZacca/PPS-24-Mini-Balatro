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

package minibalatro

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import scala.jdk.CollectionConverters.*

/** Checks the imports of the core sources against the context map and the ring order.
  *
  * It lives in the jvm part of core because it reads files from disk.
  */
class ArchitectureTest extends munit.FunSuite:
  import ArchitectureTest.*

  test("encounter cannot use economy"):
    val found = violations(
      "encounter/domain/Encounter.scala",
      "package minibalatro.encounter.domain\nimport minibalatro.economy.domain.Shop\n"
    )
    assertEquals(found.size, 1)

  test("encounter can use scoring and the shared kernel"):
    val source =
      "package minibalatro.encounter.domain\n" +
        "import minibalatro.shared.Card\nimport minibalatro.scoring.domain.Score\n"
    assertEquals(violations("encounter/domain/Encounter.scala", source), Nil)

  test("the shared kernel uses no context"):
    val found =
      violations(
        "shared/Card.scala",
        "package minibalatro.shared\nimport minibalatro.scoring.domain.Score\n"
      )
    assertEquals(found.size, 1)

  test("domain cannot use upickle"):
    val found =
      violations(
        "scoring/domain/Joker.scala",
        "package minibalatro.scoring.domain\nimport upickle.default.*\n"
      )
    assertEquals(found.size, 1)

  test("domain cannot use an outer ring"):
    val source =
      "package minibalatro.progression.domain\nimport minibalatro.progression.presentation.RunJsonCodec\n"
    assertEquals(violations("progression/domain/Run.scala", source).size, 1)

  test("presentation can use upickle and its own domain"):
    val source =
      "package minibalatro.scoring.presentation\n" +
        "import upickle.default.*\nimport minibalatro.scoring.domain.Joker\n"
    assertEquals(violations("scoring/presentation/JokerCodec.scala", source), Nil)

  test("core sources follow the context map and the ring order"):
    val root  = sourceRoot().getOrElse(fail("core sources not found"))
    val files = Files.walk(root).iterator().asScala.filter(_.toString.endsWith(".scala")).toList
    assert(files.nonEmpty, s"no sources found under $root")
    val found = files.flatMap: file =>
      violations(root.relativize(file).iterator().asScala.mkString("/"), Files.readString(file))
    assertEquals(found, Nil)

object ArchitectureTest:
  /** The context map: which contexts each context may use. */
  val allowed: Map[String, Set[String]] = Map(
    "shared"      -> Set.empty,
    "scoring"     -> Set("shared"),
    "encounter"   -> Set("shared", "scoring"),
    "economy"     -> Set("shared"),
    "progression" -> Set("shared", "scoring", "encounter", "economy")
  )

  /** Rings from the inside out. A ring may use itself and the rings before it. */
  val rings: List[String] = List("domain", "application", "presentation")

  private val reference = """minibalatro\.(\w+)(?:\.(\w+))?""".r

  /** @param path
    *   path of the file below the `minibalatro` source folder, with `/` as separator
    */
  def violations(path: String, source: String): List[String] =
    path.split('/').toList match
      case context :: rest if allowed.contains(context) =>
        val ring = rest.headOption.filter(rings.contains)
        val code = source.linesIterator.filterNot(_.startsWith("package ")).mkString("\n")
        contextViolations(path, context, code) ++ ringViolations(path, ring, code)
      case _ => Nil // files directly under minibalatro/ belong to no context

  private def contextViolations(path: String, context: String, code: String): List[String] =
    reference
      .findAllMatchIn(code)
      .map(_.group(1))
      .filter(allowed.contains)
      .filterNot(used => used == context || allowed(context).contains(used))
      .map(used => s"$path: $context uses $used, the context map does not allow it")
      .toList
      .distinct

  private def ringViolations(path: String, ring: Option[String], code: String): List[String] =
    ring.toList.flatMap: own =>
      val outer     = rings.drop(rings.indexOf(own) + 1)
      val usedOuter = reference
        .findAllMatchIn(code)
        .flatMap(found => Option(found.group(2)))
        .filter(outer.contains)
        .map(used => s"$path: $own uses the $used ring, dependencies point inward only")
        .toList
        .distinct
      val usesJson =
        if own != "presentation" && code.contains("upickle") then
          List(s"$path: $own uses upickle, json belongs to the presentation ring")
        else Nil
      usedOuter ++ usesJson

  def sourceRoot(): Option[Path] =
    val relative = Paths.get("modules", "core", "shared", "src", "main", "scala", "minibalatro")
    Iterator
      .unfold(Option(Paths.get("").toAbsolutePath))(_.map(dir => (dir, Option(dir.getParent))))
      .map(_.resolve(relative))
      .find(Files.isDirectory(_))
