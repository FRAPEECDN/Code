package com.fp.boot_demo_web.observability;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class TelemetryRuntimeTest {

    @Test
    void rejectsBlankServiceAndCollectorNames() {
        assertThrows(IllegalArgumentException.class, () -> TelemetryRuntime.connect(" ", "http://localhost:4318"));
        assertThrows(IllegalArgumentException.class, () -> TelemetryRuntime.connect("demo", " "));
    }

    @Test
    void createsAndClosesRuntimeForSlashTerminatedCollectorUrl() {
        TelemetryRuntime runtime = TelemetryRuntime.connect("demo", "http://localhost:4318/");

        runtime.close();
    }
}
