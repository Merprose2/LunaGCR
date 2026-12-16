package emu.grasscutter.net.packet;

import static org.junit.jupiter.api.Assertions.*;

import com.google.protobuf.Message;
import com.google.protobuf.UnknownFieldSet;
import emu.grasscutter.net.proto.*;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

// Field numbers: OpenShen v70/proto at 677a32ac4f2847b7e6a8c4b480083dea14edd2c9.
// https://gitlab.com/ys4e/open-shen-protocol
final class WireRemapTest {
    @Test
    void tutorialViewsKeepEveryEntryInTheBatch() throws Exception {
        var entries = CodexTypeDataOuterClass.CodexTypeData.newBuilder()
                .setTypeValue(6)
                .addCodexIdList(60100003).addHaveViewedList(true)
                .addCodexIdList(60200007).addHaveViewedList(true);
        check(false, PacketOpcodes.ViewCodexReq,
                ViewCodexReqOuterClass.ViewCodexReq.newBuilder().addTypeDataList(entries).build(),
                1, 2);
    }

    @Test
    void askAddFriend() throws Exception {
        check(false, PacketOpcodes.AskAddFriendReq,
                AskAddFriendReqOuterClass.AskAddFriendReq.newBuilder().setTargetUid(123).build(), 9, 1);
    }

    @Test
    void mapAreaChange() throws Exception {
        check(true, PacketOpcodes.MapAreaChangeNotify,
                MapAreaChangeNotifyOuterClass.MapAreaChangeNotify.newBuilder()
                        .addMapAreaInfoList(MapAreaInfoOuterClass.MapAreaInfo.newBuilder()
                                .setMapAreaId(5).setIsOpen(true)).build(), 1, 2);
    }

    @Test
    void obstacleModify() throws Exception {
        check(false, PacketOpcodes.ObstacleModifyNotify,
                ObstacleModifyNotifyOuterClass.ObstacleModifyNotify.newBuilder()
                        .addRemoveObstacleIds(101).setSceneId(3)
                        .addAddObstacles(ObstacleInfoOuterClass.ObstacleInfo.newBuilder().setObstacleId(7))
                        .build(), 2, 14, 4, 9, 6, 1);
    }

    @Test
    void pathfindingEnterScene() throws Exception {
        check(false, PacketOpcodes.PathfindingEnterSceneReq,
                PathfindingEnterSceneReqOuterClass.PathfindingEnterSceneReq.newBuilder()
                        .setVersion(1).addObstacles(ObstacleInfoOuterClass.ObstacleInfo.newBuilder().setObstacleId(7))
                        .setIsEditor(true).setSceneId(3).addNBFPJJIDPJB(9).build(),
                1, 7, 12, 4, 8, 13, 16000, 11);
    }

    @Test
    void towerAllData() throws Exception {
        check(false, PacketOpcodes.TowerAllDataReq,
                TowerAllDataReqOuterClass.TowerAllDataReq.newBuilder().setIsInteract(true).build(), 10, 2);
    }

    @Test
    void takeMaterialDeleteReturn() throws Exception {
        check(false, PacketOpcodes.TakeMaterialDeleteReturnReq,
                TakeMaterialDeleteReturnReqOuterClass.TakeMaterialDeleteReturnReq.newBuilder().setTypeValue(1).build(), 4, 10);
    }

    @Test
    void aiSyncCombatThreat() throws Exception {
        check(false, PacketOpcodes.EvtAiSyncCombatThreatInfoNotify,
                EvtAiSyncCombatThreatInfoNotifyOuterClass.EvtAiSyncCombatThreatInfoNotify.newBuilder()
                        .putCombatThreatInfoMap(5, AiThreatInfoOuterClass.AiThreatInfo.newBuilder()
                                .putAiThreatMap(6, 7).build()).build(), 15, 2);
    }

    @Test
    void toTheMoonEnterScene() throws Exception {
        check(false, PacketOpcodes.ToTheMoonEnterSceneReq,
                ToTheMoonEnterSceneReqOuterClass.ToTheMoonEnterSceneReq.newBuilder()
                        .setVersion(1).setSceneId(3).setNCBKKEAFGKL(4).setJJDKCJNCKEK(5).build(), 1, 3, 4, 11);
    }

    @Test
    void chapterState() throws Exception {
        check(true, PacketOpcodes.ChapterStateNotify,
                ChapterStateNotifyOuterClass.ChapterStateNotify.newBuilder()
                        .setChapterId(5).setChapterStateValue(1)
                        .setNeedPlayerLevel(ChapterStateNotifyOuterClass.ChapterStateNotify.NeedPlayerLevel.newBuilder()
                                .setIsLimit(true).setConfigNeedPlayerLevel(10))
                        .setNeedBeginTime(ChapterStateNotifyOuterClass.ChapterStateNotify.NeedBeginTime.newBuilder()
                                .setIsLimit(true).setConfigNeedBeginTime(11)).build(), 8, 6, 14, 10);
    }

