package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.game.player.PushTipsManager;
import emu.grasscutter.server.packet.send.PushTipsWire;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.server.packet.send.PacketSetCodexPushtipsReadRsp;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit ab8b7327
@Opcodes(PacketOpcodes.SetCodexPushtipsReadReq)
public class HandlerSetCodexPushtipsReadReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        int codexId = PushTipsWire.readVarint(payload, PushTipsWire.CODEX_READ_REQ_CODEX_ID);
        int typeId = PushTipsWire.readVarint(payload, PushTipsWire.CODEX_READ_REQ_TYPE_ID);
        Grasscutter.getLogger()
                .debug("[PushTips] SetCodexPushtipsReadReq codex={} type={}", codexId, typeId);
        // The 7.0 client leaves the type unset (0) when it closes a tutorial; the codex id, which
        // setCodexViewed checks against the tutorial entries, says what was opened.
        if (typeId == PushTipsManager.CODEX_TYPE_PUSHTIPS || typeId == 0) {
            PushTipsManager.of(session.getPlayer()).setCodexViewed(codexId);
        }
        session.send(new PacketSetCodexPushtipsReadRsp(0, typeId, codexId));
    }
}
