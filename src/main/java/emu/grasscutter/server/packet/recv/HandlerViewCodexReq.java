package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.player.PushTipsManager;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.ViewCodexReqOuterClass.ViewCodexReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketViewCodexRsp;

/** The player looked at codex entries: remember them as read so their "new" badge stays cleared. */
@Opcodes(PacketOpcodes.ViewCodexReq)
public class HandlerViewCodexReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = ViewCodexReq.parseFrom(payload);
        var tips = PushTipsManager.of(session.getPlayer());
        for (var typeData : req.getTypeDataListList()) {
            // Only the tutorial entries (type 6) keep a read state on the server
            if (typeData.getTypeValue() != PushTipsManager.CODEX_TYPE_PUSHTIPS) continue;
            for (int codexId : typeData.getCodexIdListList()) {
                tips.setCodexViewed(codexId);
            }
        }
        session.send(new PacketViewCodexRsp(req));
    }
}
