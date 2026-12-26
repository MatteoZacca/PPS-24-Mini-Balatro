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
  /** Chips base di ogni rango (FR-S02): `2..10` valgono il numero, `J`/`Q`/`K` valgono `10`, `A`
    * vale `11`.
    */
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

/** Dati di una mossa passati da `Encounter` a [[Scoring.play]] o [[Scoring.discard]].
  *
  * @param playedCards
  *   da 1 a 5 carte distinte giocate (in `play`) o scartate (in `discard`), nell'ordine del
  *   giocatore.
  * @param heldCards
  *   carte rimaste in mano dopo la scelta, da sinistra a destra.
  * @param handsRemaining
  *   giocate rimaste prima della mossa (`1` indica l'ultima giocata del Blind).
  * @param discardsRemaining
  *   scarti rimasti prima della mossa.
  */
final case class ScoringInput(
    playedCards: Vector[Card],
    heldCards: Vector[Card],
    handsRemaining: Int,
    discardsRemaining: Int
)

/** Tag di tipo che rappresenta la fase di una regola, per vietare combinazioni illegali a
  * compile-time.
  */
sealed trait RulePhase

/** Gerarchia delle fasi usata da [[Trigger]], [[Condition]], [[Amount]] ed [[Effect]]. */
object RulePhase:
  /** Fasi di una giocata (`play`), in cui esistono una mano classificata e uno score corrente. */
  sealed trait Scoring extends RulePhase

  /** Fasi legate a una singola carta attiva (`CardScored` o `CardHeld`). */
  sealed trait HasCard extends Scoring

  /** Subito dopo la classificazione della mano, prima dello scoring delle carte. */
  final class HandPlayed private () extends Scoring

  /** Su ciascuna carta che fa punti, subito dopo l'aggiunta dei suoi Chips. */
  final class CardScored private () extends HasCard

  /** Su ciascuna carta rimasta in mano durante la giocata. */
  final class CardHeld private () extends HasCard

  /** A fine mano, sui Joker indipendenti da sinistra a destra. */
  final class EndOfHand private () extends Scoring

  /** Su uno scarto (`discard`): non esiste una mano né uno score, solo aggiornamenti di contatore.
    */
  final class Discarded private () extends RulePhase

/** Momento in cui una regola di un [[Joker]] può scattare (FR-S04), indicizzato dalla sua
  * [[RulePhase]].
  */
enum Trigger[P <: RulePhase]:
  case HandPlayed     extends Trigger[RulePhase.HandPlayed]
  case CardScored     extends Trigger[RulePhase.CardScored]
  case CardHeld       extends Trigger[RulePhase.CardHeld]
  case EndOfHand      extends Trigger[RulePhase.EndOfHand]
  case CardsDiscarded extends Trigger[RulePhase.Discarded]

/** Condizione tipata su una regola (copre tutti i 12 Joker di FR-S05).
  *
  * Controvariante in `P`: una condizione definita su una fase generale (es. [[RulePhase.HasCard]])
  * si applica alle sue sotto-fasi (`CardScored`, `CardHeld`) ed è rifiutata dal compilatore
  * altrove.
  */
enum Condition[-P <: RulePhase]:
  case Always                        extends Condition[RulePhase]
  case HandIn(hands: Set[PokerHand]) extends Condition[RulePhase.Scoring]
  case MaxPlayedCards(max: Int)      extends Condition[RulePhase.Scoring]
  case LastHand                      extends Condition[RulePhase.Scoring]
  case CardSuit(suit: Suit)          extends Condition[RulePhase.HasCard]
  case CardRankIn(ranks: Set[Rank])  extends Condition[RulePhase.HasCard]
  case LowestHeldCard                extends Condition[RulePhase.CardHeld]

/** Quantità intera usata da [[Effect.AddChips]] e [[Effect.AddMult]].
  *
  * `CardChipsTimes` compila solo su [[RulePhase.HasCard]] (`CardScored` o `CardHeld`).
  */
enum Amount[-P <: RulePhase.Scoring]:
  case Fixed(value: Int)           extends Amount[RulePhase.Scoring]
  case PerDiscard(each: Int)       extends Amount[RulePhase.Scoring]
  case CardChipsTimes(factor: Int) extends Amount[RulePhase.HasCard]
  case Counter                     extends Amount[RulePhase.Scoring]

/** Effetto di una regola: modifiche a Chips/Mult compilano solo su [[RulePhase.Scoring]], mentre
  * `CounterAdd` compila sia in giocata sia in scarto ([[RulePhase.Discarded]]).
  */
enum Effect[-P <: RulePhase]:
  case AddChips[Q <: RulePhase.Scoring](amount: Amount[Q]) extends Effect[Q]
  case AddMult[Q <: RulePhase.Scoring](amount: Amount[Q])  extends Effect[Q]
  case TimesMult(factor: Double)                           extends Effect[RulePhase.Scoring]
  case CounterAdd(delta: Int)                              extends Effect[RulePhase]

/** Regola di un [[Joker]] che lega [[Trigger]], [[Condition]] ed [[Effect]] alla stessa
  * [[RulePhase]] a compile-time.
  */
