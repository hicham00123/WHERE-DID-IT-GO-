package com.example.util

import android.content.SharedPreferences
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL

data class FinancialHeadline(val title: String, val source: String, val link: String, val date: String)

object FinancialNews {
    private const val FEED = "https://news.google.com/rss/search?q=Morocco+economy+finance&hl=en&gl=MA&ceid=MA:en"
    fun cached(prefs: SharedPreferences): List<FinancialHeadline> = runCatching {
        val array = JSONArray(prefs.getString("finance_news_cache", "[]"))
        (0 until array.length()).map { i -> array.getJSONObject(i).let {
            FinancialHeadline(it.getString("title"), it.optString("source"), it.getString("link"), it.optString("date"))
        } }
    }.getOrDefault(emptyList())

    suspend fun refresh(prefs: SharedPreferences, force: Boolean = false): List<FinancialHeadline> = withContext(Dispatchers.IO) {
        if (!force && System.currentTimeMillis() - prefs.getLong("finance_news_updated", 0L) < 6 * 60 * 60 * 1000L)
            return@withContext cached(prefs)
        runCatching {
            val connection = URL(FEED).openConnection() as HttpURLConnection
            connection.connectTimeout = 10000; connection.readTimeout = 10000
            connection.setRequestProperty("User-Agent", "WhereDidItGo/1.0")
            try {
                connection.inputStream.use { input ->
                    val parser = Xml.newPullParser().apply { setInput(input, "UTF-8") }
                    val items = mutableListOf<FinancialHeadline>()
                    var inItem = false; var title = ""; var source = ""; var link = ""; var date = ""
                    var event = parser.eventType
                    while (event != XmlPullParser.END_DOCUMENT && items.size < 15) {
                        if (event == XmlPullParser.START_TAG) when (parser.name) {
                            "item" -> { inItem = true; title = ""; source = ""; link = ""; date = "" }
                            "title" -> if (inItem) title = parser.nextText()
                            "source" -> if (inItem) source = parser.nextText()
                            "link" -> if (inItem) link = parser.nextText()
                            "pubDate" -> if (inItem) date = parser.nextText()
                        }
                        if (event == XmlPullParser.END_TAG && parser.name == "item") {
                            if (title.isNotBlank() && link.startsWith("https://")) items += FinancialHeadline(title, source, link, date)
                            inItem = false
                        }
                        event = parser.next()
                    }
                    if (items.isNotEmpty()) {
                        val array = JSONArray()
                        items.forEach { array.put(JSONObject().put("title", it.title).put("source", it.source).put("link", it.link).put("date", it.date)) }
                        prefs.edit().putString("finance_news_cache", array.toString()).putLong("finance_news_updated", System.currentTimeMillis()).apply()
                    }
                    items.ifEmpty { cached(prefs) }
                }
            } finally { connection.disconnect() }
        }.getOrElse { cached(prefs) }
    }
}
