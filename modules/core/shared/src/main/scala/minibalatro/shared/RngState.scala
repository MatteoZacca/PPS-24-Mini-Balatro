package minibalatro.shared

// SplitMix64 (Steele, Lea, Flood, OOPSLA 2014; same mix as Java's SplittableRandom).
// Pure 64-bit Long arithmetic gives identical results on JVM and Scala.js.
opaque type RngState = Long

object RngState:
  def apply(seed: Long): RngState = seed

  extension (state: RngState)
    def toLong: Long = state

    def nextInt(bound: Int): (Int, RngState) =
      require(bound > 0, s"bound must be positive, got $bound")
      val next = state + 0x9e3779b97f4a7c15L
      val a    = (next ^ (next >>> 30)) * 0xbf58476d1ce4e5b9L
      val b    = (a ^ (a >>> 27)) * 0x94d049bb133111ebL
      ((((b ^ (b >>> 31)) >>> 1) % bound).toInt, next)

    def shuffle[A](items: Vector[A]): (Vector[A], RngState) =
      items.indices.reverse.foldLeft((items, state)) { case ((acc, rng), i) =>
        val (j, next) = rng.nextInt(i + 1)
        (acc.updated(i, acc(j)).updated(j, acc(i)), next)
      }
