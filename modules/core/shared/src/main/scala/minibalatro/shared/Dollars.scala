package minibalatro.shared

import scala.compiletime.error

/** Non-negative whole-dollar amount (FR-S06, NFR-02). Negative literals fail at compile time;
  * external values enter through [[Dollars.from]].
  */
opaque type Dollars = Int

object Dollars:
  /** Creates a [[Dollars]] amount from a compile-time non-negative integer literal. */
  inline def apply(inline amount: Int): Dollars =
    inline if amount >= 0 then amount else error("Dollars cannot be negative")

  /** Validates a runtime amount, returning `None` when negative. */
  def from(amount: Int): Option[Dollars] =
    Option.when(amount >= 0)(amount)

  extension (self: Dollars)
    /** Underlying non-negative integer amount. */
    def toInt: Int = self

    /** Adds two amounts, saturating at `Int.MaxValue` to prevent overflow into negative values. */
    def +(other: Dollars): Dollars =
      if self > Int.MaxValue - other then Int.MaxValue else self + other

    /** Integer division rounded down, clamping the divisor to at least `1`. */
    def /(parts: Int): Dollars =
      self / parts.max(1)

    /** Smaller of two amounts. */
    def min(other: Dollars): Dollars =
      math.min(self, other)

    /** Larger of two amounts. */
    def max(other: Dollars): Dollars =
      math.max(self, other)

    /** Subtracts `price`, or returns `None` when funds are insufficient. */
    def pay(price: Dollars): Option[Dollars] =
      Option.when(self >= price)(self - price)
