package ru.gr05307.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import ru.gr05307.database.MessageService
import ru.gr05307.database.UserService
import java.io.IOException
import java.net.InetSocketAddress
import java.nio.channels.AsynchronousServerSocketChannel

class AsyncServer(
    val port: Int,
    private val userService: UserService,
    private val messageService: MessageService,
) {

    private var serverSocket: AsynchronousServerSocketChannel? = null

    init{
        try {
            serverSocket = AsynchronousServerSocketChannel.open()
        } catch (e: IOException) {
            println(e.message)
        }
    }

    var isActive = false
        private set

    suspend fun start(){
        coroutineScope {
            launch(Dispatchers.IO) {
                serverSocket?.run{
                    bind(InetSocketAddress(port))
                    isActive = true
                    while (isActive) {
                        val socket = suspendCancellableCoroutine { continuation ->
                            accept(null, ActionCompletionHandler(continuation))
                        }
                        socket?.let{
                            println("Client connected")
                            AsyncConnectedClient(it, userService, messageService).start()
                        }
                    }
                }
            }
        }
    }
}
