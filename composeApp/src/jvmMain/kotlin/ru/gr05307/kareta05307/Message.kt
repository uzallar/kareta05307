package ru.gr05307.kareta05307

data class Message (
    val author: String,
    val msg: String,
    val isMine: Boolean,
    val recipient: String? = null,
)
