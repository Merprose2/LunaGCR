package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import java.util.List;
import java.util.Map;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit ab8b7327
public class PacketPushTipsChangeNotify extends BasePacket {
    public PacketPushTipsChangeNotify(int tipId, int state) {
        super(PacketOpcodes.PushTipsChangeNotify);
        this.setData(PushTipsWire.tipList(PushTipsWire.CHANGE_LIST, Map.of(tipId, state)));
    }
}
