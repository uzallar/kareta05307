package ru.gr05307

import kotlinx.coroutines.runBlocking
import org.springframework.boot.WebApplicationType
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.context.ConfigurableApplicationContext
import ru.gr05307.database.MessageService
import ru.gr05307.database.UserService
import ru.gr05307.net.AsyncServer

@SpringBootApplication
class ServerApp

fun main() {
    val context: ConfigurableApplicationContext = SpringApplicationBuilder(ServerApp::class.java)
        .web(WebApplicationType.NONE)
        .run()
    val userService = context.getBean(UserService::class.java)
    val messageService = context.getBean(MessageService::class.java)

    runBlocking {
        val server = AsyncServer(5307, userService, messageService)
        server.start()
    }
}