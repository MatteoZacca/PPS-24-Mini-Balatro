/*
 * Mini-Balatro - A cross-platform Scala 3 roguelike poker deckbuilder.
 * Copyright (C) 2026 Matteo Zaccarini, Yosberto Baro, Eleonora Falconi
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package minibalatro.scoring.domain

import minibalatro.shared.*

extension (rank: Rank)
  /** Chips base del rango (FR-S02): `2..10` = valore, `J`/`Q`/`K` = `10`, `A` = `11`. */
  def chips: Int = rank match
    case Rank.Ace                           => 11
    case Rank.King | Rank.Queen | Rank.Jack => 10
    case other                              => other.ordinal + 2

/** Mani di poker riconosciute da [[Scoring.classify]], con Chips e Mult base (FR-S03). */
enum PokerHand(val baseChips: Int, val baseMult: Int):
  case HighCard      extends PokerHand(5, 1)
  case Pair          extends PokerHand(10, 2)
  case TwoPair       extends PokerHand(20, 2)
  case ThreeOfAKind  extends PokerHand(30, 3)
  case Straight      extends PokerHand(30, 4)
  case Flush         extends PokerHand(35, 4)
  case FullHouse     extends PokerHand(40, 4)
  case FourOfAKind   extends PokerHand(60, 7)
  case StraightFlush extends PokerHand(100, 8)
  case RoyalFlush    extends PokerHand(100, 8)

/** Input di una mossa per [[Scoring.play]] e [[Scoring.discard]]: 1..5 carte distinte, carte in
  * mano e budget prima della mossa (`handsRemaining == 1` indica l'ultima giocata del Blind).
  */
final case class ScoringInput(
    playedCards: Vector[Card],
    heldCards: Vector[Card],
    handsRemaining: Int,
    discardsRemaining: Int
)

/** Tag di fase usato a compile-time per vietare combinazioni illegali nelle [[Rule]]. */
sealed trait RulePhase

/** Gerarchia delle fasi usata da [[Trigger]], [[Condition]], [[Amount]] ed [[Effect]]. */
object RulePhase:
  /** Fasi di una giocata (`play`) con mano classificata e score corrente. */
  sealed trait Scoring extends RulePhase

  /** Fasi con una carta attiva (`CardScored` o `CardHeld`). */
  sealed trait HasCard extends Scoring

  final class HandPlayed private () extends Scoring
  final class CardScored private () extends HasCard
  final class CardHeld private ()   extends HasCard
  final class EndOfHand private ()  extends Scoring
  final class Discarded private ()  extends RulePhase

/** Momento in cui una regola di un [[Joker]] può scattare (FR-S04), tipato per [[RulePhase]]. */
enum Trigger[P <: RulePhase]:
  case HandPlayed     extends Trigger[RulePhase.HandPlayed]
  case CardScored     extends Trigger[RulePhase.CardScored]
  case CardHeld       extends Trigger[RulePhase.CardHeld]
  case EndOfHand      extends Trigger[RulePhase.EndOfHand]
  case CardsDiscarded extends Trigger[RulePhase.Discarded]

/** Condizione di una regola (FR-S05), controvariante in `P` così una condizione su una fase
  * generale vale nelle sue sotto-fasi ed è rifiutata altrove.
  */
enum Condition[-P <: RulePhase]:
  case Always                        extends Condition[RulePhase]
  case HandIn(hands: Set[PokerHand]) extends Condition[RulePhase.Scoring]
  case MaxPlayedCards(max: Int)      extends Condition[RulePhase.Scoring]
  case LastHand                      extends Condition[RulePhase.Scoring]
  case CardSuit(suit: Suit)          extends Condition[RulePhase.HasCard]
  case CardRankIn(ranks: Set[Rank])  extends Condition[RulePhase.HasCard]
  case LowestHeldCard                extends Condition[RulePhase.CardHeld]

/** Quantità intera per `+Chips` e `+Mult` (`CardChipsTimes` compila solo su [[RulePhase.HasCard]]).
  */
