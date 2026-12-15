package minibalatro.shared

/** Pure, deterministic pseudorandom generator state passed as a value (FR-S07, NFR-01).
  *
  * Uses SplitMix64 over 64-bit `Long` arithmetic, which has identical semantics on the JVM and
  * Scala.js.
  */
opaque type RngState = Long

object RngState:
  /** Creates an initial generator state from a run seed. */
  def apply(seed: Long): RngState = seed

  extension (state: RngState)
    /** Raw 64-bit internal state for persistence. */
    def toLong: Long = state

    /** Produces an integer in `[0, bound)` and the next generator state. */
    def nextInt(bound: Int): (Int, RngState) =
      require(bound > 0, s"bound must be positive, got $bound")
      val next = state + 0x9e3779b97f4a7c15L
      val a    = (next ^ (next >>> 30)) * 0xbf58476d1ce4e5b9L
      val b    = (a ^ (a >>> 27)) * 0x94d049bb133111ebL
      ((((b ^ (b >>> 31)) >>> 1) % bound).toInt, next)

    /** Deterministically shuffles `items` using Fisher-Yates from the last index down. */
    def shuffle[A](items: Vector[A]): (Vector[A], RngState) =
      items.indices.reverse.foldLeft((items, state)) { case ((acc, rng), i) =>
        val (j, next) = rng.nextInt(i + 1)
        (acc.updated(i, acc(j)).updated(j, acc(i)), next)
      }
