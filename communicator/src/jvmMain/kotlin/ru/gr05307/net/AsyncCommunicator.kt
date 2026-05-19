package ru.gr05307.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.nio.ByteBuffer
import java.nio.channels.CompletionHandler
import java.nio.channels.AsynchronousSocketChannel
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AsyncCommunicator (
    private val socket: AsynchronousSocketChannel
){
    var isActive = false
        private set

    private val communicatorScope = CoroutineScope(Dispatchers.IO)
    private val dataListeners = mutableListOf<(String)->Unit>()
    private val closeListeners = mutableListOf<() -> Unit>()
    private var closeNotified = false
    private val writeMutex = Mutex()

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

    fun start(){
        communicatorScope.launch {
            println("Communicator started")
            isActive = true
            while (isActive) {
                try {
                    val header = ByteBuffer.allocate(Int.SIZE_BYTES)
                    if (!readFully(header)) {
                        break
                    }

                    header.flip()
                    val capacity = header.getInt()
                    if (capacity < 0) {
                        break
                    }

                    val payload = ByteBuffer.allocate(capacity)
                    if (!readFully(payload)) {
                        break
                    }

                    payload.flip()
                    val data = Charsets.UTF_8.decode(payload).toString()
                    val listeners = dataListeners.toList()
                    listeners.forEach {
                        runCatching { it(data) }
                    }
                    println("Got: $data")
                } catch (_: Throwable) {
                    isActive = false
                }
            }
            closeInternal()
        }
    }

    private suspend fun readFully(buffer: ByteBuffer): Boolean {
        while (buffer.hasRemaining()) {
            val bytesRead = suspendCancellableCoroutine<Int> { continuation ->
                socket.read(
                    buffer,
                    null,
                    object : CompletionHandler<Int, Void?> {
                        override fun completed(result: Int?, attachment: Void?) {
                            continuation.resume(result ?: -1)
                        }

                        override fun failed(exc: Throwable, attachment: Void?) {
                            continuation.resumeWithException(exc)
                        }
                    }
                )
            }
            if (bytesRead <= 0) {
                return false
            }
        }
        return true
    }

    private suspend fun writeFully(buffer: ByteBuffer): Boolean {
        while (buffer.hasRemaining()) {
            val bytesWritten = suspendCancellableCoroutine<Int> { continuation ->
                socket.write(
                    buffer,
                    null,
                    object : CompletionHandler<Int, Void?> {
                        override fun completed(result: Int?, attachment: Void?) {
                            continuation.resume(result ?: -1)
                        }

                        override fun failed(exc: Throwable, attachment: Void?) {
                            continuation.resumeWithException(exc)
                        }
                    }
                )
            }
            if (bytesWritten <= 0) {
                return false
            }
        }
        return true
    }

    suspend fun sendData(data: String) {
        println("Sending data: $data")
        val byteArray = data.toByteArray(Charsets.UTF_8)
        val buf = ByteBuffer.allocate(byteArray.size + Int.SIZE_BYTES)
        buf.putInt(byteArray.size)
        buf.put(byteArray)
        buf.flip()
        writeMutex.withLock {
            val ok = writeFully(buf)
            if (!ok) {
                closeInternal()
            }
        }
        println("Data sended")
    }

    fun stop(){ 
        closeInternal()
    }
}
