// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit f0cbdb25 (weekly claim flow)
package emu.grasscutter.game.dungeons;

import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.dungeon.DungeonData;
import emu.grasscutter.game.dungeons.enums.DungeonSubType;
import emu.grasscutter.game.dungeons.enums.DungeonType;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.WeeklyBossClaimState;
import emu.grasscutter.game.player.WeeklyBossClaimState.Quote;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.net.proto.WeeklyBossResinDiscountInfoOuterClass.WeeklyBossResinDiscountInfo;
import java.time.Instant;
import javax.annotation.Nullable;

import static emu.grasscutter.config.Configuration.GAME_OPTIONS;

/** Price, weekly limit and discount bookkeeping for Trounce (weekly boss) reward chests. */
public final class WeeklyBossRewards {
    private WeeklyBossRewards() {}

    /** @return The weekly boss dungeon the player is in, or null (overworld bosses, other dungeons). */
    @Nullable public static DungeonData weeklyDungeonOf(@Nullable Player player) {
        if (player == null || player.getScene() == null) return null;
        var dm = player.getScene().getDungeonManager();
        return dm == null ? null : asWeekly(dm.getDungeonData());
    }

    @Nullable public static DungeonData asWeekly(@Nullable DungeonData data) {
        // With resin turned off the host has opted out of the resin economy, so weekly bosses
        // keep their old unlimited claims; the official price and weekly limit apply with resin on.
        return data != null
                        && GAME_OPTIONS.resinOptions.resinUsage
                        && data.getType() == DungeonType.DUNGEON_BOSS
                        && data.getSubType() == DungeonSubType.DUNGEON_SUB_BOSS
                        && data.getSerialId() > 0
                ? data
                : null;
    }

    private static int originalCost(DungeonData data, int fallbackCost) {
        var serial = GameData.getDungeonSerialDataMap().get(data.getSerialId());
        return serial != null && serial.getTakeCost() > 0 ? serial.getTakeCost() : fallbackCost;
    }

    private static int maxTakes(DungeonData data) {
        var serial = GameData.getDungeonSerialDataMap().get(data.getSerialId());
        return serial != null ? serial.getMaxTakeNum() : 1;
    }

    public static Quote quote(Player player, DungeonData data, int fallbackCost) {
        return player.getWeeklyBossClaimState()
                .quote(Instant.now(), data.getSerialId(), maxTakes(data), originalCost(data, fallbackCost));
    }

    /** Whether the player can pay this quote right now (always true with resin disabled). */
    public static boolean canAfford(Player player, Quote quote) {
        return !GAME_OPTIONS.resinOptions.resinUsage
                || player.getProperty(PlayerProperty.PROP_PLAYER_RESIN) >= quote.cost();
    }

    /**
     * Take the quoted resin and count the claim.
     *
     * @return false (nothing taken, nothing counted) when the player cannot pay or the quote went stale.
     */
    public static boolean charge(Player player, DungeonData data, Quote quote) {
        var state = player.getWeeklyBossClaimState();
        synchronized (state) {
            var now = Instant.now();
            if (!quote.allowed() || !quote.equals(
                    state.quote(now, data.getSerialId(), maxTakes(data), quote.originalCost()))) {
                return false;
            }
            if (!player.getResinManager().useResin(quote.cost())) return false;
            state.recordPaidClaim(now, data.getSerialId(), maxTakes(data), quote);
        }
        player.save();
        return true;
    }

    /** What the weekly boss UI shows for this player (price now, original price, discounts left). */
    public static WeeklyBossResinDiscountInfo discountInfo(Player player, DungeonData data) {
        var q = quote(player, data, 60);
        return WeeklyBossResinDiscountInfo.newBuilder()
                // The client counts discounts already used and shows (limit - discount_num) as remaining.
                .setDiscountNum(WeeklyBossClaimState.DISCOUNT_LIMIT - q.remainingDiscounts())
                .setDiscountNumLimit(WeeklyBossClaimState.DISCOUNT_LIMIT)
                .setResinCost(q.allowed() ? q.cost() : q.originalCost())
                .setOriginalResinCost(q.originalCost())
                .build();
    }
}
