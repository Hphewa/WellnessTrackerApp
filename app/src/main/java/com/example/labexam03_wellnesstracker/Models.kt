package com.example.labexam03_wellnesstracker

data class Habit(
    val id: Long, //id is generated with System.currentTimeMillis() so each habit is unique.
    var name: String,
    var description: String? = null,
    var targetPerDay: Int? = null
)

data class MoodEntry(
    val timeMillis: Long,
    val emoji: Int,       // e.g. 😀=0x1F600 (code point)
    val note: String?
)
