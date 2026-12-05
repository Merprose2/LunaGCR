package emu.grasscutter.game.entity.gadget.chest;

import emu.grasscutter.game.entity.gadget.GadgetChest;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.game.world.ChestReward;
import emu.grasscutter.server.event.player.PlayerOpenChestEvent;
import java.util.*;

public class NormalChestInteractHandler implements ChestInteractHandler {
    private final ChestReward chestReward;

    public NormalChestInteractHandler(ChestReward rewardData) {
        this.chestReward = rewardData;
    }

    @Override
    public boolean isTwoStep() {
        return false;
    }

    @Override
    public boolean onInteract(GadgetChest chest, Player player) {
        // Invoke open chest event.
        var event = new PlayerOpenChestEvent(player, chest, this.chestReward);
        event.call();
        if (event.isCanceled()) return true;

        var mora = chestReward.getMora() * (1 + (player.getWorldLevel() - 1) * 0.5);
        // With Seamless Co-Op on, only those who didn't have this chest yet.
        var receivers = player.getServer().getDropSystem().claimChestRewards(chest.getGadget(), player);
        for (var receiver : receivers) {
            receiver.earnExp(chestReward.getAdvExp());
            receiver.getInventory().addItem(201, chestReward.getResin());
            receiver.getInventory().addItem(202, (int) mora);
        }

        for (int i = 0; i < chestReward.getContent().size(); i++) {
            var item = chestReward.getContent().get(i);
            if (!isChestItem(item.getItemId())) continue;
            this.giveItem(chest, player, receivers, item.getItemId(), item.getCount());
        }

        var random = new Random(System.currentTimeMillis());
        var randomPool =
                chestReward.getRandomContent().stream().filter(item -> isChestItem(item.getItemId())).toList();
        for (int i = 0; i < chestReward.getRandomCount() && !randomPool.isEmpty(); i++) {
            var item = randomPool.get(random.nextInt(randomPool.size()));
            this.giveItem(chest, player, receivers, item.getItemId(), item.getCount());
        }

        return true;
    }

    private void giveItem(
            GadgetChest chest, Player opener, List<Player> receivers, int itemId, int count) {
        if (!opener.getQuestManager().isCoopQuesting()) {
            chest.getGadget().getScene().addItemEntity(itemId, count, chest.getGadget());
            return;
        }
        // Anyone could pick it up from the ground, so it goes straight to the right players.
        receivers.forEach(
                receiver -> receiver.getInventory().addItem(itemId, count, ActionReason.OpenChest));
    }

    /**
     * The fallback reward table predates the real chest drops and lists wish items and 5-star gear.
     * Official chests never drop either, so the fallback leaves them out.
     */
    private static boolean isChestItem(int itemId) {
        if (itemId == 223 || itemId == 224) return false; // Intertwined / Acquaint Fate
        var data = emu.grasscutter.data.GameData.getItemDataMap().get(itemId);
        return data == null || data.getRankLevel() < 5;
    }
}
