package ru.gr05307

import kotlinx.coroutines.runBlocking
import ru.gr05307.net.AsyncServer

class MainViewModel(
    val server: AsyncServer,
) {
    fun start() = runBlocking {
        server.start()
    }
}