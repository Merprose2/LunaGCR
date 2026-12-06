// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit f0cbdb25 (WeeklyBossClaimStateTest)
package emu.grasscutter.game.player;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.game.player.WeeklyBossClaimState.Refusal;
import java.time.Instant;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.Test;

/** Pure tests (no server start) for the weekly boss price/limit/reset rules. */
public final class WeeklyBossClaimStateTest {
    private static Instant at(String iso) {
        return ZonedDateTime.parse(iso + "[Asia/Shanghai]").toInstant();
    }

    @Test
    public void firstThreeClaimsHalfPriceThenFull() {
        var s = new WeeklyBossClaimState();
        var now = at("2026-12-08T12:00:00+08:00"); // Tuesday
        int[] expected = {30, 30, 30, 60};
        int[] left = {3, 2, 1, 0};
        for (int boss = 0; boss < 4; boss++) {
            var q = s.quote(now, 1001 + boss, 1, 60);
            assertTrue(q.allowed());
            assertEquals(expected[boss], q.cost());
            assertEquals(left[boss], q.remainingDiscounts());
            assertEquals(boss < 3, q.discounted());
            s.recordPaidClaim(now, 1001 + boss, 1, q);
        }
        assertEquals(0, s.getRemainingDiscounts(now));
    }

    @Test
    public void sameBossOncePerWeek() {
        var s = new WeeklyBossClaimState();
        var now = at("2026-12-08T12:00:00+08:00");
        s.recordPaidClaim(now, 1004, 1, s.quote(now, 1004, 1, 60));
        var again = s.quote(now, 1004, 1, 60);
        assertFalse(again.allowed());
        assertEquals(Refusal.LIMIT_REACHED, again.refusal());
        assertEquals(2, again.remainingDiscounts());
        // a refused claim does not consume a discount; another boss still pays half
        assertEquals(30, s.quote(now, 1003, 1, 60).cost());
    }

    @Test
    public void maxTakesAboveOne() {
        var s = new WeeklyBossClaimState();
        var now = at("2026-12-08T12:00:00+08:00");
        s.recordPaidClaim(now, 5, 2, s.quote(now, 5, 2, 60));
        assertTrue(s.quote(now, 5, 2, 60).allowed());
        s.recordPaidClaim(now, 5, 2, s.quote(now, 5, 2, 60));
        assertFalse(s.quote(now, 5, 2, 60).allowed());
    }

    @Test
    public void resetsMonday0400ServerTime() {
        // 2026-12-07 is a Monday
        long before = WeeklyBossClaimState.weekStart(at("2026-12-07T03:59:59+08:00"), WeeklyBossClaimState.SERVER_ZONE);
        long after = WeeklyBossClaimState.weekStart(at("2026-12-07T04:00:00+08:00"), WeeklyBossClaimState.SERVER_ZONE);
        assertEquals(at("2026-11-30T04:00:00+08:00").getEpochSecond(), before);
        assertEquals(at("2026-12-07T04:00:00+08:00").getEpochSecond(), after);
        assertEquals(after, WeeklyBossClaimState.weekStart(at("2026-12-13T23:59:59+08:00"), WeeklyBossClaimState.SERVER_ZONE));
        assertEquals(after, WeeklyBossClaimState.weekStart(at("2026-12-14T03:59:59+08:00"), WeeklyBossClaimState.SERVER_ZONE));

        var s = new WeeklyBossClaimState();
        var sunday = at("2026-12-07T03:59:00+08:00");
        for (int boss = 0; boss < 3; boss++) s.recordPaidClaim(sunday, 1001 + boss, 1, s.quote(sunday, 1001 + boss, 1, 60));
        assertEquals(0, s.getRemainingDiscounts(sunday) );
        assertFalse(s.quote(sunday, 1001, 1, 60).allowed());
        var monday = at("2026-12-07T04:00:00+08:00");
        assertEquals(3, s.getRemainingDiscounts(monday));
        var q = s.quote(monday, 1001, 1, 60);
        assertTrue(q.allowed());
        assertEquals(30, q.cost());
    }

    @Test
    public void staleQuoteIsRejected() {
        var s = new WeeklyBossClaimState();
        var now = at("2026-12-08T12:00:00+08:00");
        var q = s.quote(now, 1001, 1, 60);
        s.recordPaidClaim(now, 1001, 1, q);
        assertThrows(IllegalStateException.class, () -> s.recordPaidClaim(now, 1001, 1, q));
    }

    @Test
    public void invalidInputsRefused() {
        assertEquals(Refusal.INVALID, WeeklyBossClaimState.decide(0, 0, 1, 0).refusal());
        assertEquals(Refusal.INVALID, WeeklyBossClaimState.decide(0, 0, 0, 60).refusal());
        assertEquals(30, WeeklyBossClaimState.decide(2, 0, 1, 60).cost());
        assertEquals(60, WeeklyBossClaimState.decide(3, 0, 1, 60).cost());
    }
}
