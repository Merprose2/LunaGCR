package emu.grasscutter.server.packet.recv;

import com.google.protobuf.CodedInputStream;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.Opcodes;
import emu.grasscutter.net.packet.PacketHandler;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.server.game.GameSession;
import java.io.IOException;

@Opcodes(PacketOpcodes.DungeonInterruptChallengeReq)
public class HandlerDungeonInterruptChallengeReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws IOException {
        int challengeIndex = 0;
        int groupId = 0;
        int challengeId = 0;
        var input = CodedInputStream.newInstance(payload);
        for (int tag; (tag = input.readTag()) != 0; ) {
            switch (tag) {
                case 4 << 3 -> challengeIndex = input.readUInt32();
                case 5 << 3 -> groupId = input.readUInt32();
                case 15 << 3 -> challengeId = input.readUInt32();
                default -> {
                    if (!input.skipField(tag)) return;
                }
            }
        }

        var player = session.getPlayer();
        var scene = player.getScene();
        if (scene == null || scene.getWorld().getHost() != player) return;

        synchronized (scene) {
            var challenge = scene.getChallenge();
            if (challenge == null || !challenge.inProgress() || challenge.getGroup() == null
                    || challenge.getGroup().id != groupId || challenge.getChallengeIndex() != challengeIndex
                    || challenge.getChallengeId() != challengeId) return;
            scene.stopChallenge();
        }
        session.send(new BasePacket(PacketOpcodes.DungeonInterruptChallengeRsp));
    }
}
