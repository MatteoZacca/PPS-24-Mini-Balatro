package minibalatro.progression.application

import minibalatro.progression.domain.*

/** Failure returned by a storage adapter when saving a Run fails. */
final case class SaveFailed(reason: String)

/** Secondary port for Run persistence (FR-U12). Implemented by JSON file storage on JVM and
  * `localStorage` in JS.
  */
trait RunRepository:
  /** Loads and validates the stored Run; `Right(None)` when no save exists; `Left(reason)` when
    * unreadable or invalid.
    */
  def load(): Either[String, Option[Run]]

  /** Persists the complete Run atomically. */
  def save(run: Run): Either[SaveFailed, Unit]

/** Primary port and single entry point for both platform adapters (CLI and browser). */
final class Game(val repo: RunRepository):
  /** Opens the saved Run or starts a new one using `seed`, returning an optional warning if an
    * unusable save was found.
    */
  def open(seed: => Long): (Run, Option[String]) = ???

  /** Applies `move` to `run` and saves the result; returns the new Run only if both succeed. */
  def act(run: Run, move: Move): Either[MoveError | SaveFailed, Run] = ???
