package minibalatro.progression.domain

import minibalatro.economy.domain.*
import minibalatro.scoring.domain.*
import minibalatro.shared.*

object Catalog:
  def items: Vector[ShopItem[Joker]]             = ???
  def item(id: JokerId): Option[ShopItem[Joker]] = ???
