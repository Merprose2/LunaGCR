// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit 250297da
package emu.grasscutter.game.quest.exec;

import emu.grasscutter.data.excels.quest.QuestData.QuestExecParam;
import emu.grasscutter.game.entity.EntityVehicle;
import emu.grasscutter.game.quest.GameQuest;
import emu.grasscutter.game.quest.QuestValueExec;
import emu.grasscutter.game.quest.enums.QuestExec;
import emu.grasscutter.game.quest.handlers.QuestExecHandler;
import emu.grasscutter.net.proto.VehicleInteractTypeOuterClass.VehicleInteractType;
import emu.grasscutter.server.packet.send.PacketVehicleInteractRsp;
import java.util.ArrayList;

/**
 * [] or [gadgetId]: takes the player off the vehicle they ride, or only off a vehicle of the given
 * gadget id. Doing nothing when the player rides nothing is a success, like the quest data expects.
 */
@QuestValueExec(QuestExec.QUEST_EXEC_EXIT_VEHICLE)
public final class ExecExitVehicle extends QuestExecHandler {
    /** The gadget id filter; 0 means any vehicle, -1 means the parameters are malformed. */
    static int parseGadgetId(String... params) {
        if (params == null || params.length == 0) return 0;
        if (params.length > 1) return -1;
        try {
            int gadgetId = Integer.parseInt(params[0].trim());
            return gadgetId < 0 ? -1 : gadgetId;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    @Override
    public boolean execute(GameQuest quest, QuestExecParam condition, String... params) {
        int gadgetId = parseGadgetId(params);
        if (gadgetId < 0) return false;

        var player = quest.getOwner();
        var scene = player.getScene();
        if (scene == null) return true;
        for (var entity : new ArrayList<>(scene.getEntities().values())) {
            if (!(entity instanceof EntityVehicle vehicle)
                    || (gadgetId != 0 && vehicle.getGadgetId() != gadgetId)) {
                continue;
            }
            synchronized (vehicle) {
                var member =
                        vehicle.getVehicleMembers().stream()
                                .filter(rider -> rider.getUid() == player.getUid())
                                .findFirst()
                                .orElse(null);
                if (member == null) continue;
                var out = VehicleInteractType.VehicleInteractType_VEHICLE_INTERACT_OUT;
                player.sendPacket(new PacketVehicleInteractRsp(vehicle, member, out));
                vehicle.getVehicleMembers().remove(member);
                player.getStaminaManager().handleVehicleInteractReq(player.getSession(), vehicle.getId(), out);
                return true;
            }
        }
        return true;
    }
}
