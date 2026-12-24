package com.vishwambhar.claude.tool;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DeveloperToolsTest {

    @Test
    void getServiceHealthReturnsStatusForSupportedService() {
        assertEquals(
                """
                Status: DEGRADED
                Database: UP
                Payment Gateway: DOWN
                """,
                DeveloperTools.getServiceHealth("payment-service"));
    }

    @Test
    void getIncidentDetailsReturnsDetailsForKnownIncident() {
        assertEquals(
                """
                Incident: Duplicate employee email
                Priority: MEDIUM
                Assigned team: Employee Backend Team
                Status: OPEN
                """,
                DeveloperTools.getIncidentDetails("INC-7421"));
    }

    @Test
    void getIncidentDetailsRejectsUnknownIncident() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> DeveloperTools.getIncidentDetails("INC-0000"));

        assertEquals("Incident not found: INC-0000", exception.getMessage());
    }
}
