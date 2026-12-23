package com.handoff.app.core.data

enum class ContentTag {
    CLASSIC,
    UNIQUE,
    CUSTOM,
}

enum class ContentFilter {
    ALL,
    CLASSIC,
    UNIQUE,
}

data class RapidFireCategory(
    val id: String,
    val title: String,
    val tag: ContentTag,
)

data class WordPack(
    val id: String,
    val title: String,
    val tag: ContentTag,
    val items: List<String>,
)

data class SpectrumPair(
    val id: String,
    val leftLabel: String,
    val rightLabel: String,
    val tag: ContentTag,
)