enum Amount[-P <: RulePhase.Scoring]:
  case Fixed(value: Int)           extends Amount[RulePhase.Scoring]
  case PerDiscard(each: Int)       extends Amount[RulePhase.Scoring]
  case CardChipsTimes(factor: Int) extends Amount[RulePhase.HasCard]
  case Counter                     extends Amount[RulePhase.Scoring]

/** Effetto di una regola: Chips/Mult compilano solo su [[RulePhase.Scoring]], `CounterAdd` anche su
  * [[RulePhase.Discarded]].
  */
enum Effect[-P <: RulePhase]:
  case AddChips[Q <: RulePhase.Scoring](amount: Amount[Q]) extends Effect[Q]
  case AddMult[Q <: RulePhase.Scoring](amount: Amount[Q])  extends Effect[Q]
  case TimesMult(factor: Double)                           extends Effect[RulePhase.Scoring]
  case CounterAdd(delta: Int)                              extends Effect[RulePhase]

/** Regola di un [[Joker]] che lega [[Trigger]], [[Condition]] ed [[Effect]] alla stessa
  * [[RulePhase]].
  */
enum Rule:
  def effect: Effect[?]
  case ForPhase[P <: RulePhase](on: Trigger[P], when: Condition[P], effect: Effect[P])

object Rule:
  /** Costruisce una [[Rule]] verificando a compile-time la compatibilità di fase. */
  def apply[P <: RulePhase](on: Trigger[P], when: Condition[P], effect: Effect[P]): Rule =
    ForPhase(on, when, effect)

/** Joker con elenco ordinato di regole e contatore interno `>= 0` (altrimenti
  * `IllegalArgumentException`).
  */
final case class Joker(id: JokerId, name: String, rules: List[Rule], counter: Int = 0):
  require(counter >= 0, s"expected non-negative counter, got $counter")

  /** `true` se almeno una regola legge o modifica il contatore interno (es. Green Joker). */
  def hasCounter: Boolean = rules
    .map(_.effect)
    .exists:
      case Effect.CounterAdd(_)                                             => true
      case Effect.AddChips(Amount.Counter) | Effect.AddMult(Amount.Counter) => true
      case _                                                                => false

/** Origine di uno [[Step]] nella traccia di punteggio. */
enum Source:
  case Base(hand: PokerHand)
  case Scored(card: Card)
  case Fired(joker: JokerId, card: Option[Card])

/** Singolo passo della traccia di calcolo con `chips` e `mult` subito dopo l'evento. */
final case class Step(source: Source, chips: Int, mult: Double):
  /** Prodotto `floor(chips * mult)` arrotondato per difetto, mai negativo (FR-S04). */
  def total: Long = math.max(0L, math.floor(chips.toDouble * mult).toLong)

/** Risultato di [[Scoring.play]]: punti finali, traccia non vuota e Joker aggiornati. */
final case class ScoringResult(points: Long, trace: Vector[Step], jokers: Vector[Joker])

