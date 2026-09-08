/*
 * The MIT License (MIT)
 *
 * Copyright (c) 2014-2015 Gary Rowe
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 *
 */

package io.github.iamnicknack.hid4java.ffm;

import io.github.iamnicknack.hid4java.HidServices;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

/**
 * JNA utility class to provide the following to low level operations:
 * <ul>
 * <li>Direct access to the HID API library through JNA</li>
 * </ul>
 *
 * @since 0.0.1
 */
public class HidApi {

  /**
   * Default length for wide string buffer
   */
  private static final int WSTR_LEN = 512;

  /**
   * Error message if device is not initialised
   */
  private static final String DEVICE_NULL = "Device not initialised";

  /**
   * Device error code
   */
  private static final int DEVICE_ERROR = -2;

  /**
   * Enables use of the libusb variant of the hidapi native library when running on a Linux platform.
   * <br>
   * The default is hidraw which enables Bluetooth devices but requires udev rules.
   */
  public static boolean useLibUsbVariant = false;

  /**
   * When false - all devices will be opened in exclusive mode. (Default)
   * When true - all devices will be opened in non-exclusive mode.
   * <br>
   * See {@link DarwinHidApiLibrary#hid_darwin_set_open_exclusive(int)} for more information.
   */
  public static boolean darwinOpenDevicesNonExclusive = false;

  /**
   * Enables HID traffic logging to stdout to assist debugging. This will show all bytes (including the extra report ID)
   * that were sent or received via HIDAPI buffers. It does not log direct string calls (e.g. getEnumeratedString()).
   * <br>
   * Format is '&gt;' for host to device then '[count]' then hex bytes.
   * <br>
   * This may present a security issue if left enabled in production, although a packet sniffer would see the same data.
   */
  public static boolean logTraffic = false;

  /**
   * The HID API library
   */
  private static HidApiLibrary hidApiLibrary;

  /**
   * Open a HID device using a Vendor ID (VID), Product ID (PID) and optionally a serial number
   *
   * @param vendor       The vendor ID
   * @param product      The product ID
   * @param serialNumber The serial number
   * @return The device or null if not found
   */
  public static HidDeviceHandle open(int vendor, int product, String serialNumber) {

    // Attempt to open the device
    MemorySegment p = hidApiLibrary.hid_open(
      (short) vendor,
      (short) product,
      serialNumber == null ? MemorySegment.NULL : new MemorySegmentString(serialNumber).toMemorySegment()
    );

    if (!MemorySegment.NULL.equals(p)) {
      // Wrap the structure
      return new HidDeviceHandle(p);
    }

    return null;

  }

  /**
   * Initialise the HID API library. Should always be called before using any other API calls.
   */
  public static void init() {

    hidApiLibrary = new HidApiLibraryImpl();

    hidApiLibrary.hid_init();

    if (hidApiLibrary instanceof DarwinHidApiLibrary) {
      ((DarwinHidApiLibrary) hidApiLibrary).hid_darwin_set_open_exclusive(darwinOpenDevicesNonExclusive ? 0 : 1);
    }
  }

  /**
   * Finalise the HID API library
   */
  public static void exit() {
    hidApiLibrary.hid_exit();
  }

  /**
   * Open a HID device by its path name
   *
   * @param path The device path (e.g. "0003:0002:00")
   * @return The device or null if not found
   */
  public static HidDeviceHandle open(String path) {
    try (var allocator = Arena.ofConfined()) {
      MemorySegment segment = allocator.allocateFrom(path);
      MemorySegment p = hidApiLibrary.hid_open_path(segment);
      return (!MemorySegment.NULL.equals(p)) ? new HidDeviceHandle(p) : null;
    }
  }

  /**
   * Close a HID device
   *
   * @param device The HID device structure
   */
  public static void close(HidDeviceHandle device) {

    if (device != null) {
      hidApiLibrary.hid_close(device.segment());
    }

  }

  /**
   * Enumerate the attached HID devices
   *
   * @param vendor  The vendor ID
   * @param product The product ID
   * @return The device info of the matching device
   */
  public static HidDeviceInfo enumerateDevices(int vendor, int product) {

    var segment = hidApiLibrary.hid_enumerate((short) vendor, (short) product);
    return (!MemorySegment.NULL.equals(segment)) ? HidDeviceInfo.from(segment.reinterpret(HidDeviceInfo.LAYOUT.byteSize())) : null;

  }

