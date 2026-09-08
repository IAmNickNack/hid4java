package io.github.iamnicknack.hid4java.ffm;

import io.github.iamnicknack.hid4java.Platform;

import java.io.IOException;
import java.io.InputStream;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;

public final class HidApiLibraryImpl implements HidApiLibrary, DarwinHidApiLibrary, LibusbHidApiLibrary {

    private final MethodHandle hid_init;
    private final MethodHandle hid_exit;
    private final MethodHandle hid_open;
    private final MethodHandle hid_close;
    private final MethodHandle hid_error;
    private final MethodHandle hid_read;
    private final MethodHandle hid_read_timeout;
    private final MethodHandle hid_write;
    private final MethodHandle hid_get_feature_report;
    private final MethodHandle hid_send_feature_report;
    private final MethodHandle hid_get_indexed_string;
    private final MethodHandle hid_get_report_descriptor;
    private final MethodHandle hid_get_device_info;
    private final MethodHandle hid_get_manufacturer_string;
    private final MethodHandle hid_get_product_string;
    private final MethodHandle hid_get_serial_number_string;
    private final MethodHandle hid_set_nonblocking;
    private final MethodHandle hid_enumerate;
    private final MethodHandle hid_free_enumeration;
    private final MethodHandle hid_open_path;
    private final MethodHandle hid_version_str;
    private final MethodHandle hid_darwin_set_open_exclusive;

    public HidApiLibraryImpl() {
        this(loadSymbolLookup(HidApi.useLibUsbVariant ? "hidapi-libusb" : "hidapi"));
    }

    public HidApiLibraryImpl(Path libraryPath) {
        this(SymbolLookup.libraryLookup(libraryPath, Arena.ofAuto()));
    }

