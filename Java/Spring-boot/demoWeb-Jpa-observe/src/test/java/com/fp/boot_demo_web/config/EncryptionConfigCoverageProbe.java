package com.fp.boot_demo_web.config;

/** Child-process entry point for exercising environment-backed encryption setup. */
public final class EncryptionConfigCoverageProbe {

    private EncryptionConfigCoverageProbe() {
    }

    public static void main(String[] args) {
        var encryptor = new EncryptionConfig().jasyptStringEncryptor();
        String encrypted = encryptor.encrypt("test-configuration-value");
        if (!"test-configuration-value".equals(encryptor.decrypt(encrypted))) {
            throw new IllegalStateException("Configured encryptor failed to round-trip a value");
        }
        System.out.println("encryptor configured");
    }
}
