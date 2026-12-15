package minibalatro.progression.presentation

import minibalatro.progression.application.SaveFailed
import minibalatro.progression.domain.*

/** Shared text rendering for both the terminal and browser interfaces (FR-U02, FR-U04, FR-U07,
  * FR-U08, FR-U11).
  */
object RunView:
  /** Renders the full ordered screen lines for the current [[Run]] state. */
  def render(run: Run): List[String] = ???

  /** Renders a clear user-facing error message for any domain refusal or save failure (NFR-05). */
  def message(error: MoveError | SaveFailed): String = ???
