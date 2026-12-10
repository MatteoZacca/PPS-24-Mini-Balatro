package minibalatro.js

import minibalatro.MiniBalatro

object JsMain:
  val greeting: String = MiniBalatro.banner("JS")

  def main(args: Array[String]): Unit = println(greeting)
