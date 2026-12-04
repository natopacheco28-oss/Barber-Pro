package com.barberpro.app.printer

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import android.content.Context
import java.io.OutputStream
import java.util.UUID

class PrinterManager(private val context: Context) {
    private val sppUuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private var socket: BluetoothSocket? = null
    private var out: OutputStream? = null

    fun connect(address: String): Boolean {
        return try {
            val adapter = BluetoothAdapter.getDefaultAdapter() ?: return false
            val device = adapter.getRemoteDevice(address)
            socket = device.createRfcommSocketToServiceRecord(sppUuid)
            adapter.cancelDiscovery()
            socket?.connect()
            out = socket?.outputStream
            true
        } catch (e: Exception) {
            false
        }
    }

    fun disconnect() {
        try { out?.close() } catch (_: Exception) {}
        try { socket?.close() } catch (_: Exception) {}
        out = null
        socket = null
    }

    fun printText(text: String, width: Int = 32): Boolean {
        val o = out ?: return false
        return try {
            o.write(text.toByteArray(Charsets.UTF_8))
            o.write(byteArrayOf(0x0A))
            o.flush()
            true
        } catch (e: Exception) { false }
    }

    fun printEscPos(commands: ByteArray): Boolean {
        val o = out ?: return false
        return try {
            o.write(commands)
            o.flush()
            true
        } catch (e: Exception) { false }
    }

    fun feed(lines: Int = 3) {
        val o = out ?: return
        try { repeat(lines) { o.write(0x0A) }; o.flush() } catch (_: Exception) {}
    }

    fun cut() {
        val o = out ?: return
        try { o.write(byteArrayOf(0x1D, 0x56, 0x00)); o.flush() } catch (_: Exception) {}
    }
}