package emu.grasscutter.server.packet.recv;

import com.google.protobuf.CodedInputStream;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit f03c07e9 (EnterTransPointRegionNotify
// handling). The 7.0 client sends point_id = field 3 and scene_id = field 12 (observed on the wire:
// raw 18 8e09 60 03 = point 1166, scene 3). The generated EnterTransPointRegionNotify class uses
// different numbers, so the two fields are read directly.
@Opcodes(PacketOpcodes.EnterTransPointRegionNotify)
public class HandlerEnterTransPointRegionNotify extends PacketHandler {
    static final int POINT_ID_FIELD = 3;
    static final int SCENE_ID_FIELD = 12;

    /** Returns {sceneId, pointId}; 0 for a missing field. */
    static int[] parse(byte[] payload) {
        int sceneId = 0;
        int pointId = 0;
        try {
            var in = CodedInputStream.newInstance(payload);
            for (int tag = in.readTag(); tag != 0; tag = in.readTag()) {
                int field = tag >>> 3;
                if ((tag & 7) == 0 && field == POINT_ID_FIELD) pointId = in.readUInt32();
                else if ((tag & 7) == 0 && field == SCENE_ID_FIELD) sceneId = in.readUInt32();
                else if (!in.skipField(tag)) break;
            }
        } catch (Exception ignored) {
        }
        return new int[] {sceneId, pointId};
    }

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var player = session.getPlayer();
        if (player == null) return;
        int[] ids = parse(payload);
        player.getSotsManager().handleEnterTransPointRegionNotify(ids[0], ids[1]);
    }
}
