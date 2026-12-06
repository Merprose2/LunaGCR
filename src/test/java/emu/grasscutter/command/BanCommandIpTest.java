package emu.grasscutter.command.commands;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit b93fb530
final class BanCommandIpTest {
    @Test
    void ipv4Detection() {
        assertTrue(BanCommand.isIpv4("127.0.0.1"));
        assertTrue(BanCommand.isIpv4("255.255.255.255"));
        assertFalse(BanCommand.isIpv4("256.1.1.1"));
        assertFalse(BanCommand.isIpv4("01.2.3.4"));
        assertFalse(BanCommand.isIpv4("1.2.3"));
        assertFalse(BanCommand.isIpv4("10000"));
        assertFalse(BanCommand.isIpv4("@10036"));
        assertFalse(BanCommand.isIpv4(null));
    }

    @Test
    void omittedTimeIsPermanentAndReasonDefaults() {
        var ban = BanCommand.parseIpBan(List.of("10.0.0.5"), 1_000);
        assertEquals(0, ban.endTime());
        assertEquals("Reason not specified.", ban.reason());
    }

    @Test
    void timeAndMultiWordReason() {
        var ban = BanCommand.parseIpBan(List.of("10.0.0.5", "2000000000", "spam", "bots"), 1_000);
        assertEquals(2_000_000_000, ban.endTime());
        assertEquals("spam bots", ban.reason());
        assertEquals(0, BanCommand.parseIpBan(List.of("10.0.0.5", "0"), 1_000).endTime());
        assertEquals("a b", BanCommand.parseIpBan(List.of("10.0.0.5", "a", "b"), 1_000).reason());
    }

    @Test
    void pastTimeIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> BanCommand.parseIpBan(List.of("10.0.0.5", "500"), 1_000));
        assertThrows(
                IllegalArgumentException.class,
                () -> BanCommand.parseIpBan(List.of("10.0.0.5", "99999999999"), 1_000));
        assertThrows(IllegalArgumentException.class, () -> BanCommand.parseIpBan(List.of("x"), 1_000));
    }
}
