package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class HealthConnectMedicationImporterTest {
    @Test
    fun showsRequestsAndStatementsWithTheirSourceStatusAndMedicationReference() {
        val resources =
            listOf(
                HealthConnectMedicationResourceData(
                    "clinic-source",
                    "med-1",
                    "Medication",
                    medicationName = "Example medicine",
                ),
                HealthConnectMedicationResourceData(
                    "clinic-source",
                    "request-1",
                    "MedicationRequest",
                    medicationReference = "Medication/med-1",
                    status = "active",
                    date = "2026-03-12",
                ),
                HealthConnectMedicationResourceData(
                    "clinic-source",
                    "statement-1",
                    "MedicationStatement",
                    medicationName = "Another medicine",
                    status = "completed",
                    date = "2025-04-02",
                ),
            )

        val records = mapHealthConnectMedicationResources(resources, mapOf("clinic-source" to "Clinic records"))

        assertEquals(2, records.size)
        assertEquals("Example medicine", records[0].name)
        assertEquals("MedicationRequest", records[0].resourceType)
        assertEquals("active", records[0].status)
        assertEquals("2026-03-12", records[0].date)
        assertEquals("Clinic records", records[0].source)
        assertEquals("Another medicine", records[1].name)
        assertEquals("MedicationStatement", records[1].resourceType)
        assertEquals("completed", records[1].status)
        assertEquals("2025-04-02", records[1].date)
    }

    @Test
    fun skipsMedicationDefinitionsWhenThereAreNoMedicationEvents() {
        val records =
            mapHealthConnectMedicationResources(
                listOf(
                    HealthConnectMedicationResourceData("source", "med-1", "Medication", medicationName = "Definition"),
                ),
            )
        assertEquals(emptyList(), records)
    }
}
