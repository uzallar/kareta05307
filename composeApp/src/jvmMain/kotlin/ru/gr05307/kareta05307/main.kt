package ru.gr05307.kareta05307

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import ru.gr05307.kareta05307.net.AsyncClient

class Main(
    val client: AsyncClient,
    val ui: GraphicsUI,
) {
    private val uiScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

    fun start(){
        client.addMessageListener { author, message, recipient ->
            uiScope.launch {
                ui.showMessageWithRecipient(author, message, recipient)
                if (recipient != null && ui.selectedUser == recipient) {
                    client.markDialogRead(recipient)
                }
            }
        }
        client.addHistoryListener { author, message, recipient ->
            uiScope.launch {
                ui.showMessageWithRecipient(author, message, recipient, isHistory = true)
            }
        }
        client.addInfoListener { message, msgType ->
            uiScope.launch {
                ui.showInfo(message, msgType)
            }
        }
        client.addUnreadCountsListener { counts ->
            uiScope.launch {
                ui.applyUnreadCounts(counts)
            }
        }
        client.addUsersListListener { users ->
            uiScope.launch {
                ui.updateUsersList(users)
            }
        }

        client.start()
        ui.addRegisterListener { name ->
            client.register(name, ui.passwordText.trim())
        }
        ui.addLoginListener { name ->
            client.login(name, ui.passwordText.trim())
        }
        ui.addHistoryRequestListener { partner ->
            if (partner != null) {
                client.requestHistory(partner)
            }
        }
        ui.addMessageSendListener { message, recipient ->
            if (recipient != null) {
                ui.showMessageWithRecipient(ui.currentUsername ?: "Unknown", message, recipient)
                client.sendData(message, recipient)
            }
        }
        ui.start()
    }

    fun stop() {
        client.stop()
        uiScope.cancel()
    }
}

fun main() = application {
    val ui = GraphicsUI()
    val client: AsyncClient
    var main: Main? = null
    try {
        client = AsyncClient()
        main = Main(client, ui)
    } catch (e: Exception) {
        e.printStackTrace()
        System.err.println("Failed to connect to server: ${e.message}")
    }
    Window(
        onCloseRequest = {
            main?.stop()
            exitApplication()
        },
        title = "Карета 05-307",
    ) {
        App(ui)
        LaunchedEffect(main) {
            if (main == null) {
                ui.dialogMessage = "Ошибка подключения к серверу"
                ui.showDialog = true
            } else {
                main.start()
            }
        }
    }
}