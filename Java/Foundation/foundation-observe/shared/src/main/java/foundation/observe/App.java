package foundation.observe;

/**
 * Runs a short telemetry scenario against the local or configured OTLP collector.
 */
public final class App {
    private App() {
    }

    /**
     * Emits two successful operations and one intentional failure for inspection in the
     * configured observability backend.
     *
     * <p>{@code OTEL_SERVICE_NAME} and {@code OTEL_EXPORTER_OTLP_ENDPOINT} can override the
     * default service name and collector base URL.
     *
     * @param args unused command-line arguments
     */
    public static void main(String[] args) {
        String serviceName = System.getenv().getOrDefault("OTEL_SERVICE_NAME", "foundation-observe");
        String endpoint = System.getenv().getOrDefault(
                "OTEL_EXPORTER_OTLP_ENDPOINT",
                "http://localhost:4318");

        try (TelemetryRuntime runtime = TelemetryRuntime.connect(serviceName, endpoint)) {
            TelemetryDemo demo = new TelemetryDemo(runtime.openTelemetry());
            System.out.println(demo.process("sample-order-1"));
            System.out.println(demo.process("sample-order-2"));
            // Keep the demo process successful while still exporting one failed operation.
            try {
                demo.process("");
            } catch (IllegalArgumentException expectedDemoFailure) {
                System.out.println("Recorded expected failure: " + expectedDemoFailure.getMessage());
            }
        }
    }
}
