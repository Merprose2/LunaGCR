package emu.grasscutter.server.packet;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.server.packet.send.PushTipsWire;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit ab8b7327
final class PushTipsWireTest {
    @Test
    void tipListWritesOneLengthDelimitedEntryPerTip() {
        // field 9, length 4: state (field 3) = 3, push_tips_id (field 8) = 1144 (0xF8 0x08)
        assertArrayEquals(
                new byte[] {0x4A, 0x05, 0x18, 0x03, 0x40, (byte) 0xF8, 0x08},
                PushTipsWire.tipList(PushTipsWire.ALL_DATA_LIST, Map.of(1144, 3)));
    }

    @Test
    void zeroVarintsAreOmitted() {
        assertEquals(0, PushTipsWire.varints(13, 0, 5, 0).length);
        var bytes = PushTipsWire.varints(13, 1505, 5, 7);
        assertEquals(1505, PushTipsWire.readVarint(bytes, 13));
        assertEquals(7, PushTipsWire.readVarint(bytes, 5));
        assertEquals(0, PushTipsWire.readVarint(bytes, 2));
    }

    @Test
    void idsRoundTripPackedAndUnpacked() {
        var unpacked = PushTipsWire.ids(7, 11, 0, List.of(1002, 1003));
        assertEquals(List.of(1002, 1003), PushTipsWire.readIds(unpacked, 7));
        // packed: field 2, length 3, 1002 (2 bytes) and 5
        var packed = new byte[] {0x12, 0x03, (byte) 0xEA, 0x07, 0x05};
        assertEquals(List.of(1002, 5), PushTipsWire.readIds(packed, 2));
        assertTrue(PushTipsWire.readIds(packed, 3).isEmpty());
    }

    @Test
    void malformedPayloadReadsAsEmpty() {
        assertEquals(0, PushTipsWire.readVarint(new byte[] {(byte) 0xFF}, 1));
        assertTrue(PushTipsWire.readIds(new byte[] {0x12, 0x09, 0x01}, 2).isEmpty());
    }
}
