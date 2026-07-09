package com.marketwire.app

data class NewsItem(
    val title: String,
    val link: String,
    val source: String,
    val publishedIst: String,
    val summary: String,
    val sortMillis: Long
)

data class Quote(
    val label: String,
    val price: Double?,       // null if unavailable
    val change: Double?,      // absolute point/dollar change, null if unavailable
    val changePct: Double?    // null if unavailable
)

data class Snapshot(
    val items: List<NewsItem>,
    val quotes: List<Quote>,
    val marketStatus: String,   // "open" or "closed"
    val generatedAt: String,
    val error: String?
)

