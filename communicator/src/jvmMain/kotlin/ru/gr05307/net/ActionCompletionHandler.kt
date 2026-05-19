package ru.gr05307.net

import java.nio.channels.CompletionHandler
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ActionCompletionHandler<R, A>(private val c: Continuation<R?>) : CompletionHandler<R, A?> {
    override fun completed(result: R?, attachment: A?) {
        c.resume(result)
    }

    override fun failed(exc: Throwable, attachment: A?) {
        c.resumeWithException(exc)
    }
}
