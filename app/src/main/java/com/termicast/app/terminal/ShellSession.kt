package com.termicast.app.terminal

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.atomic.AtomicLong

enum class TerminalLineKind {
    COMMAND,
    OUTPUT,
    ERROR,
    SYSTEM,
    AI
}

data class TerminalLine(
    val id: Long,
    val text: String,
    val kind: TerminalLineKind
)

class ShellSession(
    private val workDir: File
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val counter = AtomicLong(0L)
    private val _lines = MutableStateFlow<List<TerminalLine>>(emptyList())
    val lines: StateFlow<List<TerminalLine>> = _lines.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private var process: Process? = null
    private var writer: OutputStreamWriter? = null
    private var readerJob: Job? = null

    fun start() {
        if (process?.isAlive == true) return
        workDir.mkdirs()
        readerJob?.cancel()
        readerJob = scope.launch {
            runCatching {
                val builder = ProcessBuilder("/system/bin/sh")
                builder.directory(workDir)
                builder.redirectErrorStream(true)
                builder.environment()["HOME"] = workDir.absolutePath
                builder.environment()["TERM"] = "xterm-256color"
                val started = builder.start()
                process = started
                writer = OutputStreamWriter(started.outputStream, Charsets.UTF_8)
                _running.value = true
                appendSystem("SHELL ONLINE // /system/bin/sh")
                appendSystem("M1: plain pipe shell, no PTY. proot + Alpine arrives in M2.")
                appendSystem("Working directory: ${workDir.absolutePath}")
                readLoop(started)
                val code = runCatching { started.waitFor() }.getOrDefault(-1)
                _running.value = false
                appendSystem("SHELL EXITED // code $code")
            }.onFailure { error ->
                _running.value = false
                appendError("SHELL START FAILED // ${error.message ?: "unknown error"}")
            }
        }
    }

    fun send(command: String) {
        val clean = command.trim()
        if (clean.isEmpty()) return
        append(TerminalLineKind.COMMAND, "$ $clean")
        val stream = writer
        if (stream == null || process?.isAlive != true) {
            appendError("Shell is not running. Tap RESTART.")
            return
        }
        runCatching {
            stream.write(clean)
            stream.write("\n")
            stream.flush()
        }.onFailure { error ->
            appendError("WRITE FAILED // ${error.message ?: "unknown error"}")
        }
    }

    fun appendCommand(command: String) {
        append(TerminalLineKind.COMMAND, "$ $command")
    }

    fun appendAi(text: String) {
        text.lines().forEach { line ->
            append(TerminalLineKind.AI, if (line.isBlank()) "" else "TERMI> $line")
        }
    }

    fun appendSystem(text: String) {
        text.lines().forEach { line -> append(TerminalLineKind.SYSTEM, line) }
    }

    fun appendError(text: String) {
        append(TerminalLineKind.ERROR, text)
    }

    fun clear() {
        _lines.value = emptyList()
        appendSystem("SCREEN CLEARED // ${workDir.absolutePath}")
    }

    fun restart() {
        stop()
        start()
    }

    fun stop() {
        readerJob?.cancel()
        readerJob = null
        runCatching { writer?.close() }
        writer = null
        runCatching { process?.destroy() }
        process = null
        _running.value = false
    }

    private suspend fun readLoop(started: Process) {
        val reader = BufferedReader(InputStreamReader(started.inputStream, Charsets.UTF_8))
        while (true) {
            val line = reader.readLine() ?: break
            append(TerminalLineKind.OUTPUT, line)
        }
    }

    private fun append(kind: TerminalLineKind, text: String) {
        val item = TerminalLine(counter.incrementAndGet(), text, kind)
        _lines.update { current ->
            val next = current + item
            if (next.size > 2400) next.takeLast(2400) else next
        }
    }
}