    @Test
    void sceneData() throws Exception {
        check(true, PacketOpcodes.SceneDataNotify,
                SceneDataNotifyOuterClass.SceneDataNotify.newBuilder()
                        .addSceneTagIdList(3).addLevelConfigNameList("test")
                        .setMapLayerInfo(MapLayerInfoOuterClass.MapLayerInfo.newBuilder().addUnlockMapLayerList(7))
                        .setMGEKPJHLIOJ(BLFDGJBMBMAOuterClass.BLFDGJBMBMA.getDefaultInstance()).build(),
                1, 9, 8, 1, 12, 7, 16000, 0);
    }

    @Test
    void combine() throws Exception {
        var item = ItemParamOuterClass.ItemParam.newBuilder().setItemId(101).setCount(2).build();
        check(true, PacketOpcodes.CombineRsp,
                CombineRspOuterClass.CombineRsp.newBuilder()
                        .setCombineCount(2).setRetcode(1).setAvatarGuid(123).setCombineId(4)
                        .addCostItemList(item).addResultItemList(item).addTotalRandomItemList(item)
                        .addTotalExtraItemList(item).addTotalReturnItemList(item).addUk10(item).build(),
                14, 9, 4, 10, 8, 1, 5, 11, 6, 4, 15, 13);
    }

    @Test
    void pullRecentChat() throws Exception {
        check(false, PacketOpcodes.PullRecentChatReq,
                PullRecentChatReqOuterClass.PullRecentChatReq.newBuilder()
                        .setPullNum(10).setBeginSequence(123).build(), 2, 12, 8, 15);
    }

    @Test
    void exitTransPointRegion() throws Exception {
        check(false, PacketOpcodes.ExitTransPointRegionNotify,
                ExitTransPointRegionNotifyOuterClass.ExitTransPointRegionNotify.newBuilder()
                        .setPointId(5).setSceneId(3).build(), 8, 13, 9, 2);
    }

    // Pairs are generated-server -> 7.0-client. UnknownFieldSet reads the actual serialized
    // tags, including generated classes whose descriptors retain older field numbers.
    private static void check(boolean send, int opcode, Message message, int... pairs) throws Exception {
        Map<Integer, Integer> numbers = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) numbers.put(pairs[i], pairs[i + 1]);
        var server = UnknownFieldSet.parseFrom(message.toByteArray());
        var client = UnknownFieldSet.newBuilder();
        var retained = UnknownFieldSet.newBuilder();
        for (var entry : server.asMap().entrySet()) {
            int from = entry.getKey();
            int to = numbers.getOrDefault(from, from);
            var singleServer = UnknownFieldSet.newBuilder().addField(from, entry.getValue()).build();
            if (to == 0) {
                assertTrue(send);
                assertEquals(0, WireRemap.outgoing(opcode, singleServer.toByteArray()).length);
                continue;
            }
            client.mergeField(to, entry.getValue());
            retained.addField(from, entry.getValue());
            var singleClient = UnknownFieldSet.newBuilder().addField(to, entry.getValue()).build();
            if (send) {
                assertEquals(singleClient, UnknownFieldSet.parseFrom(WireRemap.outgoing(opcode, singleServer.toByteArray())));
                // Restore the tested top-level tag and parse back into the generated message.
                var wireField = UnknownFieldSet.parseFrom(WireRemap.outgoing(opcode, singleServer.toByteArray())).getField(to);
                var restored = UnknownFieldSet.newBuilder().addField(from, wireField).build();
                assertEquals(message.getParserForType().parseFrom(singleServer.toByteArray()),
                        message.getParserForType().parseFrom(restored.toByteArray()));
            } else {
                byte[] incoming = WireRemap.incoming(opcode, singleClient.toByteArray());
                assertEquals(singleServer, UnknownFieldSet.parseFrom(incoming));
                assertEquals(message.getParserForType().parseFrom(singleServer.toByteArray()),
                        message.getParserForType().parseFrom(incoming));
            }
        }
        if (send) {
            assertEquals(client.build(), UnknownFieldSet.parseFrom(WireRemap.outgoing(opcode, message.toByteArray())));
        } else {
            assertEquals(retained.build(), UnknownFieldSet.parseFrom(WireRemap.incoming(opcode, client.build().toByteArray())));
        }
    }
}
