package minibalatro.economy.presentation

import minibalatro.economy.domain.*
import minibalatro.shared.*
import upickle.default.*

object EconomyJson:
  given ReadWriter[Dollars]                                     = ???
  given ReadWriter[CashOut]                                     = ???
  given [J](using ReadWriter[ShopItem[J]]): ReadWriter[Shop[J]] = ???
