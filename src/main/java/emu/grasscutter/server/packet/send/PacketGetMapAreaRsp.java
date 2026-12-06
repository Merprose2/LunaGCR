package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.world.MapAreaStates;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.GetMapAreaRspOuterClass.GetMapAreaRsp;
import emu.grasscutter.net.proto.MapAreaInfoOuterClass.MapAreaInfo;

public class PacketGetMapAreaRsp extends BasePacket {

    public PacketGetMapAreaRsp(Player player) {
        super(PacketOpcodes.GetMapAreaRsp);

        // Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit d25abd34: the configured areas
        // with the states quests gave them, instead of a fixed run of ids all reported open.
        GetMapAreaRsp.Builder p = GetMapAreaRsp.newBuilder();
        MapAreaStates.forPlayer(player)
                .forEach(
                        (id, open) ->
                                p.addMapAreaInfoList(
                                        MapAreaInfo.newBuilder().setMapAreaId(id).setIsOpen(open).build()));

        this.setData(p);
    }
}
