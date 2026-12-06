package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketReadPrivateChatRsp;
import emu.grasscutter.server.packet.send.PushTipsWire;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit 07668808
@Opcodes(PacketOpcodes.ReadPrivateChatReq)
public class HandlerReadPrivateChatReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        int targetUid = PushTipsWire.readVarint(payload, PushTipsWire.PRIVATE_CHAT_REQ_TARGET_UID);
        session.getServer().getChatSystem().handleReadPrivateChatReq(session.getPlayer(), targetUid);
        session.send(new PacketReadPrivateChatRsp(0));
    }
}
