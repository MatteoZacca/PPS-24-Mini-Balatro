package minibalatro.shared

import scala.compiletime.error

opaque type Dollars = Int

object Dollars:
  inline def apply(inline amount: Int): Dollars =
    inline if amount >= 0 then amount else error("Dollars cannot be negative")

  def from(amount: Int): Option[Dollars] =
    Option.when(amount >= 0)(amount)

  extension (self: Dollars)
    def toInt: Int = self

    // Saturate instead of wrapping into negative values.
    def +(other: Dollars): Dollars =
      if self > Int.MaxValue - other then Int.MaxValue else self + other

    def /(parts: Int): Dollars =
      self / parts.max(1)

    def min(other: Dollars): Dollars =
      math.min(self, other)

    def max(other: Dollars): Dollars =
      math.max(self, other)

    def pay(price: Dollars): Option[Dollars] =
      Option.when(self >= price)(self - price)
