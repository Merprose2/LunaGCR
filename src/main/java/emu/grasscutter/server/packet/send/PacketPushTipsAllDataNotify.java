package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import java.util.List;
import java.util.Map;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit ab8b7327
/** Every push tip the player has recorded, with its state (1 unread, 3 finished). */
public class PacketPushTipsAllDataNotify extends BasePacket {
    public PacketPushTipsAllDataNotify(Map<Integer, Integer> tipStates) {
        super(PacketOpcodes.PushTipsAllDataNotify);
        this.setData(PushTipsWire.tipList(PushTipsWire.ALL_DATA_LIST, tipStates));
    }
}
