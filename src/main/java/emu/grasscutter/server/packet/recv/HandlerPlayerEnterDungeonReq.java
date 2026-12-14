package emu.grasscutter.server.packet.recv;

import emu.grasscutter.data.GameData;
import emu.grasscutter.game.dungeons.DungeonSystem;
import emu.grasscutter.game.dungeons.enums.DungeonType;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.PlayerEnterDungeonReqOuterClass.PlayerEnterDungeonReq;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketPlayerEnterDungeonRsp;

@Opcodes(PacketOpcodes.PlayerEnterDungeonReq)
public class HandlerPlayerEnterDungeonReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = PlayerEnterDungeonReq.parseFrom(payload);
        var player = session.getPlayer();
        var data = GameData.getDungeonDataMap().get(req.getDungeonId());
        var dungeons = session.getServer().getDungeonSystem();
        if (data != null && dungeons.isEntryForceLocked(player, req.getPointId(), data)) {
            player.sendPacket(new PacketPlayerEnterDungeonRsp(
                    req.getPointId(), req.getDungeonId(), Retcode.RET_POINT_NOT_UNLOCKED));
            return;
        }

        boolean rankAllowed =
                data != null
                        && (data.getType() != DungeonType.DUNGEON_DAILY_FIGHT
                                || player.getLevel() >= data.getLimitLevel());
        // Weekday domains that are not open today are refused (unless allDailyDomainsOpen is set).
        boolean openToday = !DungeonSystem.isClosedToday(req.getDungeonId());
        boolean success = rankAllowed
                && openToday
                && dungeons.enterDungeon(player, req.getPointId(), req.getDungeonId(), true);
        player.sendPacket(new PacketPlayerEnterDungeonRsp(req.getPointId(), req.getDungeonId(), success));
    }
}
