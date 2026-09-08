package io.github.iamnicknack.hid4java.ffm;

import java.lang.foreign.MemorySegment;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public record MemorySegmentString(
        String value
) {
    private static final Charset WCHAR_CHARSET = System.getProperty("os.name").contains("Windows")
            ? StandardCharsets.UTF_16LE
            : StandardCharsets.UTF_32LE;

    public MemorySegment toMemorySegment(Charset charset) {
        return (value != null)
                ? MemorySegment.ofArray(value.getBytes(charset))
                : MemorySegment.NULL;
    }

    public MemorySegment toMemorySegment() {
        return toMemorySegment(WCHAR_CHARSET);
    }

    public static MemorySegmentString from(MemorySegment segment, Charset charset) {
        if (segment != null && !MemorySegment.NULL.equals(segment)) {
            MemorySegment s = segment.byteSize() == 0
                    ? segment.reinterpret(512)
                    : segment;
            return new MemorySegmentString(s.getString(0, charset));
        } else {
            return new MemorySegmentString(null);
        }
    }

    public static MemorySegmentString from(MemorySegment segment) {
        return from(segment, WCHAR_CHARSET);
    }
}
