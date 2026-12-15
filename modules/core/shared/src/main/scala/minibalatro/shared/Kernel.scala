package minibalatro.shared

enum Suit:
  case Spades, Hearts, Clubs, Diamonds

enum Rank:
  case Two, Three, Four, Five, Six, Seven, Eight, Nine, Ten, Jack, Queen, King, Ace

final case class Card(rank: Rank, suit: Suit)

enum BlindType:
  case Small, Big, Boss

final case class JokerId(value: String)
