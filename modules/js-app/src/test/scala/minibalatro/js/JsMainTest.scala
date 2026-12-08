package minibalatro.js

import com.raquo.laminar.api.L.*
import org.scalajs.dom

class JsMainTest extends munit.FunSuite:

  test("js app sees the shared core"):
    assertEquals(JsMain.greeting, "Mini Balatro on JS")

  test("the view renders into the DOM"):
    val container = dom.document.createElement("div")
    dom.document.body.appendChild(container)
    val root = render(container, JsMain.view)
    assertEquals(container.querySelector("h1").textContent, "Mini Balatro on JS")
    root.unmount()
