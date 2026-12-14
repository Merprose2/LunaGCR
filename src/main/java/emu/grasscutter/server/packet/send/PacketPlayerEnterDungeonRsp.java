package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.PlayerEnterDungeonRspOuterClass.PlayerEnterDungeonRsp;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;

public class PacketPlayerEnterDungeonRsp extends BasePacket {

    public PacketPlayerEnterDungeonRsp(int pointId, int dungeonId, boolean success) {
        this(pointId, dungeonId, success ? Retcode.RET_SUCC : Retcode.RET_FAIL);
    }

    public PacketPlayerEnterDungeonRsp(int pointId, int dungeonId, Retcode retcode) {
        super(PacketOpcodes.PlayerEnterDungeonRsp);

        PlayerEnterDungeonRsp proto =
                PlayerEnterDungeonRsp.newBuilder()
                        .setPointId(pointId)
                        .setDungeonId(dungeonId)
                        .setRetcode(retcode.getNumber())
                        .build();

        this.setData(proto);
    }
}
