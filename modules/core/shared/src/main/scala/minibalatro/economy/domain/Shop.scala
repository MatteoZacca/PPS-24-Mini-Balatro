package minibalatro.economy.domain

import minibalatro.shared.*

/** A Joker offered for sale in the Shop. Generic in `J` so Economy never depends on Scoring. */
final case class ShopItem[J](joker: J, price: Dollars, text: String):
  /** Sell value in the Shop: `max($1, floor(price / 2))` (FR-U09). */
  def sellValue: Dollars = ???

/** Breakdown of the cash-out paid when a Blind is cleared (FR-U07, FR-S06). */
final case class CashOut(blindReward: Dollars, unusedHandsBonus: Dollars, interestBonus: Dollars):
  /** Sum of all three cash-out components. */
  def total: Dollars = ???

object CashOut:
  /** Computes the cash-out breakdown from the cleared Blind type, remaining hands, and pre-cash-out
    * bankroll.
    */
  def of(blind: BlindType, handsRemaining: Int, bankroll: Dollars): CashOut = ???

/** Refusal reasons for Shop actions (FR-U08, FR-U10). */
enum ShopError:
  case NoSuchOffer(slot: Int)
  case JokerSlotsFull
  case CannotAfford(price: Dollars)

/** Fact returned by a successful purchase so Progression can update the Run. */
final case class JokerBought[J](joker: J, bankroll: Dollars, shop: Shop[J])

/** Shop state between Blinds: two offer slots (`None` when sold or empty) and current reroll cost.
  */
final case class Shop[J](offers: Vector[Option[ShopItem[J]]], rerollCost: Dollars):
  /** Attempts to buy the Joker in `slot` given the current `bankroll` and `owned` Joker count. */
  def buy(slot: Int, bankroll: Dollars, owned: Int): Either[ShopError, JokerBought[J]] = ???

  /** Attempts to pay the reroll cost, uniformly draw new offers from `pool`, and increase the next
    * reroll cost.
    */
  def reroll(
      pool: Vector[ShopItem[J]],
      bankroll: Dollars,
      rng: RngState
  ): Either[ShopError, (Shop[J], Dollars, RngState)] = ???

/** Entry point of the Economy bounded context (Part 2). */
object Shop:
  val slots: Int           = 2
  val firstReroll: Dollars = Dollars(5)
  val maxJokers: Int       = 5

  /** Opens a fresh Shop with 2 distinct offers drawn uniformly from `pool` (no rarity weights). */
  def open[J](pool: Vector[ShopItem[J]], rng: RngState): (Shop[J], RngState) = ???
