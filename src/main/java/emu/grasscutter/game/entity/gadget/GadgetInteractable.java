package emu.grasscutter.game.entity.gadget;

import static emu.grasscutter.net.proto.InterOpTypeOuterClass.InterOpType.InterOpType_INTER_OP_FINISH;
import static emu.grasscutter.net.proto.InteractTypeOuterClass.InteractType.InteractType_INTERACT_CONSUM;

import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.GadgetInteractData;
import emu.grasscutter.game.entity.EntityGadget;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.proto.GadgetInteractReqOuterClass.GadgetInteractReq;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.net.proto.SceneGadgetInfoOuterClass.SceneGadgetInfo;
import emu.grasscutter.server.packet.send.PacketGadgetInteractRsp;

/**
 * A placed gadget with an interact_id: interacting costs the configured items and puts the gadget in
 * the configured state, which its scene script reacts to (e.g. the food offered to Cloud Retainer).
 */
public final class GadgetInteractable extends GadgetContent {
    private final GadgetInteractData data;

    private GadgetInteractable(EntityGadget gadget, GadgetInteractData data) {
        super(gadget);
        this.data = data;
    }

    /** Returns null if the gadget has no interact_id, or one that needs a mechanic not handled here. */
    public static GadgetInteractable create(EntityGadget gadget) {
        var placement = gadget.getMetaGadget();
        if (placement == null || placement.interact_id <= 0 || placement.point_type > 0) return null;

        var data = GameData.getGadgetInteractDataMap().get(placement.interact_id);
        if (data == null || data.getActionList().isEmpty()) return null;
        boolean supported =
                data.getActionList().stream()
                                .allMatch(
                                        a ->
                                                a.getActionType().equals("INTERACT_ACTION_STATE")
                                                        && a.getParam() != null
                                                        && a.getParam().length > 0)
                        && data.getCondList().stream()
                                .allMatch(
                                        c ->
                                                c.getCondType().equals("INTERACT_COND_OFFERING_LEVEL")
                                                        || c.getCondType()
                                                                .equals("INTERACT_COND_PLAYER_LEVEL_GREATER_EQUAL_THAN"));
        return supported ? new GadgetInteractable(gadget, data) : null;
    }

    @Override
    public synchronized boolean onInteract(Player player, GadgetInteractReq req) {
        var gadget = getGadget();
        int state = data.getActionList().get(0).getParam()[0];
        boolean finish = req.getOpType() == InterOpType_INTER_OP_FINISH;

        if (gadget.getState() == state
                || (player != gadget.getScene().getWorld().getHost() && !data.isMpModeInteract())
                || player.getPosition().computeDistance(gadget.getPosition()) > 8
                || !meetsConditions(player)
                || (finish && !pay(player))) {
            player.sendPacket(
                    new PacketGadgetInteractRsp(
                            gadget.getId(),
                            gadget.getGadgetId(),
                            InteractType_INTERACT_CONSUM,
                            Retcode.RET_GADGET_INTERACT_COND_NOT_MEET_VALUE));
            return false;
        }

        player.sendPacket(
                new PacketGadgetInteractRsp(gadget, InteractType_INTERACT_CONSUM, req.getOpType()));
        if (finish) gadget.updateState(state);
        return false;
    }

    private boolean meetsConditions(Player player) {
        return data.getCondList().stream()
                .allMatch(
                        cond -> {
                            int first = Integer.parseInt(cond.getParam()[0]);
                            return cond.getCondType().equals("INTERACT_COND_OFFERING_LEVEL")
                                    ? player.getOfferingLevel(first) >= Integer.parseInt(cond.getParam()[1])
                                    : player.getLevel() >= first;
                        });
    }

    private boolean pay(Player player) {
        var inventory = player.getInventory();
        if (data.isConsumeItemNum()) return inventory.payItems(data.getCostItems());
        // Items that are not used up only have to be in the bag.
        return data.getCostItems().stream()
                .allMatch(i -> inventory.getItemCountById(i.getId()) >= i.getCount());
    }

    @Override
    public void onBuildProto(SceneGadgetInfo.Builder gadgetInfo) {}
}
