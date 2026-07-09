package com.marketwire.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private val REFRESH_MS = 60_000L

    private lateinit var recyclerView: RecyclerView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var quotesStrip: LinearLayout
    private lateinit var ticker: TextView
    private lateinit var itemCount: TextView
    private lateinit var lastUpdated: TextView
    private lateinit var statusDot: View
    private lateinit var statusText: TextView
    private lateinit var emptyText: TextView

    private val adapter = NewsAdapter(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerView)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        quotesStrip = findViewById(R.id.quotesStrip)
        ticker = findViewById(R.id.ticker)
        itemCount = findViewById(R.id.itemCount)
        lastUpdated = findViewById(R.id.lastUpdated)
        statusDot = findViewById(R.id.statusDot)
        statusText = findViewById(R.id.statusText)
        emptyText = findViewById(R.id.emptyText)

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // Marquee needs this to actually scroll
        ticker.isSelected = true

        swipeRefresh.setOnRefreshListener { refreshOnce() }

        lifecycleScope.launch {
            while (isActive) {
                refreshOnce()
                delay(REFRESH_MS)
            }
        }
    }

    private fun refreshOnce() {
        lifecycleScope.launch {
            swipeRefresh.isRefreshing = true
            try {
                val snapshot = FeedFetcher.fetchSnapshot()
                render(snapshot)
            } catch (ex: Exception) {
                emptyText.visibility = View.VISIBLE
                emptyText.text = "Couldn't reach the wire: ${ex.message}"
            } finally {
                swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun render(snapshot: Snapshot) {
        renderQuotes(snapshot.quotes)
        adapter.updateItems(snapshot.items)
        emptyText.visibility = if (snapshot.items.isEmpty()) View.VISIBLE else View.GONE
        emptyText.text = if (snapshot.error != null && snapshot.items.isEmpty())
            "No news yet — some feeds had trouble: ${snapshot.error}"
        else
            "No news items published today yet."

        itemCount.text = "${snapshot.items.size} item${if (snapshot.items.size == 1) "" else "s"} today"
        lastUpdated.text = "last updated ${snapshot.generatedAt}"

        if (snapshot.marketStatus == "open") {
            statusDot.background = ContextCompat.getDrawable(this, R.drawable.dot_green)
            statusText.text = "NSE open"
        } else {
            statusDot.background = ContextCompat.getDrawable(this, R.drawable.dot_red)
            statusText.text = "NSE closed"
        }

        ticker.text = if (snapshot.items.isEmpty())
            "No headlines yet today"
        else
            snapshot.items.joinToString("     ●     ") { it.title }
    }

    private fun renderQuotes(quotes: List<Quote>) {
        if (quotes.isEmpty()) return
        quotesStrip.removeAllViews()
        val inflater = LayoutInflater.from(this)
        for (q in quotes) {
            val card = inflater.inflate(R.layout.item_quote, quotesStrip, false)
            val labelView = card.findViewById<TextView>(R.id.quoteLabel)
            val priceView = card.findViewById<TextView>(R.id.quotePrice)
            val changeView = card.findViewById<TextView>(R.id.quoteChange)

            labelView.text = q.label.uppercase()
            priceView.text = q.price?.let {
                String.format(Locale.US, "%,.2f", it)
            } ?: "n/a"

            if (q.changePct != null) {
                val arrow = if (q.changePct >= 0) "▲" else "▼"
                val color = if (q.changePct >= 0)
                    ContextCompat.getColor(this, R.color.market_green)
                else
                    ContextCompat.getColor(this, R.color.market_red)
                val changeStr = q.change?.let {
                    String.format(Locale.US, "%s %,.2f (%.2f%%)", arrow, abs(it), abs(q.changePct))
                } ?: String.format(Locale.US, "%s %.2f%%", arrow, abs(q.changePct))
                changeView.text = changeStr
                changeView.setTextColor(color)
            } else {
                changeView.text = "—"
                changeView.setTextColor(ContextCompat.getColor(this, R.color.sage))
            }

            quotesStrip.addView(card)
        }
    }
}
