package minibalatro.progression.presentation

import minibalatro.progression.application.SaveFailed
import minibalatro.progression.domain.*

object RunView:
  def render(run: Run): List[String]                 = ???
  def message(error: MoveError | SaveFailed): String = ???
