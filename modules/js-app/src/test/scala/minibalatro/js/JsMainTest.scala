package minibalatro.js

class JsMainTest extends munit.FunSuite:

  test("js app sees the shared core"):
    assertEquals(JsMain.greeting, "Mini Balatro on JS")
