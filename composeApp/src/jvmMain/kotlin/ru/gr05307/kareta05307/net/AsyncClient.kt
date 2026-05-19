package ru.gr05307.kareta05307.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import ru.gr05307.net.ActionCompletionHandler
import ru.gr05307.net.AsyncCommunicator
import ru.gr05307.net.InfoType
import java.net.InetSocketAddress
import java.nio.channels.AsynchronousSocketChannel

class AsyncClient(
    host: String = "127.0.0.1",
    port: Int = 5307,
) {
    private val messageListeners: MutableList<(String, String, String?) -> Unit> = mutableListOf()
    private val historyListeners: MutableList<(String, String, String?) -> Unit> = mutableListOf()
    private val infoListeners: MutableList<(String, InfoType) -> Unit> = mutableListOf()
    private val usersListListeners: MutableList<(List<String>) -> Unit> = mutableListOf()
    private val unreadCountsListeners: MutableList<(Map<String, Int>) -> Unit> = mutableListOf()
    private val communicatorReady = CompletableDeferred<AsyncCommunicator>()
    private val socketChannel = AsynchronousSocketChannel.open()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var localUsername: String? = null

    private fun currentCommunicatorOrNull(): AsyncCommunicator? {
        if (!communicatorReady.isCompleted) {
            return null
        }
        return runCatching { communicatorReady.getCompleted() }.getOrNull()
    }

    val isActive: Boolean
        get() = currentCommunicatorOrNull()?.isActive ?: false


    init{
        scope.launch {
            suspendCancellableCoroutine { continuation ->
                socketChannel.connect(InetSocketAddress(host, port), null, ActionCompletionHandler(continuation))
            }
            val communicator = AsyncCommunicator(socketChannel)
            communicator.addDataListener { parseData(it) }
            communicatorReady.complete(communicator)
        }
    }

    fun addMessageListener(listener: (String, String, String?) -> Unit) {
        messageListeners.add(listener)
    }

    fun removeMessageListener(listener: (String, String, String?) -> Unit) {
        messageListeners.remove(listener)
    }

    fun addInfoListener(listener: (String, InfoType) -> Unit) {
        infoListeners.add(listener)
    }

    fun removeInfoListener(listener: (String, InfoType) -> Unit) {
        infoListeners.remove(listener)
    }

    fun addHistoryListener(listener: (String, String, String?) -> Unit) {
        historyListeners.add(listener)
    }

    fun removeHistoryListener(listener: (String, String, String?) -> Unit) {
        historyListeners.remove(listener)
    }

    fun addUsersListListener(listener: (List<String>) -> Unit) {
        usersListListeners.add(listener)
    }

    fun removeUsersListListener(listener: (List<String>) -> Unit) {
        usersListListeners.remove(listener)
    }

    fun addUnreadCountsListener(listener: (Map<String, Int>) -> Unit) {
        unreadCountsListeners.add(listener)
    }

    fun removeUnreadCountsListener(listener: (Map<String, Int>) -> Unit) {
        unreadCountsListeners.remove(listener)
    }

    fun sendRawData(data: String) {
        localUsername = data
        scope.launch {
            val communicator = communicatorReady.await()
            communicator.sendData(data)
        }
    }

    fun register(name: String, password: String) {
        localUsername = name
        scope.launch {
            val communicator = communicatorReady.await()
            communicator.sendData("${InfoType.REGISTER}:$name:$password")
        }
    }

    fun login(name: String, password: String) {
        localUsername = name
        scope.launch {
            val communicator = communicatorReady.await()
            communicator.sendData("${InfoType.LOGIN}:$name:$password")
        }
    }

    fun sendData(data: String, recipient: String? = null) {
        val message = if (recipient != null) {
            "${InfoType.MESSAGE}:$recipient:$data"
        } else {
            "${InfoType.MESSAGE}:$data"
        }
        scope.launch {
            val communicator = communicatorReady.await()
            communicator.sendData(message)
        }
    }

    fun requestHistory(partner: String) {
        scope.launch {
            val communicator = communicatorReady.await()
            communicator.sendData("${InfoType.HISTORY_REQUEST}:$partner")
        }
    }

    fun markDialogRead(partner: String) {
        scope.launch {
            val communicator = communicatorReady.await()
            communicator.sendData("${InfoType.MARK_READ}:$partner")
        }
    }

    fun requestGeneralHistory() {
        requestHistory("GENERAL")
    }

    fun parseData(data: String) {
        println("Parsing data: $data")
        val msg = data.split(":", limit = 3)
        val type = try { InfoType.valueOf(msg[0]) } catch (e: Exception) { null }
        
        when (type) {
            InfoType.INFORMATION,
            InfoType.WARNING,
            InfoType.ERROR -> infoListeners.forEach {it(msg[1], type!!)}
            InfoType.MESSAGE -> {
                println(data)
                if (msg.size >= 3) {
                    val author = msg[1]
                    val messageText = msg[2]
                    if (localUsername != null && author == localUsername) {
                        println("Ignoring own message from server: $messageText")
                    } else {
                        messageListeners.forEach { it(author, messageText, null) }
                    }
                }
            }
            InfoType.PRIVATE_MESSAGE -> {
                println(data)
                val parts = data.split(":", limit = 4)
                if (parts.size >= 4) {
                    val sender = parts[1]
                    val recipient = parts[2]
                    val messageText = parts[3]
                    if (localUsername != null && sender == localUsername) {
                        println("Ignoring private echo from server for message to $recipient: $messageText")
                        return
                    }
                    val partner = if (localUsername != null && localUsername == sender) recipient else sender
                    messageListeners.forEach { it(sender, messageText, partner) }
                }
            }
            InfoType.USERS_LIST -> {
                val users = msg.getOrNull(1)?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
                println("Client received USERS_LIST: $users")
                usersListListeners.forEach { it(users) }
            }
            InfoType.HISTORY_RESPONSE -> {
                val parts = data.split(":", limit = 4)
                if (parts.size >= 4) {
                    val author = parts[1]
                    val recipient = parts[2].ifBlank { null }
                    val messageText = parts[3]
                    val partner = when {
                        recipient == null -> null
                        localUsername != null && author == localUsername -> recipient
                        else -> author
                    }
                    historyListeners.forEach { it(author, messageText, partner) }
                }
            }
            InfoType.UNREAD_COUNTS -> {
                val payload = msg.getOrNull(1).orEmpty()
                val counts = if (payload.isBlank()) {
                    emptyMap()
                } else {
                    payload.split(",")
                        .mapNotNull { entry ->
                            val kv = entry.split("=", limit = 2)
                            if (kv.size != 2) return@mapNotNull null
                            val name = kv[0].trim()
                            val count = kv[1].trim().toIntOrNull() ?: return@mapNotNull null
                            name to count
                        }
                        .toMap()
                }
                unreadCountsListeners.forEach { it(counts) }
            }
            else -> {}
        }
    }

    fun start() {
        scope.launch {
            communicatorReady.await().start()
        }
    }

    fun stop() {
        currentCommunicatorOrNull()?.stop()
    }

}
