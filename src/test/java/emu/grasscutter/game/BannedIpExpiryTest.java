package emu.grasscutter.game;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit b93fb530
public final class BannedIpExpiryTest {
    @Test
    void indefiniteBansNeverExpire() {
        var legacy = new BannedIp();
        var indefinite = new BannedIp("127.0.0.1", "test");
        assertEquals(0, legacy.getEndTime());
        assertTrue(legacy.isActiveAt(Long.MAX_VALUE));
        assertEquals(BannedIp.NO_EXPIRY_DISPLAY_TIME, legacy.accountBanEndTime());
        assertTrue(indefinite.isActiveAt(Long.MAX_VALUE));
        assertEquals(BannedIp.NO_EXPIRY_DISPLAY_TIME, indefinite.accountBanEndTime());
    }

    @Test
    void timedBanExpiresAtItsEpochSecond() {
        var timed = new BannedIp("127.0.0.1", "test", 2000000000);
        assertTrue(timed.isActiveAt(1999999999));
        assertFalse(timed.isActiveAt(2000000000));
        assertEquals(2000000000, timed.accountBanEndTime());
    }
}
