package minibalatro.shared

class DollarsTest extends munit.FunSuite:
  test("from accepts non-negative amounts and rejects negative ones"):
    assertEquals(Dollars.from(0).map(_.toInt), Some(0))
    assertEquals(Dollars.from(15).map(_.toInt), Some(15))
    assertEquals(Dollars.from(-1), None)

  test("pay succeeds when funds cover price and refuses otherwise"):
    assertEquals(Dollars(10).pay(Dollars(4)), Some(Dollars(6)))
    assertEquals(Dollars(4).pay(Dollars(4)), Some(Dollars(0)))
    assertEquals(Dollars(3).pay(Dollars(4)), None)

  test("addition saturates instead of overflowing into negative values"):
    val nearMax = Dollars.from(Int.MaxValue - 2).getOrElse(fail("expected valid Dollars"))
    assertEquals((nearMax + Dollars(10)).toInt, Int.MaxValue)

  test("division rounds down and clamps non-positive divisors"):
    assertEquals((Dollars(5) / 2).toInt, 2)
    assertEquals((Dollars(5) / 0).toInt, 5)
