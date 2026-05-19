package ru.gr05307.net

import java.net.Socket

class ConnectedClient(private val socket: Socket) {
    companion object {
        private val clients = mutableSetOf<ConnectedClient>()

        private fun snapshotClients(): List<ConnectedClient> = synchronized(clients) {
            clients.toList()
        }
        
        fun broadcastUsersList() {
            val userList = synchronized(clients) {
                clients.mapNotNull { it.username }
            }
            val msg = "${InfoType.USERS_LIST}:${userList.joinToString(",")}"
            println("[Server] Broadcasting users list: $msg to ${userList.size} clients")
            snapshotClients().forEach {
                println("[Server] -> sending users list to client: ${it.username}")
                it.sendData(msg)
            }
        }
    }

    private val communicator = Communicator(socket)
    private var username : String? = null

    init{
        communicator.addDataListener { parseData(it) }
        communicator.addCloseListener { handleDisconnect() }
        synchronized(clients) {
            clients.add(this)
        }
        sendData("${InfoType.INFORMATION}:Введите своё имя")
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
            val candidate = data.trim()
            if (candidate.isBlank()) {
                sendData("${InfoType.WARNING}:Имя не может быть пустым или состоять только из пробелов.")
                return
            }
            if (candidate.contains(":")) {
                sendData("${InfoType.WARNING}:Имя не должно содержать символ ':'.")
                return
            }
            if (candidate.contains("'")) {
                sendData("${InfoType.WARNING}:Имя не должно содержать апостроф.")
                return
            }

            val alreadyUsed = synchronized(clients) {
                clients.any { it !== this && it.username.equals(candidate, ignoreCase = true) }
            }

            if (!alreadyUsed) {
                username = candidate
                sendData("${InfoType.INFORMATION}:Имя \"$candidate\" принято.")
                broadcastUsersList()
            } else {
                sendData("${InfoType.WARNING}:Такое имя уже использовано.Введите другое имя.")
            }

        }
        else {
            val messageText = data.trim()
            if (messageText.isNotBlank()) {
                snapshotClients().forEach { it.sendData("${InfoType.MESSAGE}:$username: $messageText") }
            }
        }
    }

    private fun handleDisconnect() {
        synchronized(clients) {
            clients.remove(this)
        }
        broadcastUsersList()
    }

    fun start() = communicator.start()
    fun sendData(data: String) = communicator.sendData(data)
    fun stop() = communicator.stop()
}