  /**
   * Free an enumeration linked list
   *
   * @param list The list to free
   */
  public static void freeEnumeration(HidDeviceInfo list) {

    hidApiLibrary.hid_free_enumeration(list.segment());

  }

  /**
   * @param device The HID device structure
   * @return A string describing the last error which occurred
   */
  public static String getLastErrorMessage(HidDeviceHandle device) {

    if (MemorySegment.NULL.equals(device.segment())) {
      return DEVICE_NULL;
    }

    // TODO: this is probably wrong
    MemorySegment p = hidApiLibrary.hid_error(device.segment());

    return MemorySegmentString.from(p).value();
  }

  public static HidDeviceInfo getDeviceInfo(HidDeviceHandle device) {

    if (MemorySegment.NULL.equals(device.segment())) {
      return null;
    }

    MemorySegment p = hidApiLibrary.hid_get_device_info(device.segment());
    return (!MemorySegment.NULL.equals(p))
            ? HidDeviceInfo.from(p.reinterpret(HidDeviceInfo.LAYOUT.byteSize()))
            : null;
  }

  /**
   * @param device The HID device
   * @return The device manufacturer string
   */
  public static String getManufacturer(HidDeviceHandle device) {

    if (MemorySegment.NULL.equals(device.segment())) {
      return DEVICE_NULL;
    }

    try (var allocator = Arena.ofConfined()) {
      var buffer = allocator.allocate(WSTR_LEN);
      hidApiLibrary.hid_get_manufacturer_string(device.segment(), buffer, WSTR_LEN);

      return MemorySegmentString.from(buffer).value();
    }
  }

  /**
   * @param device The HID device
   * @return The device product ID
   */
  public static String getProductId(HidDeviceHandle device) {

    if (MemorySegment.NULL.equals(device.segment())) {
      return DEVICE_NULL;
    }

    try (var allocator = Arena.ofConfined()) {
      var buffer = allocator.allocate(WSTR_LEN);
      hidApiLibrary.hid_get_product_string(device.segment(), buffer, WSTR_LEN);

      return MemorySegmentString.from(buffer).value();
    }
  }

  /**
   * @param device The HID device
   * @return The device serial number
   */
  public static String getSerialNumber(HidDeviceHandle device) {

    if (MemorySegment.NULL.equals(device.segment())) {
      return DEVICE_NULL;
    }

    try (var allocator = Arena.ofConfined()) {
      var buffer = allocator.allocate(WSTR_LEN);
      hidApiLibrary.hid_get_serial_number_string(device.segment(), buffer, WSTR_LEN);

      return MemorySegmentString.from(buffer).value();
    }
  }

  /**
   * Set the device handle to be non-blocking
   * <br>
   * In non-blocking mode calls to hid_read() will return immediately with a value of 0 if there is no data to be read.
   * In blocking mode, hid_read() will wait (block) until there is data to read before returning
   * <br>
   * Non-blocking can be turned on and off at any time
   *
   * @param device      The HID device
   * @param nonBlocking True if non-blocking mode is required
   * @return True if successful
   */
  public static boolean setNonBlocking(HidDeviceHandle device, boolean nonBlocking) {

    return !MemorySegment.NULL.equals(device.segment()) && 0 == hidApiLibrary.hid_set_nonblocking(device.segment(), nonBlocking ? 1 : 0);

  }

  /**
   * Read an Input report from a HID device
   * Input reports are returned to the host through the INTERRUPT IN endpoint. The first byte
   * will contain the Report ID if the device uses numbered reports.
   *
   * @param device The HID device
   * @param buffer The buffer to read into (allow an extra byte if device supports multiple report IDs)
   * @return The actual number of bytes read and -1 on error. If no packet was available to be read
   * and the handle is in non-blocking mode, this function returns 0.
   */
  public static int read(HidDeviceHandle device, byte[] buffer) {

    if (MemorySegment.NULL.equals(device.segment()) || buffer == null) {
      return DEVICE_ERROR;
    }

    try (var allocator = Arena.ofConfined()) {
      var segment = allocator.allocate(buffer.length);

      int result = hidApiLibrary.hid_read(device.segment(), segment, buffer.length);

      if (result > 0) {
        System.arraycopy(segment.toArray(ValueLayout.JAVA_BYTE), 0, buffer, 0, result);
      }

      // TODO: something here
//    if (result > 0) {
//      logTraffic(segment, false);
//    }

      return result;
    }

  }

