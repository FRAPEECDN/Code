package com.fp.boot_demo_web.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

/** Verifies the credential launcher with isolated process environments. */
class DatabaseCredentialEncryptorTest {

    @Test
    void encryptsCredentialsWithoutPrintingPlaintext() throws Exception {
        ProcessResult result = run(true, false);

        assertEquals(0, result.exitCode());
        assertTrue(result.output().contains("DB_USERNAME=ENC("));
        assertTrue(result.output().contains("DB_PASSWORD=ENC("));
        assertFalse(result.output().contains("test-database-user"));
        assertFalse(result.output().contains("test-database-password"));
    }

    @Test
    void rejectsMissingDatabasePassword() throws Exception {
        ProcessResult result = run(true, true);

        assertNotEquals(0, result.exitCode());
        assertTrue(result.output().contains("DB_PASSWORD environment variable is required"));
        assertFalse(result.output().contains("test-database-password"));
    }

    @Test
    void environmentKeyConfiguresEncryptor() throws Exception {
        ProcessResult result = run(EncryptionConfigCoverageProbe.class, true, false);

        assertEquals(0, result.exitCode());
        assertTrue(result.output().contains("encryptor configured"));
    }

    @Test
    void encryptionConfigurationRejectsMissingKey() throws Exception {
        ProcessResult result = run(EncryptionConfigCoverageProbe.class, false, false);

        assertNotEquals(0, result.exitCode());
        assertTrue(result.output().contains(
                "JASYPT_ENCRYPTOR_PASSWORD environment variable is not configured"));
    }

    private ProcessResult run(boolean includeKey, boolean omitDatabasePassword) throws Exception {
        return run(DatabaseCredentialEncryptor.class, includeKey, omitDatabasePassword);
    }

    private ProcessResult run(Class<?> mainClass, boolean includeKey, boolean omitDatabasePassword)
            throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();
        String classPath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        List<String> command = new ArrayList<>();
        command.add(java);
        ManagementFactory.getRuntimeMXBean().getInputArguments().stream()
                .filter(argument -> argument.startsWith("-javaagent:") && argument.contains("org.jacoco.agent"))
                .findFirst()
                .ifPresent(command::add);
        command.add("-cp");
        command.add(classPath);
        command.add(mainClass.getName());

        ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true);
        Map<String, String> environment = builder.environment();
        environment.remove("JASYPT_ENCRYPTOR_PASSWORD");
        environment.remove("DB_USERNAME");
        environment.remove("DB_PASSWORD");
        if (includeKey) {
            environment.put("JASYPT_ENCRYPTOR_PASSWORD", "coverage-test-key");
            environment.put("DB_USERNAME", "test-database-user");
            if (!omitDatabasePassword) {
                environment.put("DB_PASSWORD", "test-database-password");
            }
        }

        Process process = builder.start();
        if (!process.waitFor(30, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IOException("Credential launcher did not exit within 30 seconds");
        }
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new ProcessResult(process.exitValue(), output);
    }

    private record ProcessResult(int exitCode, String output) {
    }
}
