package emu.grasscutter.server.packet.send;

import static emu.grasscutter.config.Configuration.GAME_OPTIONS;

import emu.grasscutter.game.world.World;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.PropValueOuterClass.PropValue;
import emu.grasscutter.net.proto.WorldDataNotifyOuterClass.WorldDataNotify;

public class PacketWorldDataNotify extends BasePacket {

    public PacketWorldDataNotify(World world) {
        super(PacketOpcodes.WorldDataNotify);

        int worldLevel = world.getWorldLevel();
        // Most story talks are single-player only, so with Seamless Co-Op on the world is announced as
        // a single-player one.
        boolean coopQuests = GAME_OPTIONS.questing.enabled && GAME_OPTIONS.questing.coop;
        int isMp = world.isMultiplayer() && !coopQuests ? 1 : 0;

        WorldDataNotify proto =
                WorldDataNotify.newBuilder()
                        .putWorldPropMap(
                                1, PropValue.newBuilder().setType(1).setIval(worldLevel).setVal(worldLevel).build())
                        .putWorldPropMap(
                                2, PropValue.newBuilder().setType(2).setIval(isMp).setVal(isMp).build())
                        .build();

        this.setData(proto);
    }
}