  /**
   * Read an Input report from a HID device with timeout
   *
   * @param device        The HID device
   * @param buffer        The buffer to read into
   * @param timeoutMillis The number of milliseconds to wait before giving up
   * @return The actual number of bytes read and -1 on error. If no packet was available to be read within
   * the timeout period returns 0.
   */
  public static int read(HidDeviceHandle device, byte[] buffer, int timeoutMillis) {

    if (MemorySegment.NULL.equals(device.segment()) || buffer == null) {
      return DEVICE_ERROR;
    }

    try (var allocator = Arena.ofConfined()) {
      var segment = allocator.allocate(buffer.length);

      int result = hidApiLibrary.hid_read_timeout(device.segment(), segment, buffer.length, timeoutMillis);

      if (result > 0) {
        System.arraycopy(segment.toArray(ValueLayout.JAVA_BYTE), 0, buffer, 0, result);
      }
      return result;
    }
    // TODO: something here
//    if (result > 0) {
//      logTraffic(segment, false);
//    }
  }

  /**
   * Get a feature report from a HID device
   * <b>HID API notes</b>
   * <br>
   * Under the covers the HID library will set the first byte of data[] to the Report ID of the report to be read.
   * Upon return, the first byte will still contain the Report ID, and the report data will start in data[1]
   * This method handles all the wide string and array manipulation for you
   *
   * @param device   The HID device
   * @param data     The buffer to contain the report
   * @param reportId The report ID (or (byte) 0x00)
   * @return The number of bytes read plus one for the report ID (which has been removed from the first byte), or -1 on error.
   */
  public static int getFeatureReport(HidDeviceHandle device, byte[] data, byte reportId) {

    if (MemorySegment.NULL.equals(device.segment()) || data == null) {
      return DEVICE_ERROR;
    }

    // Create a large buffer
    try (var allocator = Arena.ofConfined()) {
      var segment = allocator.allocate(WSTR_LEN);
      segment.set(ValueLayout.JAVA_BYTE, 0, reportId);
      int res = hidApiLibrary.hid_get_feature_report(device.segment(), segment, data.length + 1);

      if (res == -1) {
        return res;
      }

      // Avoid index out of bounds exception
      var tmp = segment.toArray(ValueLayout.JAVA_BYTE);
      System.arraycopy(tmp, 1, data, 0, Math.min(res, data.length));


      // TODO: something here
//    logTraffic(report, false);

      return res;
    }

  }

  /**
   * Send a Feature report to the device using a simplified interface
   * <b>HID API notes</b>
   * <br>
   * Under the covers, feature reports are sent over the Control endpoint as a Set_Report transfer.
   * The first byte of data[] must contain the Report ID. For devices which only support a single report,
   * this must be set to 0x0. The remaining bytes contain the report data
   * Since the Report ID is mandatory, calls to hid_send_feature_report() will always contain one more byte than
   * the report contains.
   * <br>
   * For example, if a hid report is 16 bytes long, 17 bytes must be passed to
   * hid_send_feature_report(): the Report ID (or 0x00, for devices which do not use numbered reports), followed by
   * the report data (16 bytes). In this example, the bytes written would be 17.
   * <br>
   * This method handles all the array manipulation for you
   *
   * @param device   The HID device
   * @param data     The feature report data (will be widened and have the report ID pre-pended)
   * @param reportId The report ID (or (byte) 0x00)
   * @return This function returns the actual number of bytes written and -1 on error.
   */
  public static int sendFeatureReport(HidDeviceHandle device, byte[] data, byte reportId) {

    if (MemorySegment.NULL.equals(device.segment()) || data == null) {
      return DEVICE_ERROR;
    }

    try (var allocator = Arena.ofConfined()) {
      MemorySegment segment = allocator.allocate(data.length + 1);
      segment.set(ValueLayout.JAVA_BYTE, 0, reportId);

      System.arraycopy(data, 0, segment.toArray(ValueLayout.JAVA_BYTE), 1, data.length);

      // TODO: something here
//    logTraffic(segment, true);

      return hidApiLibrary.hid_send_feature_report(device.segment(), segment, segment.toArray(ValueLayout.JAVA_BYTE).length);
    }
  }

