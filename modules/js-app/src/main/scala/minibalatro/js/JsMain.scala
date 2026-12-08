package minibalatro.js

import com.raquo.laminar.api.L.*
import minibalatro.MiniBalatro
import org.scalajs.dom

object JsMain:
  val greeting: String = MiniBalatro.banner("JS")

  def view: HtmlElement = div(h1(greeting))

  def main(args: Array[String]): Unit =
    val container = Option(dom.document.getElementById("app")).getOrElse(dom.document.body)
    render(container, view)
    ()
