package ru.gr05307.net

import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Socket
import kotlin.concurrent.thread

class Communicator(
    private val socket: Socket,
) {

    private val dataListeners = mutableListOf<(String)->Unit>()
    private val closeListeners = mutableListOf<() -> Unit>()
    private var closeNotified = false

    fun addDataListener(listener: (String)->Unit) {
        dataListeners.add(listener)
    }

    fun removeDataListener(listener: (String)->Unit) {
        dataListeners.remove(listener)
    }

    fun addCloseListener(listener: () -> Unit) {
        closeListeners.add(listener)
    }

    fun removeCloseListener(listener: () -> Unit) {
        closeListeners.remove(listener)
    }

    var isActive = false
        private set

    @Synchronized
    private fun closeInternal() {
        if (closeNotified) {
            return
        }
        closeNotified = true
        isActive = false
        runCatching { socket.close() }
        val listeners = closeListeners.toList()
        closeListeners.clear()
        dataListeners.clear()
        listeners.forEach { 
            runCatching { it() }
        }
    }

    fun sendData(data: String) {
        runCatching {
            DataOutputStream(socket.getOutputStream()).let { dos ->
                dos.writeUTF(data)
                dos.flush()
            }
        }.onFailure {
            closeInternal()
        }
    }

    fun start(){
        thread {
            isActive = true
            try {
                DataInputStream(socket.getInputStream()).let { dis ->
                    while (isActive && !socket.isClosed) {
                        try {
                            val userData = dis.readUTF()
                            val listeners = dataListeners.toList()
                            listeners.forEach {
                                runCatching { it(userData) }
                            }
                        } catch (e: Exception) {
                            if (isActive) {
                                break
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                closeInternal()
            }
        }
    }

    fun stop(){
        closeInternal()
    }
}