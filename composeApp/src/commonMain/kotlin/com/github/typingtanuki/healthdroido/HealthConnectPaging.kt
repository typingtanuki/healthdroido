package com.github.typingtanuki.healthdroido

data class HealthRecordsPage<T>(
    val records: List<T>,
    val nextPageToken: String?,
)

suspend fun <T> readAllHealthRecords(fetchPage: suspend (String?) -> HealthRecordsPage<T>): List<T> {
    val records = mutableListOf<T>()
    val seenTokens = mutableSetOf<String>()
    var pageToken: String? = null
    while (true) {
        val page = fetchPage(pageToken)
        records += page.records
        val nextToken = page.nextPageToken ?: return records
        check(seenTokens.add(nextToken)) { "Health Connect repeated a record page token" }
        pageToken = nextToken
    }
}
