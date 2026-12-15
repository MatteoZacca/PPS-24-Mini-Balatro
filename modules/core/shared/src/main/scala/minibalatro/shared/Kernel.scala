package minibalatro.shared

/** The four standard playing-card suits (FR-S02). */
enum Suit:
  case Spades, Hearts, Clubs, Diamonds

/** The thirteen playing-card ranks in ascending game order: `2 < 3 < ... < K < A` (FR-S02). */
enum Rank:
  case Two, Three, Four, Five, Six, Seven, Eight, Nine, Ten, Jack, Queen, King, Ace

/** One of the 52 unique cards in the standard deck. Without deck edits, rank and suit uniquely
  * identify a card.
  */
final case class Card(rank: Rank, suit: Suit)

/** The three sequential Blinds of an Ante (FR-S01). */
enum BlindType:
  case Small, Big, Boss

/** Stable identifier of a Joker (FR-S05), used in saves so renaming display text never breaks
  * persistence.
  */
final case class JokerId(value: String)
