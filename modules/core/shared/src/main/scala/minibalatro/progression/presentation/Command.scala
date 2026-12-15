package minibalatro.progression.presentation

import minibalatro.progression.domain.*

object Command:
  def parse(line: String, freshSeed: => Long): Either[String, Move] = ???
