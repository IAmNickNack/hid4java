package io.github.iamnicknack.hid4java.ffm;

import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.StructLayout;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.NoSuchElementException;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_SHORT;

public record HidDeviceInfo(
    String path,
    short vendorId,
    short productId,
    String serialNumber,
    short releaseNumber,
    String manufacturerString,
    String productString,
    short usagePage,
    short usage,
    int interfaceNumber,
    MemorySegment next,
    int busType,
    MemorySegment segment
) {

  public static final StructLayout LAYOUT = MemoryLayout.structLayout(
    ADDRESS.withName("path"),
    JAVA_SHORT.withName("vendor_id"),
    JAVA_SHORT.withName("product_id"),
    MemoryLayout.paddingLayout(4),
    ADDRESS.withName("serial_number"),
    JAVA_SHORT.withName("release_number"),
    MemoryLayout.paddingLayout(6),
    ADDRESS.withName("manufacturer_string"),
    ADDRESS.withName("product_string"),
    JAVA_SHORT.withName("usage_page"),
    JAVA_SHORT.withName("usage"),
    JAVA_INT.withName("interface_number"),
    ADDRESS.withName("next"),
    JAVA_INT.withName("bus_type"),
    MemoryLayout.paddingLayout(4)
  );

  private static long offsetFor(String fieldName) {
    return LAYOUT.byteOffset(MemoryLayout.PathElement.groupElement(fieldName));
  }

  public static HidDeviceInfo from(MemorySegment segment) {
    return new HidDeviceInfo(
            MemorySegmentString.from(segment.get(ADDRESS, offsetFor("path")), StandardCharsets.UTF_8).value(),
            segment.get(JAVA_SHORT, offsetFor("vendor_id")),
            segment.get(JAVA_SHORT, offsetFor("product_id")),
            MemorySegmentString.from(segment.get(ADDRESS, offsetFor("serial_number"))).value(),
            segment.get(JAVA_SHORT, offsetFor("release_number")),
            MemorySegmentString.from(segment.get(ADDRESS, offsetFor("manufacturer_string"))).value(),
            MemorySegmentString.from(segment.get(ADDRESS, offsetFor("product_string"))).value(),
            segment.get(JAVA_SHORT, offsetFor("usage_page")),
            segment.get(JAVA_SHORT, offsetFor("usage")),
            segment.get(JAVA_INT, offsetFor("interface_number")),
            segment.get(ADDRESS, offsetFor("next")),
            segment.get(JAVA_INT, offsetFor("bus_type")),
            segment
    );
  }

  public static class HidDeviceInfoIterator implements Iterator<HidDeviceInfo> {

    private HidDeviceInfo current;

    public HidDeviceInfoIterator(HidDeviceInfo root) {
      this.current = root;
    }

    @Override
    public boolean hasNext() {
      if (current.next.equals(MemorySegment.NULL)) {
        return false;
      }
      return !current.next.equals(MemorySegment.NULL);
    }

    @Override
    public HidDeviceInfo next() {
      if (hasNext()) {
        var segment = current.next.reinterpret(LAYOUT.byteSize());
        current = from(segment);
        return current;
      }
      throw new NoSuchElementException();
    }
  }
}
