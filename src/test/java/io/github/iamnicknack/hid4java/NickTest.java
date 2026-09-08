package io.github.iamnicknack.hid4java;

import io.github.iamnicknack.hid4java.HidManager;
import io.github.iamnicknack.hid4java.HidServices;
import io.github.iamnicknack.hid4java.HidServicesSpecification;
import io.github.iamnicknack.hid4java.ffm.HidApi;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

//@Disabled
public class NickTest {
    private static HidServices HID;
    private static final int VENDOR_ID = 0x04D8;
    private static final int PRODUCT_ID = 0x00DD;

    @BeforeAll
    static void beforeAll() {
        HidServicesSpecification hidServicesSpecification = new HidServicesSpecification();
        hidServicesSpecification.setAutoStart(false);
        HID = HidManager.getHidServices(hidServicesSpecification);

        System.out.println(HidApi.getVersion());
    }

    @AfterAll
    static void afterAll() {
        HID.shutdown();
    }

    @Test
    void test() {
        System.out.printf("%d, %d", VENDOR_ID, PRODUCT_ID);
        var device = HID.getHidDevice(VENDOR_ID, PRODUCT_ID, null);
        assertNotNull(device);
        device.close();
    }

    @Test
    void enumerate() {
        HID.getAttachedHidDevices().forEach(System.out::println);
    }
}