enum Rule:
  /** Effetto associato alla regola, indipendentemente dalla fase. */
  def effect: Effect[?]
  case ForPhase[P <: RulePhase](on: Trigger[P], when: Condition[P], effect: Effect[P])

/** Costruttore principale di [[Rule]]. */
object Rule:
  /** Costruisce una regola garantendo a compile-time che trigger, condizione ed effetto
    * appartengano a fasi compatibili.
    */
  def apply[P <: RulePhase](on: Trigger[P], when: Condition[P], effect: Effect[P]): Rule =
    ForPhase(on, when, effect)

/** Joker posseduto dal giocatore, con elenco ordinato di regole e contatore interno `>= 0`.
  *
  * @throws IllegalArgumentException
  *   se `counter < 0`.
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

/** Singolo passo della traccia di calcolo, con i valori di `chips` e `mult` subito dopo l'evento.
  */
final case class Step(source: Source, chips: Int, mult: Double):
  /** Prodotto `floor(chips * mult)` arrotondato per difetto, mai negativo (FR-S04). */
  def total: Long = math.max(0L, math.floor(chips.toDouble * mult).toLong)

/** Risultato completo di [[Scoring.play]]: punti assegnati, traccia non vuota e Joker con contatori
  * aggiornati.
  */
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

  /** Classifica la mano migliore e isola le sole carte che fanno punti, mantenendo l'ordine
    * giocato.
    *
    * @param cards
    *   da 1 a 5 carte distinte, nell'ordine selezionato dal giocatore (garantito da `Encounter`).
    * @return
    *   la [[PokerHand]] migliore (FR-S03) e il sottoinsieme di carte che contribuiscono allo
    *   scoring, senza kicker.
    * @throws IllegalArgumentException
    *   se `cards` è vuoto, contiene più di 5 carte o contiene duplicati.
    */
  def classify(cards: Vector[Card]): (PokerHand, Vector[Card]) =
    requireValidCards(cards)
    // Traccia dati: QH 2C QS QD QC -> counts = Map(Q -> 4, 2 -> 1) -> pattern = List(4, 1)
    // 4 :: _ = un rango ripetuto 4 volte, 3 :: 2 :: Nil = Full House.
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

  // Evento tipato corrente: ogni caso porta solo i dati validi per la propria RulePhase.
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
      case (Rule.ForPhase(Trigger.HandPlayed, w, e), _: Event.HandPlayed)      => Some((w, e))
      case (Rule.ForPhase(Trigger.CardScored, w, e), _: Event.CardScored)      => Some((w, e))
      case (Rule.ForPhase(Trigger.CardHeld, w, e), _: Event.CardHeld)          => Some((w, e))
      case (Rule.ForPhase(Trigger.EndOfHand, w, e), _: Event.EndOfHand)        => Some((w, e))
      case (Rule.ForPhase(Trigger.CardsDiscarded, w, e), Event.CardsDiscarded) => Some((w, e))
      case _                                                                   => None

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

  /** Valuta una giocata attraverso le 4 fasi ordinate (FR-S04): base della mano e `HandPlayed`,
    * carte che fanno punti (`Scored` + `CardScored`), carte rimaste in mano (`CardHeld`) e Joker
    * indipendenti (`EndOfHand`).
    *
    * I Joker sono valutati da sinistra a destra e le loro regole nell'ordine dichiarato. Chips e
    * Mult sono limitati a `>= 0` dopo ogni regola. Ogni regola produce uno [[Step]] nella traccia
    * solo se modifica almeno uno tra Chips, Mult o contatore del Joker.
    *
    * @param input
    *   carte giocate (1..5 distinte), carte in mano e budget prima della giocata (`handsRemaining
    *   >= 1`, `discardsRemaining >= 0`).
    * @param jokers
    *   Joker posseduti nel loro ordine posizionale.
    * @return
    *   punti finali (`trace.last.total`), traccia passo-passo e Joker con contatori aggiornati.
    * @throws IllegalArgumentException
    *   se le carte giocate o i budget violano le precondizioni.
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

  /** Applica gli effetti di uno scarto ai contatori dei Joker posseduti (nessun punto né traccia).
    *
    * @param input
    *   carte scartate (1..5 distinte), carte rimaste in mano e budget prima dello scarto
    *   (`handsRemaining >= 1`, `discardsRemaining >= 1`).
    * @param jokers
    *   Joker posseduti nel loro ordine posizionale.
    * @return
    *   i Joker aggiornati con i contatori mai negativi (`>= 0`).
    * @throws IllegalArgumentException
    *   se le carte scartate o i budget violano le precondizioni.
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

/** Catalogo dei Joker e risoluzione dei nomi leggibili per la presentazione. */
object Jokers:
  /** Catalogo completo dei 12 Joker (popolato nella prossima PR insieme al DSL, FR-S05). */
  def all: Vector[Joker] = Vector.empty

  /** Nome leggibile di un Joker dato il suo [[minibalatro.shared.JokerId]], oppure `id.value` se
    * non presente in [[all]].
    */
  def name(id: JokerId): String = all.find(_.id == id).map(_.name).getOrElse(id.value)
