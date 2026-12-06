package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;

/**
 * The client reports the AI state of the monsters it simulates (entity id and a state code). The
 * server keeps its own monster state and has nothing to do with this report, so it is read and
 * dropped instead of being logged as an unhandled packet for every monster in view.
 */
@Opcodes(PacketOpcodes.ClientAIStateNotify)
public class HandlerClientAIStateNotify extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        // Nothing to update on the server.
    }
}
