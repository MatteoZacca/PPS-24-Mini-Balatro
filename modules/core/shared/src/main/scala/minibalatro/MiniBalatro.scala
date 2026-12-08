package minibalatro

// TODO remove once the first real domain type lands
object MiniBalatro:
  val name: String = "Mini Balatro"

  def banner(platform: String): String = s"$name on $platform"