  /**
   * Write an Output report to a HID device using a simplified interface
   * <b>HID API notes</b>
   * <br>
   * In USB HID the first byte of the data packet must contain the Report ID.
   * For devices which only support a single report, this must be set to 0x00.
   * The remaining bytes contain the report data. Since the Report ID is mandatory,
   * calls to <code>hid_write()</code> will always contain one more byte than the report
   * contains.
   * <br>
   * For example, if a HID report is 16 bytes long, 17 bytes must be passed to <code>hid_write()</code>,
   * the Report ID (or 0x00, for devices with a single report), followed by the report data (16 bytes).
   * In this example, the length passed in would be 17.
   * <code>hid_write()</code> will send the data on the first OUT endpoint, if one exists.
   * If it does not, it will send the data through the Control Endpoint (Endpoint 0)
   *
   * @param device   The device
   * @param data     The report data to write (should not include the Report ID)
   * @param len      The length of the report data (should not include the Report ID)
   * @param reportId The report ID (or (byte) 0x00)
   * @return The number of bytes written, or -1 if an error occurs
   */
  public static int write(HidDeviceHandle device, byte[] data, int len, byte reportId) {

    // Fail fast
    if (MemorySegment.NULL.equals(device.segment()) || data == null) {
      return DEVICE_ERROR;
    }

    // Precondition checks
    if (data.length < len) {
      len = data.length;
    }

    try (var allocator = Arena.ofConfined()) {
      // Put report ID into position 0 and fill out buffer
      MemorySegment segment = allocator.allocate(len + 1);
      segment.set(ValueLayout.JAVA_BYTE, 0, reportId);
      if (len >= 1) {
        segment.asSlice(1).copyFrom(MemorySegment.ofArray(data));
      }

      // TODO: something here
//    logTraffic(report, true);

      return hidApiLibrary.hid_write(device.segment(), segment, (int) segment.byteSize());
    }
  }

  /**
   * Get a string from a HID device, based on its string index
   *
   * @param device The HID device
   * @param idx    The index
   * @return The string
   */
  public static String getIndexedString(HidDeviceHandle device, int idx) {

    if (MemorySegment.NULL.equals(device.segment())) {
      return DEVICE_NULL;
    }
    try (var allocator = Arena.ofConfined()) {
      MemorySegment segment = allocator.allocate(WSTR_LEN);
      int res = hidApiLibrary.hid_get_indexed_string(device.segment(), idx, segment, WSTR_LEN);

      return res == -1 ? null : MemorySegmentString.from(segment).value();
    }
  }

  /**
   * Get a report descriptor from a HID device
   * <br>
   * User has to provide a preallocated buffer (4096 bytes recommended) where descriptor will be copied to
   * <br>
   * @param device The HID device
   * @param buffer The buffer to copy descriptor into.
   * @param size   The size of the buffer in bytes.
   * @return A non-negative number of bytes actually copied, or -1 on error.
   * @since 0.14.0 hidapi
   */
  public static int getReportDescriptor(HidDeviceHandle device, byte[] buffer, int size) {

    if (MemorySegment.NULL.equals(device.segment())) {
      return -1;
    }

    try (var allocator = Arena.ofConfined()) {
      MemorySegment segment = allocator.allocate(size);
      int result = hidApiLibrary.hid_get_report_descriptor(device.segment(), segment, size);
      System.arraycopy(segment.toArray(ValueLayout.JAVA_BYTE), 0, buffer, 0, result);
      return result;
    }
  }

//  /**
//   * @param buffer  The buffer to serialise for traffic
//   * @param isWrite True if writing (from host to device)
//   */
//  private static void logTraffic(WideStringBuffer buffer, boolean isWrite) {
//    if (HidApi.logTraffic && buffer != null && buffer.size() > 0) {
//      if (isWrite) {
//        System.out.print("> ");
//      } else {
//        System.out.print("< ");
//      }
//      System.out.printf("[%02x]:", buffer.buffer.length);
//      for (byte b : buffer.buffer) {
//        System.out.printf(" %02x", b);
//      }
//      System.out.println();
//    }
//  }

  /**
   * Returns the full version of the underlying hidapi library
   *
   * @return The version in major.minor.patch format
   * @see HidServices#getNativeVersion
   */
  public static String getVersion() {
    if (hidApiLibrary == null) {
      init();
    }
    MemorySegment segment = hidApiLibrary.hid_version_str();
    return segment.reinterpret(128).getString(0, StandardCharsets.UTF_8);
  }

}
