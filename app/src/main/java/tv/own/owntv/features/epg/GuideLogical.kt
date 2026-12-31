package tv.own.owntv.features.epg

import tv.own.owntv.core.customize.SectionCustomizations
import tv.own.owntv.core.database.entity.EpgProgrammeEntity

/** The programme on [progs] at [atMs] (start inclusive, stop exclusive). */
internal fun guideProgrammeAt(progs: List<EpgProgrammeEntity>?, atMs: Long): EpgProgrammeEntity? =
    progs?.firstOrNull { atMs in it.startMs until it.stopMs }

/** The next programme on [progs] starting strictly after [afterMs]. */
internal fun guideNextProgramme(progs: List<EpgProgrammeEntity>, afterMs: Long): EpgProgrammeEntity? =
    progs.filter { it.startMs > afterMs }.minByOrNull { it.startMs }

/** Per-channel guide shift from logical-first customization keys (logical `ch:` then source variants/legacy). */
internal fun guideShiftMinutes(cust: SectionCustomizations, keys: List<String>, globalMinutes: Int): Int =
    keys.firstNotNullOfOrNull { cust.epgShifts[it]?.toIntOrNull() } ?: globalMinutes

/** Per-channel guide shift override, or null when the channel follows the global offset. */
internal fun guideShiftOverride(cust: SectionCustomizations, keys: List<String>): Int? =
    keys.firstNotNullOfOrNull { cust.epgShifts[it]?.toIntOrNull() }
