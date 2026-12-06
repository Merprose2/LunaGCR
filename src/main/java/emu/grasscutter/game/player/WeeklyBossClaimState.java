// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commits f0cbdb25 and c6ea2545
package emu.grasscutter.game.player;

import dev.morphia.annotations.Entity;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.Map;

/**
 * Per-player weekly Trounce (weekly boss) reward record: how many claims were made at the
 * discounted price this week and how often each boss (DungeonSerialConfigData id) was claimed.
 * Resets on Monday 04:00 server time.
 */
@Entity
public final class WeeklyBossClaimState {
    /** CONST_VALUE_WEEKLY_BOSS_RESIN_DISCOUNT_PARAM = [3, 0.5]: discounted claims per week. */
    public static final int DISCOUNT_LIMIT = 3;
    /** ... and the price multiplier of those claims. */
    public static final double DISCOUNT_FACTOR = 0.5;
    /** Same server zone and 04:00 switch hour as the shop refresh (ShopSystem). */
    public static final ZoneId SERVER_ZONE = ZoneId.of("Asia/Shanghai");

    private long weekStart;
    private int discountedClaims;
    private Map<Integer, Integer> takes = new HashMap<>();

    public enum Refusal { NONE, LIMIT_REACHED, INVALID }

    public record Quote(int cost, int originalCost, int remainingDiscounts, Refusal refusal) {
        public boolean allowed() { return refusal == Refusal.NONE; }
        public boolean discounted() { return allowed() && cost < originalCost; }
    }

    /** Epoch second of the most recent Monday 04:00 (server zone) at or before the instant. */
    public static long weekStart(Instant instant, ZoneId zone) {
        var local = instant.atZone(zone).minusHours(4);
        return local.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .toLocalDate().atTime(4, 0).atZone(zone).toEpochSecond();
    }

    /** Pure price/limit decision. */
    public static Quote decide(
            int discountedClaims, int takesOfBoss, int maxTakes, int originalCost) {
        int remaining = Math.max(0, DISCOUNT_LIMIT - Math.max(0, discountedClaims));
        if (originalCost <= 0 || maxTakes <= 0 || takesOfBoss < 0) {
            return new Quote(0, originalCost, remaining, Refusal.INVALID);
        }
        if (takesOfBoss >= maxTakes) {
            return new Quote(0, originalCost, remaining, Refusal.LIMIT_REACHED);
        }
        int cost = remaining > 0 ? (int) Math.round(originalCost * DISCOUNT_FACTOR) : originalCost;
        return new Quote(cost, originalCost, remaining, Refusal.NONE);
    }

    public synchronized Quote quote(Instant now, int bossId, int maxTakes, int originalCost) {
        resetIfNeeded(now);
        return decide(discountedClaims, takes.getOrDefault(bossId, 0), maxTakes, originalCost);
    }

    /** Count a claim that was paid for at the quoted price. */
    public synchronized void recordPaidClaim(Instant now, int bossId, int maxTakes, Quote quote) {
        Quote current = quote(now, bossId, maxTakes, quote.originalCost());
        if (!current.equals(quote) || !current.allowed()) {
            throw new IllegalStateException("Weekly boss claim changed before confirmation");
        }
        takes.merge(bossId, 1, Integer::sum);
        if (quote.discounted()) discountedClaims++;
    }

    public synchronized int getRemainingDiscounts(Instant now) {
        resetIfNeeded(now);
        return Math.max(0, DISCOUNT_LIMIT - discountedClaims);
    }

    private void resetIfNeeded(Instant now) {
        long currentWeek = weekStart(now, SERVER_ZONE);
        if (weekStart != currentWeek || takes == null) {
            weekStart = currentWeek;
            discountedClaims = 0;
            takes = new HashMap<>();
        }
    }
}
