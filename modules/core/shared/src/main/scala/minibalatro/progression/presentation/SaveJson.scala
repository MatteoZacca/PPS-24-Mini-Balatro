package minibalatro.progression.presentation

import minibalatro.progression.domain.*

/** Anti-corruption layer for JSON save serialisation and validated reconstitution (FR-U12, FR-S07).
  */
object SaveJson:
  val version: Int = 1

  /** Serialises a [[Run]] with its schema version into a JSON string. */
  def write(run: Run): String = ???

  /** Parses a JSON string, checks schema version, and re-validates all domain invariants. */
  def read(json: String): Either[String, Run] = ???
