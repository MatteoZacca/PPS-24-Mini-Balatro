package minibalatro.jvm

class JvmMainTest extends munit.FunSuite:

  test("jvm app sees the shared core"):
    assertEquals(JvmMain.greeting, "Mini Balatro on JVM")
