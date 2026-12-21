package com.seamus.chess.online

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class LanSession(
    private val onLine: (String) -> Unit,
    private val onClosed: (String) -> Unit,
    private val onConnected: () -> Unit = {},
) {
    private var server: ServerSocket? = null
    private var socket: Socket? = null
    private var writer: PrintWriter? = null
    private val running = AtomicBoolean(false)
    private var readerThread: Thread? = null

    fun host(port: Int = OnlineProtocol.LAN_PORT) {
        close()
        running.set(true)
        Thread {
            try {
                server = ServerSocket(port)
                val accepted = server!!.accept()
                attach(accepted)
            } catch (error: Exception) {
                if (running.get()) onClosed(error.message ?: "Host stopped")
            }
        }.start()
    }

    fun join(host: String, port: Int = OnlineProtocol.LAN_PORT) {
        close()
        running.set(true)
        Thread {
            try {
                attach(Socket(host, port))
            } catch (error: Exception) {
                if (running.get()) onClosed(error.message ?: "Could not join")
            }
        }.start()
    }

    fun connectRelay(host: String, port: Int, room: String, name: String) {
        close()
        running.set(true)
        Thread {
            try {
                val connected = Socket(host, port)
                attach(connected)
                send("""{"t":"join","room":"$room","name":"$name"}""")
            } catch (error: Exception) {
                if (running.get()) onClosed(error.message ?: "Relay connection failed")
            }
        }.start()
    }

    fun send(line: String) {
        writer?.println(line)
        writer?.flush()
    }

    fun close() {
        running.set(false)
        runCatching { socket?.close() }
        runCatching { server?.close() }
        socket = null
        server = null
        writer = null
    }

    private fun attach(connected: Socket) {
        socket = connected
        writer = PrintWriter(connected.getOutputStream(), true)
        onConnected()
        readerThread = Thread {
            try {
                val reader = BufferedReader(InputStreamReader(connected.getInputStream()))
                while (running.get()) {
                    val line = reader.readLine() ?: break
                    onLine(line)
                }
            } catch (_: Exception) {
            } finally {
                if (running.get()) onClosed("Connection closed")
            }
        }.also { it.start() }
    }

    companion object {
        fun localIpv4(): String {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "unknown"
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (address in iface.inetAddresses) {
                    if (address is Inet4Address && !address.isLoopbackAddress) {
                        return address.hostAddress ?: continue
                    }
                }
            }
            return "unknown"
        }
    }
}