/** Motore di classificazione e calcolo punteggio (FR-S03, FR-S04). */
object Scoring:
  private given Ordering[Rank] = Ordering.by(_.ordinal)

  // Scala bassa A-2-3-4-5: l'Asso ha ordinal 12, quindi non passa last - head == 4.
  private val WheelRanks = Vector(Rank.Two, Rank.Three, Rank.Four, Rank.Five, Rank.Ace)
  private val RoyalRanks = Vector(Rank.Ten, Rank.Jack, Rank.Queen, Rank.King, Rank.Ace)

  private def requireValidCards(cards: Vector[Card]): Unit =
    require(cards.nonEmpty && cards.size <= 5, s"expected 1..5 cards, got ${cards.size}")
    require(cards.distinct.size == cards.size, "expected distinct cards")

  private def isStraight(distinctSortedRanks: Vector[Rank]): Boolean =
    distinctSortedRanks.size == 5 &&
      (distinctSortedRanks.last.ordinal - distinctSortedRanks.head.ordinal == 4 ||
        distinctSortedRanks == WheelRanks)

  /** Classifica la [[PokerHand]] migliore e isola le sole carte che fanno punti nell'ordine giocato
    * (1..5 carte distinte, altrimenti `IllegalArgumentException`).
    */
  def classify(cards: Vector[Card]): (PokerHand, Vector[Card]) =
    requireValidCards(cards)
    // Traccia dati: QH 2C QS QD QC -> counts = Map(Q -> 4, 2 -> 1) -> pattern = List(4, 1)
    val counts        = cards.groupMapReduce(_.rank)(_ => 1)(_ + _)
    val pattern       = counts.values.toList.sorted(using Ordering[Int].reverse)
    val distinctRanks = counts.keys.toVector.sorted
    val flush         = cards.size == 5 && cards.forall(_.suit == cards.head.suit)
    val straight      = isStraight(distinctRanks)
    val hand          = (flush, straight, pattern) match
      case (true, true, _) if distinctRanks == RoyalRanks => PokerHand.RoyalFlush
      case (true, true, _)                                => PokerHand.StraightFlush
      case (_, _, 4 :: _)                                 => PokerHand.FourOfAKind
      case (_, _, 3 :: 2 :: Nil)                          => PokerHand.FullHouse
      case (true, _, _)                                   => PokerHand.Flush
      case (_, true, _)                                   => PokerHand.Straight
      case (_, _, 3 :: _)                                 => PokerHand.ThreeOfAKind
      case (_, _, 2 :: 2 :: _)                            => PokerHand.TwoPair
      case (_, _, 2 :: _)                                 => PokerHand.Pair
      case _                                              => PokerHand.HighCard
    // Scarta i kicker: su Pair/TwoPair/ThreeOfAKind/FourOfAKind contano solo le carte con conteggio >= 2.
    val scoringCards = hand match
      case PokerHand.HighCard =>
        Vector(cards.maxBy(_.rank))
      case PokerHand.Pair | PokerHand.TwoPair | PokerHand.ThreeOfAKind | PokerHand.FourOfAKind =>
        cards.filter(c => counts(c.rank) >= 2)
      case PokerHand.Straight | PokerHand.Flush | PokerHand.FullHouse | PokerHand.StraightFlush |
          PokerHand.RoyalFlush =>
        cards
    (hand, scoringCards)

  // Evento tipato corrente: invariante in P così il match fissa la fase esatta senza cast.
  private enum Event[P <: RulePhase]:
    case HandPlayed(hand: PokerHand)             extends Event[RulePhase.HandPlayed]
    case CardScored(hand: PokerHand, card: Card) extends Event[RulePhase.CardScored]
    case CardHeld(hand: PokerHand, card: Card, isLowestHeld: Boolean)
        extends Event[RulePhase.CardHeld]
    case EndOfHand(hand: PokerHand) extends Event[RulePhase.EndOfHand]
    case CardsDiscarded             extends Event[RulePhase.Discarded]

    def activeCard: Option[Card] = this match
      case CardScored(_, c)  => Some(c)
      case CardHeld(_, c, _) => Some(c)
      case _                 => None

  // Estrattori totali garantiti dal tipo di fase (nessun Option né ramo morto).
  private def eventHand[P <: RulePhase.Scoring](event: Event[P]): PokerHand = event match
    case Event.HandPlayed(h)     => h
    case Event.CardScored(h, _)  => h
    case Event.CardHeld(h, _, _) => h
    case Event.EndOfHand(h)      => h

  private def eventCard[P <: RulePhase.HasCard](event: Event[P]): Card = event match
    case Event.CardScored(_, c)  => c
    case Event.CardHeld(_, c, _) => c

  // Una sola fonte di verità non vuota per tipo: Chips e Mult correnti stanno sempre in `current`.
  private final case class EvalState(
      earlier: Vector[Step],
      current: Step,
      jokers: Vector[Joker]
  ):
    def chips: Int                                                        = current.chips
    def mult: Double                                                      = current.mult
    def trace: Vector[Step]                                               = earlier :+ current
    def append(step: Step, nextJokers: Vector[Joker] = jokers): EvalState =
      EvalState(earlier :+ current, step, nextJokers)

  // Mini State monad (come Control.Monad.State in Haskell) per comporre le 4 fasi in un for.
  private final case class State[S, A](run: S => (S, A)):
    def map[B](f: A => B): State[S, B] = State: s =>
      val (next, a) = run(s)
      (next, f(a))
    def flatMap[B](f: A => State[S, B]): State[S, B] = State: s =>
      val (next, a) = run(s)
      f(a).run(next)

  private object State:
    def modify[S](f: S => S): State[S, Unit] = State(s => (f(s), ()))
    def traverse[S, A](items: Seq[A])(f: A => State[S, Unit]): State[S, Unit] =
      items.foldLeft(modify[S](identity)): (program, item) =>
        program.flatMap(_ => f(item))

  // Allinea staticamente il Trigger di una Rule con l'Event corrente senza cast.
  private def matchRule[P <: RulePhase](
      rule: Rule,
      event: Event[P]
  ): Option[(Condition[P], Effect[P])] =
    (rule, event) match
      case (Rule.ForPhase(Trigger.HandPlayed, when, effect), _: Event.HandPlayed) =>
        Some((when, effect))
      case (Rule.ForPhase(Trigger.CardScored, when, effect), _: Event.CardScored) =>
        Some((when, effect))
      case (Rule.ForPhase(Trigger.CardHeld, when, effect), _: Event.CardHeld) =>
        Some((when, effect))
      case (Rule.ForPhase(Trigger.EndOfHand, when, effect), _: Event.EndOfHand) =>
        Some((when, effect))
      case (Rule.ForPhase(Trigger.CardsDiscarded, when, effect), Event.CardsDiscarded) =>
        Some((when, effect))
      case _ => None

  private def matches[P <: RulePhase](
      cond: Condition[P],
      event: Event[P],
      input: ScoringInput
  ): Boolean = cond match
    case Condition.Always              => true
    case Condition.HandIn(hands)       => hands.contains(eventHand(event))
    case Condition.MaxPlayedCards(max) => input.playedCards.size <= max
    case Condition.LastHand            => input.handsRemaining == 1
    case Condition.CardSuit(suit)      => eventCard(event).suit == suit
    case Condition.CardRankIn(ranks)   => ranks.contains(eventCard(event).rank)
    case Condition.LowestHeldCard      =>
      event match
        case Event.CardHeld(_, _, isLowest) => isLowest

  private def resolveAmount[P <: RulePhase.Scoring](
      amount: Amount[P],
      joker: Joker,
      event: Event[P],
      input: ScoringInput
  ): Int = amount match
    case Amount.Fixed(value)           => value
    case Amount.PerDiscard(each)       => each * input.discardsRemaining
    case Amount.CardChipsTimes(factor) => eventCard(event).rank.chips * factor
    case Amount.Counter                => joker.counter

  // Clamp unico del contatore >= 0, condiviso tra play e discard.
  private def updateCounter(joker: Joker, delta: Int): Joker =
    val nextCounter = math.max(0, joker.counter + delta)
    if nextCounter == joker.counter then joker else joker.copy(counter = nextCounter)

  // Applica un effetto al Joker in posizione index: clamp >= 0 e Step solo se cambia qualcosa.
  private def applyRule[P <: RulePhase.Scoring](
      state: EvalState,
      index: Int,
      effect: Effect[P],
      event: Event[P],
      input: ScoringInput
  ): EvalState =
    val joker                          = state.jokers(index)
    val (rawChips, rawMult, nextJoker) = effect match
      case Effect.AddChips(amount) =>
        (state.chips + resolveAmount(amount, joker, event, input), state.mult, joker)
      case Effect.AddMult(amount) =>
        (state.chips, state.mult + resolveAmount(amount, joker, event, input), joker)
      case Effect.TimesMult(factor) =>
        (state.chips, state.mult * factor, joker)
      case Effect.CounterAdd(delta) =>
        (state.chips, state.mult, updateCounter(joker, delta))
    val nextChips = math.max(0, rawChips)
    val nextMult  = math.max(0.0, rawMult)
    if nextChips == state.chips && nextMult == state.mult && nextJoker.counter == joker.counter then
      state
    else
      val updatedJokers =
        if nextJoker.counter == joker.counter then state.jokers
        else state.jokers.updated(index, nextJoker)
      state.append(
        Step(Source.Fired(joker.id, event.activeCard), nextChips, nextMult),
        updatedJokers
      )

  private def fire[P <: RulePhase.Scoring](
      event: Event[P],
      input: ScoringInput
  ): State[EvalState, Unit] =
    State.modify: initial =>
      initial.jokers.indices.foldLeft(initial): (state, index) =>
        state
          .jokers(index)
          .rules
          .foldLeft(state): (cur, rule) =>
            matchRule(rule, event) match
              case Some((cond, effect)) if matches(cond, event, input) =>
                applyRule(cur, index, effect, event, input)
              case _ => cur

  private def scoreCard(hand: PokerHand, card: Card, input: ScoringInput): State[EvalState, Unit] =
    for
      _ <- State.modify[EvalState]: state =>
        state.append(Step(Source.Scored(card), state.chips + card.rank.chips, state.mult))
      _ <- fire(Event.CardScored(hand, card), input)
    yield ()

  // Raised Fist: (ordinal minimo, -indice) sceglie la carta più a destra tra quelle di rango minimo.
  private def rightmostLowestHeldIndex(heldCards: Vector[Card]): Option[Int] =
    heldCards.indices.minByOption(i => (heldCards(i).rank.ordinal, -i))

  /** Valuta una giocata nelle 4 fasi (FR-S04) con Joker da sinistra a destra e clamp `>= 0` dopo
    * ogni regola. Emette uno [[Step]] solo se cambia Chips, Mult o contatore. Richiede 1..5 carte
    * distinte, `handsRemaining >= 1` e `discardsRemaining >= 0`.
    */
  def play(input: ScoringInput, jokers: Vector[Joker]): ScoringResult =
    require(input.handsRemaining >= 1 && input.discardsRemaining >= 0, "invalid budgets")
    val (hand, scoringCards) = classify(input.playedCards)
    val lowestHeldIdx        = rightmostLowestHeldIndex(input.heldCards)
    val pipeline             =
      for
        _ <- fire(Event.HandPlayed(hand), input)
        _ <- State.traverse(scoringCards)(scoreCard(hand, _, input))
        _ <- State.traverse(input.heldCards.zipWithIndex): (card, idx) =>
          fire(Event.CardHeld(hand, card, lowestHeldIdx.contains(idx)), input)
        _ <- fire(Event.EndOfHand(hand), input)
      yield ()
    val base            = Step(Source.Base(hand), hand.baseChips, hand.baseMult.toDouble)
    val (finalState, _) = pipeline.run(EvalState(Vector.empty, base, jokers))
    ScoringResult(finalState.current.total, finalState.trace, finalState.jokers)

  /** Aggiorna i contatori dei Joker (`>= 0`) su uno scarto, senza punti né traccia. Richiede 1..5
    * carte distinte, `handsRemaining >= 1` e `discardsRemaining >= 1`.
    */
  def discard(input: ScoringInput, jokers: Vector[Joker]): Vector[Joker] =
    requireValidCards(input.playedCards)
    require(input.handsRemaining >= 1 && input.discardsRemaining >= 1, "invalid budgets")
    jokers.map: initial =>
      initial.rules.foldLeft(initial): (joker, rule) =>
        matchRule(rule, Event.CardsDiscarded) match
          case Some((cond, effect)) if matches(cond, Event.CardsDiscarded, input) =>
            effect match
              case Effect.CounterAdd(delta) => updateCounter(joker, delta)
          case _ => joker

/** Catalogo dei Joker e risoluzione dei nomi leggibili. */
object Jokers:
  /** Catalogo completo dei 12 Joker (popolato nella prossima PR insieme al DSL, FR-S05). */
  def all: Vector[Joker] = Vector.empty

  /** Nome leggibile per [[minibalatro.shared.JokerId]], oppure `id.value` se assente in [[all]]. */
  def name(id: JokerId): String = all.find(_.id == id).map(_.name).getOrElse(id.value)
