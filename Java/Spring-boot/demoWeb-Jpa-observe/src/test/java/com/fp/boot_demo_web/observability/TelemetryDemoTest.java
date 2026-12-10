package com.fp.boot_demo_web.observability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import io.opentelemetry.api.OpenTelemetry;

class TelemetryDemoTest {
    @Test
    void processesNonBlankItem() {
        TelemetryDemo demo = new TelemetryDemo(OpenTelemetry.noop());

        assertEquals("processed sample-order", demo.process("sample-order"));
    }

    @Test
    void rejectsBlankItem() {
        TelemetryDemo demo = new TelemetryDemo(OpenTelemetry.noop());

        assertThrows(IllegalArgumentException.class, () -> demo.process(" "));
    }
}
