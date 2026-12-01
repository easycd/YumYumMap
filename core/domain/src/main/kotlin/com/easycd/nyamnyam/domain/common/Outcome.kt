package com.easycd.nyamnyam.domain.common

/** 실패할 수 있는 일의 결과. 예외를 던지지 않고 값으로 돌려준다. */
sealed interface Outcome<out T> {
    data class Ok<T>(
        val value: T,
    ) : Outcome<T>

    data class Fail(
        val error: AppError,
    ) : Outcome<Nothing>

    fun getOrNull(): T? = (this as? Ok)?.value

    fun errorOrNull(): AppError? = (this as? Fail)?.error
}

inline fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> =
    when (this) {
        is Outcome.Ok -> Outcome.Ok(transform(value))
        is Outcome.Fail -> this
    }

inline fun <T, R> Outcome<T>.then(next: (T) -> Outcome<R>): Outcome<R> =
    when (this) {
        is Outcome.Ok -> next(value)
        is Outcome.Fail -> this
    }
