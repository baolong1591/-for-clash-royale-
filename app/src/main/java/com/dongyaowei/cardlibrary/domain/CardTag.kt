package com.dongyaowei.cardlibrary.domain

object CardTag {
    private val pattern = Regex("^[0-9PYLQGRJCUV]{3,15}$")

    fun normalize(input: String): String {
        val body = input.trim().removePrefix("#").uppercase()
        return "#$body"
    }

    fun validate(input: String): Result<String> {
        val normalized = normalize(input)
        return if (pattern.matches(normalized.removePrefix("#"))) {
            Result.success(normalized)
        } else {
            Result.failure(IllegalArgumentException("玩家标签格式不正确"))
        }
    }

    fun pathSegment(input: String): String = normalize(input).removePrefix("#")
}
