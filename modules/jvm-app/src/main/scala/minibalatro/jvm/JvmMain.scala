package minibalatro.jvm

import minibalatro.MiniBalatro

object JvmMain:
  val greeting: String = MiniBalatro.banner("JVM")

  def main(args: Array[String]): Unit = println(greeting)
