package com.pearl.controller.transport

interface IHidTransport {
    fun enqueue(payload: ByteArray)
    fun hasPendingWork(): Boolean
    fun stop()
}
