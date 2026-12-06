package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit 07668808
public class PacketReadPrivateChatRsp extends BasePacket {
    public PacketReadPrivateChatRsp(int retcode) {
        super(PacketOpcodes.ReadPrivateChatRsp);
        this.setData(PushTipsWire.varints(PushTipsWire.PRIVATE_CHAT_RSP_RETCODE, retcode));
    }
}
