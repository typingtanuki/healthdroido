@file:OptIn(androidx.health.connect.client.feature.ExperimentalPersonalHealthRecordApi::class)

package com.github.typingtanuki.healthdroido

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.MedicalResource
import androidx.health.connect.client.request.ReadMedicalResourcesInitialRequest
import androidx.health.connect.client.request.ReadMedicalResourcesPageRequest
import androidx.health.connect.client.request.ReadMedicalResourcesRequest
import org.json.JSONObject

fun requireNewMedicationPageToken(
    token: String,
    seenTokens: MutableSet<String>,
): String {
    check(seenTokens.add(token)) { "Health Connect repeated a medication page token" }
    return token
}

data class HealthConnectMedicationResourceData(
    val sourceId: String,
    val resourceId: String,
    val resourceType: String,
    val medicationName: String? = null,
    val medicationReference: String? = null,
    val status: String? = null,
    val date: String? = null,
)

suspend fun HealthConnectClient.readMedicationSummaries(): List<HealthConnectMedicationSummary> {
    val resources = mutableListOf<MedicalResource>()
    val seenTokens = mutableSetOf<String>()
    var request: ReadMedicalResourcesRequest =
        ReadMedicalResourcesInitialRequest(
            medicalResourceType = MedicalResource.MEDICAL_RESOURCE_TYPE_MEDICATIONS,
            medicalDataSourceIds = emptySet(),
            pageSize = 100,
        )
    while (true) {
        val response = readMedicalResources(request)
        resources += response.medicalResources
        val nextPage = response.nextPageToken ?: break
        request = ReadMedicalResourcesPageRequest(requireNewMedicationPageToken(nextPage, seenTokens), pageSize = 100)
    }
    val sourceNames =
        runCatching {
            if (resources.isEmpty()) {
                emptyMap()
            } else {
                getMedicalDataSources(resources.map { it.dataSourceId }.distinct())
                    .associate { it.id to it.displayName }
            }
        }.getOrDefault(emptyMap())
    return mapHealthConnectMedicationResources(
        resources.mapNotNull(::parseMedicationResource),
        sourceNames,
    )
}

fun mapHealthConnectMedicationResources(
    resources: List<HealthConnectMedicationResourceData>,
    sourceNames: Map<String, String> = emptyMap(),
): List<HealthConnectMedicationSummary> {
    val medicationNames =
        resources
            .asSequence()
            .filter { it.resourceType == "Medication" }
            .mapNotNull { resource ->
                resource.medicationName?.let { (resource.sourceId to resource.resourceId) to it }
            }.toMap()
    return resources
        .mapNotNull { resource ->
            if (resource.resourceType !in setOf("MedicationRequest", "MedicationStatement")) return@mapNotNull null
            val referenceId = resource.medicationReference?.substringAfterLast('/')?.takeIf(String::isNotBlank)
            HealthConnectMedicationSummary(
                id = "${resource.sourceId}:${resource.resourceId}",
                name =
                    resource.medicationName
                        ?: referenceId?.let { medicationNames[resource.sourceId to it] }
                        ?: referenceId
                        ?: "Medication name unavailable",
                resourceType = resource.resourceType,
                status = resource.status,
                date = resource.date,
                source = sourceNames[resource.sourceId]?.takeIf(String::isNotBlank) ?: "Health Connect",
            )
        }.sortedWith(compareByDescending<HealthConnectMedicationSummary> { it.date.orEmpty() }.thenBy { it.name })
}

private fun parseMedicationResource(resource: MedicalResource): HealthConnectMedicationResourceData? =
    runCatching {
        val json = JSONObject(resource.fhirResource.data)
        val resourceType = json.string("resourceType") ?: return null
        val concept =
            when (resourceType) {
                "Medication" -> json.optJSONObject("code")
                else -> json.optJSONObject("medicationCodeableConcept")
            }
        val medicationReference = json.optJSONObject("medicationReference")
        HealthConnectMedicationResourceData(
            sourceId = resource.dataSourceId,
            resourceId = resource.id.fhirResourceId,
            resourceType = resourceType,
            medicationName = concept?.string("text") ?: concept?.codedLabel() ?: medicationReference?.string("display"),
            medicationReference = medicationReference?.string("reference"),
            status = json.string("status"),
            date = medicationDate(json),
        )
    }.getOrNull()

private fun JSONObject.codedLabel(): String? =
    optJSONArray("coding")?.let { codings ->
        (0 until codings.length()).firstNotNullOfOrNull { index ->
            codings.optJSONObject(index)?.let { coding -> coding.string("display") ?: coding.string("code") }
        }
    }

private fun medicationDate(json: JSONObject): String? =
    sequenceOf(
        json.string("authoredOn"),
        json.string("effectiveDateTime"),
        json.optJSONObject("effectivePeriod")?.string("start"),
        json.string("dateAsserted"),
    ).firstOrNull { !it.isNullOrBlank() }?.take(10)

private fun JSONObject.string(name: String): String? =
    opt(name)
        ?.takeUnless { it === JSONObject.NULL }
        ?.toString()
        ?.takeIf(String::isNotBlank)
