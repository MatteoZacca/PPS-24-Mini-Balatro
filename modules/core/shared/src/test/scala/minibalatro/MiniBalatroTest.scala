package minibalatro

import org.scalatest.funsuite.AnyFunSuite

class MiniBalatroTest extends AnyFunSuite:

  test("the shared module is compiled and tested on this platform"):
    assert(MiniBalatro.name == "Mini Balatro")
