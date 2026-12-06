package emu.grasscutter.server.packet.send;

import emu.grasscutter.data.GameData;
import emu.grasscutter.data.common.PointData;
import emu.grasscutter.game.dungeons.WeeklyBossRewards;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.DungeonEntryInfoOuterClass.DungeonEntryInfo;
import emu.grasscutter.net.proto.DungeonEntryInfoRspOuterClass.DungeonEntryInfoRsp;
import java.util.*;

public class PacketDungeonEntryInfoRsp extends BasePacket {

    public PacketDungeonEntryInfoRsp(PointData pointData) {
        this(pointData, List.of());
    }

    /**
     * Used in conjunction with quest-related dungeons.
     *
     * @param pointData The data associated with the dungeon.
     * @param additional A collection of additional quest-related dungeon IDs.
     */
    public PacketDungeonEntryInfoRsp(PointData pointData, List<Integer> additional) {
        this(null, pointData, additional);
    }

    public PacketDungeonEntryInfoRsp(Player player, PointData pointData) {
        this(player, pointData, List.of());
    }

    public PacketDungeonEntryInfoRsp(Player player, PointData pointData, List<Integer> additional) {
        super(PacketOpcodes.DungeonEntryInfoRsp);

        var packet = DungeonEntryInfoRsp.newBuilder().setPointId(pointData.getId());

        var dungeonIds = new LinkedHashSet<Integer>();
        if (pointData.getDungeonIds() != null) {
            for (int id : pointData.getDungeonIds()) {
                dungeonIds.add(id);
            }
        }
        dungeonIds.addAll(additional);

        for (int id : dungeonIds) {
            var entry = DungeonEntryInfo.newBuilder().setDungeonId(id);
            // Ported from AstaPS (MeChen618/AstaPS, GPL-3.0), commit f0cbdb25: weekly boss price.
            var weekly = player == null ? null : WeeklyBossRewards.asWeekly(GameData.getDungeonDataMap().get(id));
            if (weekly != null) {
                entry.setWeeklyBossResinDiscountInfo(WeeklyBossRewards.discountInfo(player, weekly));
            }
            packet.addDungeonEntryList(entry);
        }

        this.setData(packet);
    }

    public PacketDungeonEntryInfoRsp() {
        super(PacketOpcodes.DungeonEntryInfoRsp);

        DungeonEntryInfoRsp proto = DungeonEntryInfoRsp.newBuilder().setRetcode(1).build();

        this.setData(proto);
    }
}
