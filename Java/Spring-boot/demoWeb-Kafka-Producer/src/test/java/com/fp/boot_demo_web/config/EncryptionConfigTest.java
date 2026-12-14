package com.fp.boot_demo_web.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Tests the encryptor configuration used for database credentials. */
class EncryptionConfigTest {

    /** Verifies encrypted credentials can be recovered with the same key. */
    @Test
    void encryptorCanRoundTripDatabaseCredentials() {
        var encryptor = EncryptionConfig.createEncryptor("test-only-key");
        String encrypted = encryptor.encrypt("test-database-secret");

        assertNotEquals("test-database-secret", encrypted);
        assertEquals("test-database-secret", encryptor.decrypt(encrypted));
    }

    @Test
    void configuredBeanEncryptsCredentialsUsingTheProcessKey() throws Exception {
        ProcessResult result = run("com.fp.boot_demo_web.config.EncryptionConfigTest$ConfigProbe",
                Map.of("JASYPT_ENCRYPTOR_PASSWORD", "test-process-key"));

        assertEquals(0, result.exitCode(), result.output());
        assertEquals("test-database-secret", createTestEncryptor().decrypt(result.output().trim()));
    }

    @Test
    void configuredBeanRejectsAMissingProcessKey() throws Exception {
        ProcessResult result = run("com.fp.boot_demo_web.config.EncryptionConfigTest$ConfigProbe", Map.of());

        assertNotEquals(0, result.exitCode());
        org.junit.jupiter.api.Assertions.assertTrue(result.output().contains(
                "JASYPT_ENCRYPTOR_PASSWORD environment variable is not configured"));
    }

    @Test
    void credentialCommandEncryptsBothDatabaseValuesAndRejectsMissingInputs() throws Exception {
        ProcessResult result = run("com.fp.boot_demo_web.config.DatabaseCredentialEncryptor",
                Map.of("JASYPT_ENCRYPTOR_PASSWORD", "test-process-key",
                        "DB_USERNAME", "test-user",
                        "DB_PASSWORD", "test-password"));

        assertEquals(0, result.exitCode(), result.output());
        String[] outputLines = result.output().split("\\R");
        assertEquals("test-user", createTestEncryptor().decrypt(encryptedValue(outputLines[0])));
        assertEquals("test-password", createTestEncryptor().decrypt(encryptedValue(outputLines[1])));
        org.junit.jupiter.api.Assertions.assertFalse(result.output().contains("test-password"));

        ProcessResult missingPassword = run("com.fp.boot_demo_web.config.DatabaseCredentialEncryptor",
                Map.of("JASYPT_ENCRYPTOR_PASSWORD", "test-process-key", "DB_USERNAME", "test-user"));

        assertNotEquals(0, missingPassword.exitCode());
        org.junit.jupiter.api.Assertions.assertTrue(missingPassword.output()
                .contains("DB_PASSWORD environment variable is required"));
    }

    private static ProcessResult run(String className, Map<String, String> environment) throws IOException,
            InterruptedException {
        String java = Path.of(System.getProperty("java.home"), "bin", "java.exe").toString();
        Path agent = Path.of(System.getProperty("user.home"), ".m2", "repository", "org", "jacoco",
                "org.jacoco.agent", "0.8.16", "org.jacoco.agent-0.8.16-runtime.jar");
        Path dataFile = Path.of("target", "jacoco.exec").toAbsolutePath();
        ProcessBuilder builder = new ProcessBuilder(java,
                "-javaagent:" + agent + "=destfile=" + dataFile + ",append=true",
                "-cp", System.getProperty("java.class.path"), className)
                .directory(Path.of(System.getProperty("user.dir")).toFile())
                .redirectErrorStream(true);
        builder.environment().clear();
        builder.environment().putAll(environment);
        Process process = builder.start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new ProcessResult(process.waitFor(), output);
    }

    private static org.jasypt.encryption.pbe.StandardPBEStringEncryptor createTestEncryptor() {
        return EncryptionConfig.createEncryptor("test-process-key");
    }

    private static String encryptedValue(String line) {
        return line.substring(line.indexOf("ENC(") + 4, line.length() - 1);
    }

    private record ProcessResult(int exitCode, String output) {
    }

    public static class ConfigProbe {
        public static void main(String[] args) {
            System.out.print(new EncryptionConfig().jasyptStringEncryptor().encrypt("test-database-secret"));
        }
    }
}
