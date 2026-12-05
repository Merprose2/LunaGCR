package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.ForgeStartReqOuterClass;
import emu.grasscutter.server.game.GameSession;

@Opcodes(PacketOpcodes.ForgeStartReq)
public class HandlerForgeStartReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        // The field numbers of this request aren't confirmed for 7.0 yet.
        emu.grasscutter.Grasscutter.getLogger()
                .info(
                        "ForgeStartReq from uid {}: {}",
                        session.getPlayer().getUid(),
                        emu.grasscutter.server.game.GameServerPacketHandler.describeWire(payload));
        ForgeStartReqOuterClass.ForgeStartReq req =
                ForgeStartReqOuterClass.ForgeStartReq.parseFrom(payload);
        session.getPlayer().getForgingManager().handleForgeStartReq(req);
    }
}
