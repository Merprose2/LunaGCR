package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.UseItemReqOuterClass.UseItemReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketUseItemRsp;

@Opcodes(PacketOpcodes.UseItemReq)
public class HandlerUseItemReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        UseItemReq req = UseItemReq.parseFrom(payload);

        int count = req.getCount() > 0 ? req.getCount() : 1;

        // Fallback: older/normal option_idx field.
        int selectedOptionIdx = req.getOptionIdx();

        // Selectable boxes send one-based flattened option indices.
        var selectedOptions = req.getOptionIdxListList().stream().map(index -> index - 1).toList();
        if (!selectedOptions.isEmpty()) {
            selectedOptionIdx = selectedOptions.get(0);
        }

        GameItem useItem =
                session
                        .getServer()
                        .getInventorySystem()
                        .useItem(
                                session.getPlayer(),
                                req.getTargetGuid(),
                                req.getGuid(),
                                count,
                                selectedOptionIdx,
                                selectedOptions,
                                req.getIsEnterMpDungeonTeam());

        if (useItem != null) {
            session.send(new PacketUseItemRsp(req.getTargetGuid(), useItem));
        } else {
            session.send(new PacketUseItemRsp());
        }
    }
}
