package ru.gr05307.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.gr05307.database.MessageService
import ru.gr05307.database.UserService
import java.nio.channels.AsynchronousSocketChannel

class AsyncConnectedClient(
    private val socketChannel: AsynchronousSocketChannel,
    private val userService: UserService,
    private val messageService: MessageService,
) {

    companion object {
        private val clients = mutableListOf<AsyncConnectedClient>()

        private fun snapshotClients(): List<AsyncConnectedClient> = synchronized(clients) {
            clients.toList()
        }

        private fun broadcastUsersList(userService: UserService) {
            val userList = runCatching {
                userService.findAllUsers().map { it.login }.sorted()
            }.getOrElse {
                println("[Server] Failed to load users list: ${it.message}")
                emptyList()
            }
            val userListMessage = "${InfoType.USERS_LIST}:${userList.joinToString(",")}" 
            println("[Server] broadcastUsersList: message='$userListMessage', sending to ${snapshotClients().size} total clients")
            snapshotClients().forEach { client ->
                println("[Server] -> Sending USERS_LIST to client ${client.username}")
                client.sendDataInternal(userListMessage)
            }
        }

        private fun removeClient(client: AsyncConnectedClient, userService: UserService) {
            synchronized(clients) {
                val removed = clients.remove(client)
                println("[Server] Removed client=${client.username}, removed=$removed. Remaining: ${clients.mapNotNull { it.username }}")
            }
            broadcastUsersList(userService)
        }
    }

    private val communicator = AsyncCommunicator(socketChannel)
    private val scope = CoroutineScope(Dispatchers.IO)
    private var username: String? = null

    init {
        communicator.addDataListener {
            println("Server data received: $it")
            parseData(it)
        }
        communicator.addCloseListener { handleDisconnect() }
        synchronized(clients) {
            clients.add(this)
        }
        sendDataInternal("${InfoType.INFORMATION}:Введите логин и пароль")
    }

    private fun parseData(data: String) {
        try {
            parseDataInternal(data)
        } catch (e: Exception) {
            handleDisconnect()
        }
    }

    private fun parseDataInternal(data: String) {
        if (username == null) {
            val trimmed = data.trim()
            val parts = trimmed.split(":", limit = 3)
            val type = runCatching { InfoType.valueOf(parts[0]) }.getOrNull()
            val isAuth = type == InfoType.REGISTER || type == InfoType.LOGIN
            val candidate = if (isAuth) parts.getOrNull(1)?.trim().orEmpty() else trimmed
            val password = if (isAuth) parts.getOrNull(2)?.trim().orEmpty() else ""

            println("Received candidate username: '$candidate' from socket: $socketChannel")
            if (candidate.isBlank()) {
                sendDataInternal("${InfoType.WARNING}:Имя не может быть пустым или состоять только из пробелов.")
                return
            }
            if (candidate.contains(":")) {
                sendDataInternal("${InfoType.WARNING}:Имя не должно содержать символ ':'.")
                return
            }
            if (candidate.contains("'")) {
                sendDataInternal("${InfoType.WARNING}:Имя не должно содержать апостроф.")
                return
            }
            if (password.contains(":")) {
                sendDataInternal("${InfoType.WARNING}:Пароль не должен содержать символ ':'.")
                return
            }
            if (isAuth && password.isBlank()) {
                sendDataInternal("${InfoType.WARNING}:Пароль не может быть пустым.")
                return
            }

            val alreadyOnline = synchronized(clients) {
                clients.any { it !== this && it.username.equals(candidate, ignoreCase = true) }
            }
            if (alreadyOnline) {
                sendDataInternal("${InfoType.WARNING}:Пользователь уже в сети. Выберите другое имя.")
                return
            }

            val existing = userService.findByLogin(candidate)
            val isRegister = type == InfoType.REGISTER
            val isLogin = type == InfoType.LOGIN

            if (isRegister) {
                if (existing != null) {
                    sendDataInternal("${InfoType.WARNING}:Такое имя уже зарегистрировано. Введите другое имя.")
                    return
                }
                userService.registerUser(candidate, password)
            } else if (isLogin) {
                if (existing == null) {
                    sendDataInternal("${InfoType.WARNING}:Пользователь не найден. Зарегистрируйтесь.")
                    return
                }
                if (!userService.verifyOrSetPassword(candidate, password)) {
                    sendDataInternal("${InfoType.WARNING}:Неверный пароль.")
                    return
                }
            } else {
                if (existing == null) {
                    userService.registerUser(candidate, password)
                } else if (password.isNotBlank() && !userService.verifyOrSetPassword(candidate, password)) {
                    sendDataInternal("${InfoType.WARNING}:Неверный пароль.")
                    return
                }
            }

            username = candidate
            println("[Server] Username accepted: $username. Total clients now: ${synchronized(clients) { clients.mapNotNull { it.username } }}")
            sendDataInternal("${InfoType.INFORMATION}:Имя \"$candidate\" принято.")
            broadcastUsersList(userService)
            sendUnreadCounts()
        } else {
            val parts = data.split(":", limit = 2)
            val type = runCatching { InfoType.valueOf(parts[0]) }.getOrNull()

            when (type) {
                InfoType.HISTORY_REQUEST -> {
                    val partner = parts.getOrNull(1)?.trim().orEmpty()
                    if (partner.isNotBlank()) {
                        sendHistory(partner)
                    }
                }
                InfoType.MARK_READ -> {
                    val partner = parts.getOrNull(1)?.trim().orEmpty()
                    if (partner.isNotBlank()) {
                        val currentUser = username ?: return
                        messageService.markDialogRead(currentUser, partner)
                        sendUnreadCounts()
                    }
                }
                InfoType.MESSAGE -> {
                    val messageParts = data.split(":", limit = 3)
                    if (messageParts.size == 3) {
                        val recipient = messageParts[1].trim()
                        val messageText = messageParts[2].trim()
                        if (messageText.isNotBlank()) {
                            val recipientClient = snapshotClients().find {
                                it.username.equals(recipient, ignoreCase = true) && it !== this
                            }
                            messageService.saveMessage(username!!, recipient, messageText)
                            if (recipientClient != null) {
                                val message = "${InfoType.PRIVATE_MESSAGE}:$username:$recipient:$messageText"
                                recipientClient.sendDataInternal(message)
                                this.sendDataInternal(message)
                                recipientClient.sendUnreadCounts()
                            }
                        }
                    }
                }
                else -> {}
            }
        }
    }

    private fun sendHistory(partner: String) {
        val currentUser = username ?: return
        messageService.markDialogRead(currentUser, partner)
        val history = messageService.getDialogHistory(currentUser, partner)

        history.forEach { message ->
            val recipientLogin = message.recipient?.login.orEmpty()
            val response = "${InfoType.HISTORY_RESPONSE}:${message.author.login}:$recipientLogin:${message.content}"
            sendDataInternal(response)
        }
        sendUnreadCounts()
    }

    private fun sendUnreadCounts() {
        val currentUser = username ?: return
        val counts = messageService.getUnreadCounts(currentUser)
        val payload = counts.entries.joinToString(",") { "${it.key}=${it.value}" }
        sendDataInternal("${InfoType.UNREAD_COUNTS}:$payload")
    }

    private fun handleDisconnect() {
        removeClient(this, userService)
    }

    fun start() = communicator.start()

    fun sendDataInternal(data: String) = scope.launch {
        runCatching {
            communicator.sendData(data)
        }.onFailure {
            println("[Server] Send failed for ${username}: ${it.message}")
            removeClient(this@AsyncConnectedClient, userService)
        }
    }

    fun stop() = communicator.stop()

}
