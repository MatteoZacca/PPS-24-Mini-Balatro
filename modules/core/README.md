# core

Code shared by the JVM app and the browser app. Sources are in `shared/src/main/scala/minibalatro`.

The first folder level is the bounded context, the second is the ring of the architecture.

```
shared/                 shared kernel: ids, RngState, Dollars, Rank, Suit, Card, PokerHand, BlindType
scoring/
  domain/               poker hand detection, chips and mult, joker rules
  presentation/         json codecs, views
encounter/
  domain/               one blind: draw pile, held hand, discard pile, hands and discards left
  presentation/
economy/
  domain/               prices, cash out, shop offers
  presentation/
progression/
  domain/               the Run aggregate: phase, ante, money, owned jokers
  application/          use cases and ports (RunRepository), every player action enters here
  presentation/         json codec of the saved run, views
```

Adapters (file storage, localStorage, CLI, Laminar) are not here, they are in `jvm-app` and `js-app`.

## Rules

`jvm/src/test/scala/minibalatro/ArchitectureTest.scala` reads the imports of these sources and
fails when one of the rules is broken.

- A context uses only the contexts the context map allows. The table is `allowed` in the test.
  To change a relation, change the table in the same PR.
- Dependencies point inward: `domain` uses no other ring, `application` uses `domain`,
  `presentation` uses both.
- Only `presentation` uses uPickle.
