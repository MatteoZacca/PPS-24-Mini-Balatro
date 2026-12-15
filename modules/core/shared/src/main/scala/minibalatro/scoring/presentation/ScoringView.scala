package minibalatro.scoring.presentation

import minibalatro.scoring.domain.*
import minibalatro.shared.*

/** Shared text formatting for cards and scoring traces (FR-U02, FR-U04). */
object ScoringView:
  /** Formats a card with its 0-based hand index and base Chips value. */
  def card(card: Card, index: Int): String = ???

  /** Formats the ordered scoring trace lines followed by the final total line. */
  def trace(steps: Vector[Step]): List[String] = ???
