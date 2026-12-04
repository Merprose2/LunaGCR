package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.AddQuestContentProgressReqOuterClass.AddQuestContentProgressReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketAddQuestContentProgressRsp;
import java.util.List;

@Opcodes(PacketOpcodes.AddQuestContentProgressReq)
public class HandlerAddQuestContentProgressReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = AddQuestContentProgressReq.parseFrom(payload);

        // Find all conditions in quest that are the same as the given one
        var type = QuestContent.getContentTriggerByValue(req.getContentType());
        if (type != null) {
            var questManager = session.getPlayer().getQuestManager();
            // Seamless Co-Op: a finished scene also counts for partners who are on the same step. Look
            // them up first, the event itself can move everyone on.
            var partners =
                    type == QuestContent.QUEST_CONTENT_FINISH_PLOT
                            ? questManager.getCoopQuestPartners(type, req.getParam())
                            : List.<Player>of();
            questManager.queueEvent(type, req.getParam());
            partners.forEach(partner -> partner.getQuestManager().queueEvent(type, req.getParam()));
        }

        session.send(new PacketAddQuestContentProgressRsp(req.getContentType()));
    }
}
