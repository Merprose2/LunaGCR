package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import java.util.List;
import java.util.Map;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit ab8b7327
public class PacketSetCodexPushtipsReadRsp extends BasePacket {
    public PacketSetCodexPushtipsReadRsp(int retcode, int typeId, int codexId) {
        super(PacketOpcodes.SetCodexPushtipsReadRsp);
        this.setData(
                PushTipsWire.varints(
                        PushTipsWire.CODEX_READ_RSP_RETCODE,
                        retcode,
                        PushTipsWire.CODEX_READ_RSP_TYPE_ID,
                        typeId,
                        PushTipsWire.CODEX_READ_RSP_CODEX_ID,
                        codexId));
    }
}
