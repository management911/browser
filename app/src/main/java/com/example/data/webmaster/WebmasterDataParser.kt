package com.example.data.webmaster

import com.example.ui.browser.MetaTagItem
import com.example.ui.browser.SeoAuditReport
import com.example.ui.browser.StorageItem
import org.json.JSONArray
import org.json.JSONObject

data class WebStorageSnapshot(
    val localItems: List<StorageItem>,
    val sessionItems: List<StorageItem>
)

object WebmasterDataParser {

    fun parseStorageJson(jsonString: String): WebStorageSnapshot {
        return runCatching {
            val root = JSONObject(jsonString)
            val localArr = root.optJSONArray("local") ?: JSONArray()
            val sessionArr = root.optJSONArray("session") ?: JSONArray()
            WebStorageSnapshot(
                localItems = parseStorageArray(localArr),
                sessionItems = parseStorageArray(sessionArr)
            )
        }.getOrElse {
            WebStorageSnapshot(emptyList(), emptyList())
        }
    }

    private fun parseStorageArray(arr: JSONArray): List<StorageItem> {
        return List(arr.length()) { index ->
            val obj = arr.optJSONObject(index)
            StorageItem(
                key = obj?.optString("k").orEmpty(),
                value = obj?.optString("v").orEmpty()
            )
        }.filter { it.key.isNotEmpty() }
    }

    fun parseSeoAuditJson(jsonString: String): SeoAuditReport? {
        return runCatching {
            val obj = JSONObject(jsonString)
            val metaArr = obj.optJSONArray("metas") ?: JSONArray()
            val metas = List(metaArr.length()) { idx ->
                val m = metaArr.optJSONObject(idx)
                MetaTagItem(
                    name = m?.optString("n").orEmpty(),
                    content = m?.optString("c").orEmpty()
                )
            }.filter { it.name.isNotBlank() || it.content.isNotBlank() }

            SeoAuditReport(
                url = obj.optString("url"),
                title = obj.optString("title"),
                description = obj.optString("description"),
                canonical = obj.optString("canonical"),
                viewport = obj.optString("viewport"),
                robots = obj.optString("robots"),
                lang = obj.optString("lang"),
                h1Count = obj.optInt("h1Count", 0),
                h2Count = obj.optInt("h2Count", 0),
                linkCount = obj.optInt("linkCount", 0),
                imgCount = obj.optInt("imgCount", 0),
                imgsMissingAlt = obj.optInt("imgsMissingAlt", 0),
                scriptCount = obj.optInt("scriptCount", 0),
                metaTags = metas
            )
        }.getOrNull()
    }

    fun computeSeoScore(report: SeoAuditReport): Int {
        var score = 0
        if (report.title.isNotBlank()) score += 25
        if (report.description.isNotBlank()) score += 20
        if (report.viewport.isNotBlank()) score += 15
        if (report.canonical.isNotBlank()) score += 15
        if (report.h1Count == 1) score += 15 else if (report.h1Count > 1) score += 8
        if (report.imgCount == 0 || report.imgsMissingAlt == 0) score += 10
        return score.coerceIn(0, 100)
    }
}
