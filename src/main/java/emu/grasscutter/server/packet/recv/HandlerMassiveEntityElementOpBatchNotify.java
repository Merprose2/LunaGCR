package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.MassiveEntityElementOpBatchNotifyOuterClass;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketMassiveEntityElementOpBatchNotify;

@Opcodes(PacketOpcodes.MassiveEntityElementOpBatchNotify)
public class HandlerMassiveEntityElementOpBatchNotify extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var player = session.getPlayer();
        var packet =
                new PacketMassiveEntityElementOpBatchNotify(
                        MassiveEntityElementOpBatchNotifyOuterClass.MassiveEntityElementOpBatchNotify
                                .parseFrom(payload));

        // In Co-Op the caster needs it back too: otherwise water they freeze only freezes for others.
        if (player.getWorld().isMultiplayer()) {
            player.getScene().broadcastPacket(packet);
        } else {
            player.getScene().broadcastPacketToOthers(player, packet);
        }
    }
}