    public HidApiLibraryImpl(SymbolLookup hidapi) {
        Linker linker = Linker.nativeLinker();

        // this function descriptor is used so frequently maybe just declare it once
        var commonFunctionDescriptor = FunctionDescriptor.of(
                ValueLayout.JAVA_INT, // Returns number of bytes written (or -1)
                ValueLayout.ADDRESS,  // Device pointer
                ValueLayout.ADDRESS,  // Pointer to the byte array/buffer
                ValueLayout.JAVA_LONG // Length of the buffer (size_t is 64-bit on macOS)
        );

        this.hid_init = linker.downcallHandle(
            hidapi.findOrThrow("hid_init"),
            FunctionDescriptor.ofVoid()
        );
        this.hid_exit = linker.downcallHandle(
            hidapi.findOrThrow("hid_exit"),
            FunctionDescriptor.ofVoid()
        );
        this.hid_open = linker.downcallHandle(
                hidapi.findOrThrow("hid_open"),
                FunctionDescriptor.of(
                        ValueLayout.ADDRESS,
                        ValueLayout.JAVA_SHORT,
                        ValueLayout.JAVA_SHORT,
                        ValueLayout.ADDRESS
                )
        );
        this.hid_close = linker.downcallHandle(
                hidapi.findOrThrow("hid_close"),
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS)
        );
        this.hid_error = linker.downcallHandle(
                hidapi.findOrThrow("hid_error"),
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS)
        );
        this.hid_read = linker.downcallHandle(
                hidapi.findOrThrow("hid_read"),
                commonFunctionDescriptor
        );
        this.hid_read_timeout = linker.downcallHandle(
                hidapi.findOrThrow("hid_read_timeout"),
                // add the timeout argument
                commonFunctionDescriptor.appendArgumentLayouts(ValueLayout.JAVA_INT)
        );
        this.hid_write = linker.downcallHandle(
                hidapi.findOrThrow("hid_write"),
                commonFunctionDescriptor
        );
        this.hid_get_feature_report = linker.downcallHandle(
                hidapi.findOrThrow("hid_get_feature_report"),
                commonFunctionDescriptor
        );
        this.hid_send_feature_report = linker.downcallHandle(
                hidapi.findOrThrow("hid_send_feature_report"),
                commonFunctionDescriptor
        );
        this.hid_get_indexed_string = linker.downcallHandle(
                hidapi.findOrThrow("hid_get_indexed_string"),
                FunctionDescriptor.of(
                        ValueLayout.JAVA_INT, // Returns number of bytes written (or -1)
                        ValueLayout.ADDRESS,  // Device pointer
                        ValueLayout.JAVA_INT, // Index
                        ValueLayout.ADDRESS,  // Pointer to the byte array/buffer
                        ValueLayout.JAVA_LONG // Length of the buffer (size_t is 64-bit on macOS)
                )
        );
        this.hid_get_report_descriptor = linker.downcallHandle(
                hidapi.findOrThrow("hid_get_report_descriptor"),
                commonFunctionDescriptor
        );
        this.hid_get_device_info = linker.downcallHandle(
            hidapi.findOrThrow("hid_get_device_info"),
            FunctionDescriptor.of(
                    ValueLayout.ADDRESS,  // Returns pointer to HidDeviceInfo
                    ValueLayout.ADDRESS   // Device pointer
            )
        );
        this.hid_get_manufacturer_string = linker.downcallHandle(
                hidapi.findOrThrow("hid_get_manufacturer_string"),
                commonFunctionDescriptor
        );
        this.hid_get_product_string = linker.downcallHandle(
                hidapi.findOrThrow("hid_get_product_string"),
                commonFunctionDescriptor
        );
        this.hid_get_serial_number_string = linker.downcallHandle(
                hidapi.findOrThrow("hid_get_serial_number_string"),
                commonFunctionDescriptor
        );
        this.hid_set_nonblocking = linker.downcallHandle(
                hidapi.findOrThrow("hid_set_nonblocking"),
                FunctionDescriptor.of(
                        ValueLayout.JAVA_INT, // Returns 0 on success, -1 on failure
                        ValueLayout.ADDRESS,  // Device pointer
                        ValueLayout.JAVA_INT  // Non-blocking flag
                )
        );
        this.hid_enumerate = linker.downcallHandle(
                hidapi.findOrThrow("hid_enumerate"),
                FunctionDescriptor.of(
                        ValueLayout.ADDRESS,    // Returns pointer to HidDeviceInfo
                        ValueLayout.JAVA_SHORT, // Vendor ID
                        ValueLayout.JAVA_SHORT  // Product ID
                )
        );
        this.hid_free_enumeration = linker.downcallHandle(
                hidapi.findOrThrow("hid_free_enumeration"),
                FunctionDescriptor.ofVoid(
                        ValueLayout.ADDRESS // Returns version string
                )
        );
        this.hid_open_path = linker.downcallHandle(
                hidapi.findOrThrow("hid_open_path"),
                FunctionDescriptor.of(
                        ValueLayout.ADDRESS, // Returns device pointer
                        ValueLayout.ADDRESS  // Path to the device
                )
        );
        this.hid_version_str = linker.downcallHandle(
                hidapi.findOrThrow("hid_version_str"),
                FunctionDescriptor.of(
                        ValueLayout.ADDRESS // Returns version string
                )
        );
        this.hid_darwin_set_open_exclusive = hidapi.find("hid_darwin_set_open_exclusive")
                .map(segment -> linker.downcallHandle(
                        segment,
                        FunctionDescriptor.ofVoid(
                                ValueLayout.JAVA_INT  // Non-blocking flag
                        )
                ))
                .orElse(null);
    }

    @Override
    public void hid_init() {
        invoke(() -> {
            hid_init.invokeExact();
            return null;
        });
    }

    @Override
    public void hid_exit() {
        invoke(() -> {
            hid_exit.invokeExact();
            return null;
        });
    }

    @Override
    public MemorySegment hid_open(short vendor_id, short product_id, MemorySegment serial_number) {
        return invoke(() -> (MemorySegment) hid_open.invokeExact(vendor_id, product_id, serial_number));
    }

    @Override
    public void hid_close(MemorySegment device) {
        invoke(() -> {
            hid_close.invokeExact(device);
            return null;
        });
    }

    @Override
    public MemorySegment hid_error(MemorySegment device) {
        return invoke(() -> (MemorySegment) hid_error.invokeExact(device));
    }

    @Override
    public int hid_read(MemorySegment device, MemorySegment bytes, int length) {
        return invoke(() -> (int) hid_read.invokeExact(device, bytes, (long) length));
    }

    @Override
    public int hid_read_timeout(MemorySegment device, MemorySegment bytes, int length, int timeout) {
        return invoke(() -> (int) hid_read_timeout.invokeExact(device, bytes, (long) length, timeout));
    }

    @Override
    public int hid_write(MemorySegment device, MemorySegment data, int len) {
        return invoke(() -> (int) hid_write.invokeExact(device, data, (long) len));
    }

    @Override
    public int hid_get_feature_report(MemorySegment device, MemorySegment data, int length) {
        return invoke(() -> (int) hid_get_feature_report.invokeExact(device, data, (long) length));
    }

    @Override
    public int hid_send_feature_report(MemorySegment device, MemorySegment data, int length) {
        return invoke(() -> (int) hid_send_feature_report.invokeExact(device, data, (long) length));
    }

    @Override
    public int hid_get_indexed_string(MemorySegment device, int idx, MemorySegment string, int len) {
        return invoke(() -> (int) hid_get_indexed_string.invokeExact(device, idx, string, (long) len));
    }

    @Override
    public int hid_get_report_descriptor(MemorySegment device, MemorySegment buffer, int size) {
        return invoke(() -> (int) hid_get_report_descriptor.invokeExact(device, buffer, (long) size));
    }

    @Override
    public MemorySegment hid_get_device_info(MemorySegment device) {
        return invoke(() -> (MemorySegment) hid_get_device_info.invokeExact(device));
    }

    @Override
    public int hid_get_manufacturer_string(MemorySegment device, MemorySegment str, int len) {
        return invoke(() -> (int) hid_get_manufacturer_string.invokeExact(device, str, (long) len));
    }

    @Override
    public int hid_get_product_string(MemorySegment device, MemorySegment str, int len) {
        return invoke(() -> (int) hid_get_product_string.invokeExact(device, str, (long) len));
    }

    @Override
    public int hid_get_serial_number_string(MemorySegment device, MemorySegment str, int len) {
        return invoke(() -> (int) hid_get_serial_number_string.invokeExact(device, str, (long) len));
    }

    @Override
    public int hid_set_nonblocking(MemorySegment device, int nonblock) {
        return invoke(() -> (int) hid_set_nonblocking.invokeExact(device, nonblock));
    }

    @Override
    public MemorySegment hid_enumerate(short vendor_id, short product_id) {
        return invoke(() -> (MemorySegment) hid_enumerate.invokeExact(vendor_id, product_id));
    }

    @Override
    public void hid_free_enumeration(MemorySegment devs) {
        invoke(() -> {
            hid_free_enumeration.invokeExact(devs);
            return null;
        });
    }

    @Override
    public MemorySegment hid_open_path(MemorySegment path) {
        return invoke(() -> (MemorySegment) hid_open_path.invokeExact(path));
    }

    @Override
    public MemorySegment hid_version_str() {
        return invoke(() -> (MemorySegment) hid_version_str.invokeExact());
    }

    @Override
    public void hid_darwin_set_open_exclusive(int nonBlocking) {
        if (hid_darwin_set_open_exclusive != null) {
            invoke(() -> {
                hid_darwin_set_open_exclusive.invokeExact(nonBlocking);
                return null;
            });
        } else {
            throw new UnsupportedOperationException("hid_darwin_set_open_exclusive is not supported");
        }
    }

    private <T> T invoke(Invocation<T> invocation) {
        try {
            return invocation.invoke();
        } catch (Throwable throwable) {
            throw new InvocationException(throwable);
        }
    }

    @FunctionalInterface
    private interface Invocation<T> {
        T invoke() throws Throwable;
    }

    public static class InvocationException extends RuntimeException {
        public InvocationException(Throwable cause) {
            super(cause);
        }
    }

    /**
     * Utility method to load the native library from the resources folder and return a SymbolLookup for it.
     * @param libraryName the name of the library to load
     * @return a SymbolLookup for the loaded library
     */
    private static SymbolLookup loadSymbolLookup(String libraryName) {
        String libraryPath = String.format("/%s-%s/lib%s.%s",
                Platform.RESOURCE_PREFIX,
                Platform.NORM_ARCH,
                libraryName,
                Platform.ARCH_LIB_EXTENSION
        );

        Path outputPath = Paths.get(String.format("%s/%s.%s", System.getProperty("java.io.tmpdir"), libraryName, Platform.ARCH_LIB_EXTENSION));

        if (!Files.exists(outputPath)) {
            try (InputStream inputStream = HidApiLibraryImpl.class.getResourceAsStream(libraryPath)) {
                Objects.requireNonNull(inputStream, "Failed to load resource: " + libraryPath);
                Files.copy(inputStream, outputPath);
            } catch (IOException e) {
                throw new RuntimeException("Failed to copy library: " + libraryName, e);
            }
        }

        return SymbolLookup.libraryLookup(outputPath, Arena.ofAuto());
    }
}
