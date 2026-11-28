package com.digitaldiscipline.coach.domain.usecase

import kotlinx.coroutines.flow.Flow

/**
 * Base contracts for Clean Architecture domain use cases.
 */
interface SuspendUseCase<in Params, out Result> {
    suspend operator fun invoke(params: Params): Result
}

interface NoParamSuspendUseCase<out Result> {
    suspend operator fun invoke(): Result
}

interface FlowUseCase<in Params, out Result> {
    operator fun invoke(params: Params): Flow<Result>
}

interface NoParamFlowUseCase<out Result> {
    operator fun invoke(): Flow<Result>
}
