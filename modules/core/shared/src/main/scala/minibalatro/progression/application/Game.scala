package minibalatro.progression.application

import minibalatro.progression.domain.*

final case class SaveFailed(reason: String)

trait RunRepository:
  def load(): Either[String, Option[Run]]
  def save(run: Run): Either[SaveFailed, Unit]

final class Game(val repo: RunRepository):
  def open(seed: => Long): (Run, Option[String])                     = ???
  def act(run: Run, move: Move): Either[MoveError | SaveFailed, Run] = ???
