package io.github.iamnicknack.hid4java;

/**
 * Helper to provide compatibility with JNA's Platform class.
 */
public class Platform {

    public static final String ARCH = System.getProperty("os.arch");
    public static final String RESOURCE_PREFIX = switch (System.getProperty("os.name").toLowerCase()) {
        case "mac os x" -> "darwin";
        case "linux" -> "linux";
        case "windows" -> "windows";
        default -> throw new IllegalStateException("Unsupported OS: " + System.getProperty("os.name"));
    };
    public static final String NORM_ARCH = switch (ARCH) {
        case "x86_64", "x86-64", "amd64" -> "x86_64";
        case "aarch64", "arm64" -> "aarch64";
        default -> throw new IllegalStateException("Unsupported architecture: " + ARCH);
    };
    public static final String ARCH_LIB_EXTENSION = switch (RESOURCE_PREFIX) {
        case "darwin" -> "dylib";
        case "linux" -> "so";
        case "windows" -> "dll";
        default -> throw new IllegalStateException("Unsupported OS: " + ARCH);
    };

    public static boolean isLinux() {
        return RESOURCE_PREFIX.equals("linux");
    }
}
