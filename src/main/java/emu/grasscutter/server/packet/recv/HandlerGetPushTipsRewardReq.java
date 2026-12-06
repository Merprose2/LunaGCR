package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.game.player.PushTipsManager;
import emu.grasscutter.server.packet.send.PushTipsWire;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit ab8b7327
@Opcodes(PacketOpcodes.GetPushTipsRewardReq)
public class HandlerGetPushTipsRewardReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var tipIds = PushTipsWire.readIds(payload, PushTipsWire.REWARD_REQ_LIST);
        PushTipsManager.of(session.getPlayer()).claimRewards(tipIds);
    }
}
