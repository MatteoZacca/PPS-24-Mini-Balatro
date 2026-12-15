package minibalatro.progression.presentation

import minibalatro.progression.domain.*

object SaveJson:
  val version: Int = 1

  def write(run: Run): String                 = ???
  def read(json: String): Either[String, Run] = ???
