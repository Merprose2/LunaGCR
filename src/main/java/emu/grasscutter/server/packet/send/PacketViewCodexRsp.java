package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.ViewCodexReqOuterClass.ViewCodexReq;
import emu.grasscutter.net.proto.ViewCodexRspOuterClass.ViewCodexRsp;

public class PacketViewCodexRsp extends BasePacket {
    public PacketViewCodexRsp(ViewCodexReq req) {
        super(PacketOpcodes.ViewCodexRsp);
        this.setData(
                ViewCodexRsp.newBuilder().setRetcode(0).addAllTypeDataList(req.getTypeDataListList()));
    }
}
