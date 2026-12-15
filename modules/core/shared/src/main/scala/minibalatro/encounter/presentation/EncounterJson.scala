package minibalatro.encounter.presentation

import minibalatro.encounter.domain.*
import upickle.default.*

/** JSON codec owned by Encounter (presentation ring only). */
object EncounterJson:
  given ReadWriter[Encounter] = ???
