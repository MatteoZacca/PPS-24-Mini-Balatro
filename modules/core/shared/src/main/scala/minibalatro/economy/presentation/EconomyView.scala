package minibalatro.economy.presentation

import minibalatro.economy.domain.*
import minibalatro.shared.*

/** Shared text formatting for money, cash-out summaries, and shop offers (FR-U02, FR-U07, FR-U08).
  */
object EconomyView:
  /** Formats a dollar amount, e.g. `"$4"`. */
  def money(amount: Dollars): String = ???

  /** Formats the three cash-out components and their total. */
  def cashOut(cashOut: CashOut): String = ???

  /** Formats a shop offer's price and description (without rarity; the caller adds slot and Joker
    * name).
    */
  def offer(item: ShopItem[?]): String = ???
