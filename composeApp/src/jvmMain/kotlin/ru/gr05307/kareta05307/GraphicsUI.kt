package ru.gr05307.kareta05307

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import ru.gr05307.kareta05307.ui.UI
import ru.gr05307.net.InfoType

class GraphicsUI : ViewModel(), UI {
    private val listeners: MutableList<(String) -> Unit> = mutableListOf()
    private val messageListeners: MutableList<(String, String?) -> Unit> = mutableListOf()
    private val registerListeners: MutableList<(String) -> Unit> = mutableListOf()
    private val loginListeners: MutableList<(String) -> Unit> = mutableListOf()
    private val historyRequestListeners: MutableList<(String?) -> Unit> = mutableListOf()

    var showDialog by mutableStateOf(false)
    var dialogMessage by mutableStateOf("")
    var nameText by mutableStateOf("")
    var passwordText by mutableStateOf("")
    var messageText by mutableStateOf("")
    val messages = mutableStateListOf<Message>()
    val connectedUsers = mutableStateListOf<String>()
    val unreadMessages = mutableStateMapOf<String, Int>()
    var selectedUser by mutableStateOf<String?>(null)
    var currentUsername: String? by mutableStateOf(null)
        private set

    private var awaitingName = true
    private var pendingUsername: String? = null

    override fun showMessage(author: String, msg: String) {
        messages.add(Message(author, msg, author == currentUsername))
    }

    fun showMessageWithRecipient(author: String, msg: String, recipient: String?, isHistory: Boolean = false) {
        messages.add(Message(author, msg, author == currentUsername, recipient))
        
        if (!isHistory && msg.isNotEmpty() && author != currentUsername && recipient != null) {
            if (selectedUser != recipient) {
                val current = unreadMessages[recipient] ?: 0
                unreadMessages[recipient] = current + 1
            } else {
                unreadMessages[recipient] = 0
            }
        }
    }

    override fun showInfo(msg: String, msgType: InfoType) {
        if (msg.contains("Введите", ignoreCase = true)) {
            awaitingName = true
            showDialog = true
            dialogMessage = msg
            return
        }

        if (msg.contains("принято", ignoreCase = true)) {
            awaitingName = false
            currentUsername = pendingUsername ?: currentUsername
            pendingUsername = null
            showDialog = false
            dialogMessage = ""
            passwordText = ""
            clearHistoryFor(selectedUser)
            historyRequestListeners.forEach { it(selectedUser) }
            println("[Client] Username accepted: currentUsername=$currentUsername")
            return
        }

        if (awaitingName) {
            showDialog = true
            dialogMessage = msg
        }
    }

    fun updateUsersList(users: List<String>) {
        println("[Client] updateUsersList called: received=$users, currentUsername=$currentUsername")
        val selfName = currentUsername?.trim()?.lowercase()
        val availableUsers = if (selfName == null) {
            users
        } else {
            users.filter { it.trim().lowercase() != selfName }
        }
        println("[Client] Available users: $availableUsers")
        connectedUsers.clear()
        connectedUsers.addAll(availableUsers)
        println("[Client] Updated connectedUsers state: $connectedUsers")

        if (selectedUser != null && selectedUser !in availableUsers) {
            println("[Client] Selected user $selectedUser is no longer available, resetting")
            selectedUser = null
        }
    }

    fun getUnreadCount(user: String): Int {
        return unreadMessages[user] ?: 0
    }

    fun applyUnreadCounts(counts: Map<String, Int>) {
        unreadMessages.clear()
        unreadMessages.putAll(counts)
        selectedUser?.let { currentChat ->
            unreadMessages[currentChat] = 0
        }
    }

    override fun addUserDataListener(listener: (String) -> Unit) {
        listeners.add(listener)
    }

    override fun removeUserDataListener(listener: (String) -> Unit) {
        listeners.remove(listener)
    }

    fun addMessageSendListener(listener: (String, String?) -> Unit) {
        messageListeners.add(listener)
    }

    fun removeMessageSendListener(listener: (String, String?) -> Unit) {
        messageListeners.remove(listener)
    }

    fun addRegisterListener(listener: (String) -> Unit) {
        registerListeners.add(listener)
    }

    fun removeRegisterListener(listener: (String) -> Unit) {
        registerListeners.remove(listener)
    }

    fun addLoginListener(listener: (String) -> Unit) {
        loginListeners.add(listener)
    }

    fun removeLoginListener(listener: (String) -> Unit) {
        loginListeners.remove(listener)
    }

    fun addHistoryRequestListener(listener: (String?) -> Unit) {
        historyRequestListeners.add(listener)
    }

    fun removeHistoryRequestListener(listener: (String?) -> Unit) {
        historyRequestListeners.remove(listener)
    }

    override fun start() {

    }

    fun sendName() {
        val candidate = nameText.trim()
        if (candidate.isBlank()) {
            dialogMessage = "Имя не может быть пустым или состоять только из пробелов."
            showDialog = true
            return
        }

        pendingUsername = candidate
        listeners.forEach { it(candidate) }
        nameText = ""
    }

    fun register(name: String, password: String) {
        val candidate = name.trim()
        val pass = password.trim()
        if (candidate.isBlank()) {
            dialogMessage = "Имя не может быть пустым или состоять только из пробелов."
            showDialog = true
            return
        }
        if (pass.isBlank()) {
            dialogMessage = "Пароль не может быть пустым."
            showDialog = true
            return
        }
        if (pass.contains(":")) {
            dialogMessage = "Пароль не должен содержать символ ':'."
            showDialog = true
            return
        }
        pendingUsername = candidate
        registerListeners.forEach { it(candidate) }
        nameText = ""
        passwordText = ""
    }

    fun login(name: String, password: String) {
        val candidate = name.trim()
        val pass = password.trim()
        if (candidate.isBlank()) {
            dialogMessage = "Имя не может быть пустым или состоять только из пробелов."
            showDialog = true
            return
        }
        if (pass.isBlank()) {
            dialogMessage = "Пароль не может быть пустым."
            showDialog = true
            return
        }
        if (pass.contains(":")) {
            dialogMessage = "Пароль не должен содержать символ ':'."
            showDialog = true
            return
        }
        pendingUsername = candidate
        loginListeners.forEach { it(candidate) }
        nameText = ""
        passwordText = ""
    }

    fun sendMessage() {
        val text = messageText.trim()
        if (text.isBlank() || selectedUser == null) {
            return
        }

        messageListeners.forEach { it(text, selectedUser) }
        messageText = ""
    }

    fun send() {
        if (awaitingName) {
            sendName()
        } else {
            sendMessage()
        }
    }

    fun selectUser(user: String) {
        if (selectedUser == user) {
            selectedUser = null
        } else {
            selectedUser = user
            unreadMessages[user] = 0
        }
        clearHistoryFor(selectedUser)
        historyRequestListeners.forEach { it(selectedUser) }
    }

    fun getFilteredMessages(): List<Message> {
        return when (selectedUser) {
            null -> {
                emptyList()
            }
            else -> {
                messages.filter { msg ->
                    msg.recipient == selectedUser
                }
            }
        }
    }

    fun clearHistoryFor(partner: String?) {
        if (partner != null) {
            messages.removeAll { it.recipient == partner }
        }
    }

    fun exit(){
        if (awaitingName) {
            showDialog = true
            if (dialogMessage.isBlank()) {
                dialogMessage = "Введите своё имя"
            }
            return
        }

        showDialog = false
        dialogMessage = ""
        nameText = ""
        passwordText = ""
    }
}