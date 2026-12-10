package minibalatro

class MiniBalatroTest extends munit.FunSuite:

  test("banner names the platform"):
    assertEquals(MiniBalatro.banner("JVM"), "Mini Balatro on JVM")
