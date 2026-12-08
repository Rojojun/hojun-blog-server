package com.rojojun.blog.common

import arrow.core.Either

fun interface CommandToModel<
        C: Command,
        Err,
        E: DataEntity,
>  {
    operator fun invoke(command: C): Either<Err, E>
}

fun interface ModelToResponse<
        E: DataEntity,
        R: Response
> {
    operator fun invoke(persistenceEntity: E): R
}