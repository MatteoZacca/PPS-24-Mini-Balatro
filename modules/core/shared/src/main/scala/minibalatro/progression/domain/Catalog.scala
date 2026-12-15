package minibalatro.progression.domain

import minibalatro.economy.domain.*
import minibalatro.scoring.domain.*
import minibalatro.shared.*

/** Pairs Scoring's Joker definitions with Economy's shop prices and descriptions (without rarity).
  */
object Catalog:
  /** Full list of Jokers that can be offered in the Shop. */
  def items: Vector[ShopItem[Joker]] = ???

  /** Looks up a catalog entry by stable [[JokerId]] (used for selling and save reconstitution). */
  def item(id: JokerId): Option[ShopItem[Joker]] = ???
