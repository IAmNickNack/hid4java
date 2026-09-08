package io.github.iamnicknack.hid4java.ffm;

import io.github.iamnicknack.hid4java.ffm.HidApi;
import io.github.iamnicknack.hid4java.ffm.HidDeviceHandle;
import org.junit.jupiter.api.Test;

import java.io.IOException;

class HidDeviceInfoTest {

    @Test
    void fetchDeviceInfo() throws IOException {
        HidApi.init();

        System.out.println(HidApi.getVersion());

        var device = HidApi.open(0x04D8, 0x00DD, null);
        var info = HidApi.getDeviceInfo(device);
        System.out.println(info);
        HidApi.close(new HidDeviceHandle(device.segment()));
        HidApi.exit();
    }

}