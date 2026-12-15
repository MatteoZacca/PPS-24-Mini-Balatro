package minibalatro.progression.presentation

import minibalatro.progression.domain.*

/** Anti-corruption layer parsing typed player commands into domain [[Move]] values (0-based
  * indices).
  */
object Command:
  /** Parses a command line (`play`, `discard`, `swap`, `buy`, `sell`, `reroll`, `leave`,
    * `new [seed]`).
    */
  def parse(line: String, freshSeed: => Long): Either[String, Move] = ???
