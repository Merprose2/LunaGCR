package emu.grasscutter.server.packet.recv;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EnterTransPointRegionNotifyParseTest {
    @Test
    void parsesObserved70Payload() {
        // 18 8e09 60 03 : field 3 = 1166, field 12 = 3
        byte[] raw = {0x18, (byte) 0x8e, 0x09, 0x60, 0x03};
        assertArrayEquals(new int[] {3, 1166}, HandlerEnterTransPointRegionNotify.parse(raw));
    }

    @Test
    void toleratesEmptyAndUnknownFields() {
        assertArrayEquals(new int[] {0, 0}, HandlerEnterTransPointRegionNotify.parse(new byte[0]));
        byte[] raw = {0x08, 0x05, 0x18, 0x07, 0x60, 0x03};
        assertArrayEquals(new int[] {3, 7}, HandlerEnterTransPointRegionNotify.parse(raw));
    }
}
