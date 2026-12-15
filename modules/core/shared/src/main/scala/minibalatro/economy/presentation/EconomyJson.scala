package minibalatro.economy.presentation

import minibalatro.economy.domain.*
import minibalatro.shared.*
import upickle.default.*

/** JSON codecs owned by Economy (presentation ring only). */
object EconomyJson:
  given ReadWriter[Dollars]                                     = ???
  given ReadWriter[CashOut]                                     = ???
  given [J](using ReadWriter[ShopItem[J]]): ReadWriter[Shop[J]] = ???
