package com.pearl.controller.shared.model

enum class ProfileAvatar { Initials, Person, Headphones, Music, Waveform, Album, Mic, Speaker, Star }

data class UserProfile(
    val name: String = "",
    val avatar: ProfileAvatar = ProfileAvatar.Initials,
    val colorIndex: Int = 0,
) {
    val initials: String
        get() = name.trim().split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.take(1) }
            .uppercase()

    fun encode(): String = "1;${avatar.name};$colorIndex;$name"

    companion object {
        const val MAX_NAME_LENGTH = 32

        fun decode(raw: String?): UserProfile {
            val parts = raw?.split(";", limit = 4) ?: return UserProfile()
            if (parts.size != 4 || parts[0] != "1") return UserProfile()
            return UserProfile(
                name = parts[3].take(MAX_NAME_LENGTH),
                avatar = ProfileAvatar.entries.firstOrNull { it.name == parts[1] } ?: ProfileAvatar.Initials,
                colorIndex = parts[2].toIntOrNull() ?: 0,
            )
        }
    }
}
