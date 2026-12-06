package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import java.util.List;
import java.util.Map;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit ab8b7327
public class PacketGetPushTipsRewardRsp extends BasePacket {
    public PacketGetPushTipsRewardRsp(int retcode, List<Integer> tipIds) {
        super(PacketOpcodes.GetPushTipsRewardRsp);
        this.setData(
                PushTipsWire.ids(
                        PushTipsWire.REWARD_RSP_LIST,
                        PushTipsWire.REWARD_RSP_RETCODE,
                        retcode,
                        tipIds));
    }
}
