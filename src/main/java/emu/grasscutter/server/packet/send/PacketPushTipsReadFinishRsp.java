package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import java.util.List;
import java.util.Map;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit ab8b7327
public class PacketPushTipsReadFinishRsp extends BasePacket {
    public PacketPushTipsReadFinishRsp(int retcode, int tipId) {
        super(PacketOpcodes.PushTipsReadFinishRsp);
        this.setData(
                PushTipsWire.varints(
                        PushTipsWire.READ_FINISH_RSP_RETCODE,
                        retcode,
                        PushTipsWire.READ_FINISH_RSP_ID,
                        tipId));
    }
}
