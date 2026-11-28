package com.digitaldiscipline.coach.data.mapper

/**
 * Unidirectional mapping contract used to translate local persistence entities and
 * preferences models into pure domain models (and vice versa).
 */
fun interface Mapper<in Input, out Output> {
    fun map(input: Input): Output
}
