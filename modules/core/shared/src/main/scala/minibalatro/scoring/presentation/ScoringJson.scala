package minibalatro.scoring.presentation

import minibalatro.scoring.domain.*
import minibalatro.shared.*
import upickle.default.*

object ScoringJson:
  given ReadWriter[Suit]      = ???
  given ReadWriter[Rank]      = ???
  given ReadWriter[Card]      = ???
  given ReadWriter[PokerHand] = ???
  given ReadWriter[JokerId]   = ???
  given ReadWriter[Source]    = ???
  given ReadWriter[Step]      = ???

  def joker(known: JokerId => Joker): ReadWriter[Joker] = ???
