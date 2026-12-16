package emu.grasscutter.server.packet.send;

import emu.grasscutter.data.GameData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.SceneDataNotifyOuterClass.SceneDataNotify;

public class PacketSceneDataNotify extends BasePacket {

    public PacketSceneDataNotify(int sceneId) {
        this(sceneId, null);
    }

    public PacketSceneDataNotify(int sceneId, Player player) {
        super(PacketOpcodes.SceneDataNotify);

        // Generated proto: map_layer_info = 1. This message has no scene_id field, so the scene only
        // decides whether the big world map layer info is part of the notification.
        var proto = SceneDataNotify.newBuilder();

        // The scene's active tags go out with every scene load, as in the official server.
        if (player != null) {
            proto.addAllSceneTagIdList(player.getSceneTagIds(sceneId));
        }

        if (sceneId == 3) {
            proto.setMapLayerInfo(
                    MapLayerInfoProto66.build(
                            player == null
                                    ? GameData.getMapLayerDataMap().keySet()
                                    : player.getPlayerProgress().unlockedMapLayerIds(),
                            GameData.getMapLayerFloorDataMap().keySet(),
                            GameData.getMapLayerGroupDataMap().keySet()));
        }

        this.setData(proto.build());
    }
}