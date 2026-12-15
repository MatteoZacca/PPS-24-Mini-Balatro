package minibalatro.scoring.presentation

import minibalatro.scoring.domain.*
import minibalatro.shared.*
import upickle.default.*

/** JSON codecs owned by Scoring (presentation ring only). */
object ScoringJson:
  given ReadWriter[Suit]      = ???
  given ReadWriter[Rank]      = ???
  given ReadWriter[Card]      = ???
  given ReadWriter[PokerHand] = ???
  given ReadWriter[JokerId]   = ???
  given ReadWriter[Source]    = ???
  given ReadWriter[Step]      = ???

  /** Codec serialising an owned Joker as its stable ID and counter, rebuilding its rules via
    * `known`.
    */
  def joker(known: JokerId => Joker): ReadWriter[Joker] = ???
