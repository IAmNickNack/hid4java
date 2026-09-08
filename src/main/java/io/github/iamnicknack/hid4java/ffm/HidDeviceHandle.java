package io.github.iamnicknack.hid4java.ffm;

import java.lang.foreign.MemorySegment;

public record HidDeviceHandle(
        MemorySegment segment
) {
}
