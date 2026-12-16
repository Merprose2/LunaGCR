package emu.grasscutter.game.props.ItemUseAction;

import emu.grasscutter.data.GameData;
import emu.grasscutter.data.common.ItemParamData;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.props.ActionReason;
import emu.grasscutter.game.props.ItemUseOp;
import java.util.LinkedHashMap;

public class ItemUseChestSelectItem extends ItemUseSelectItems {
    private final int[] optionItemCounts;

    public ItemUseChestSelectItem(String[] useParam) {
        this(useParam, 0);
    }

    public ItemUseChestSelectItem(String[] useParam, int itemId) {
        String[] options = useParam[0].split(",");
        if (options.length == 21) {
            // The client lists Snezhnaya first, ahead of the seven regions in older item data.
            String addedOptions = switch (itemId) {
                case 115016 -> "104365:1,104368:1,104371:1";
                case 115017 -> "104366:1,104369:1,104372:1";
                case 115024 -> "114085:1,114089:1,114093:1";
                case 115025 -> "114086:1,114090:1,114094:1";
                default -> "";
            };
            if (!addedOptions.isEmpty()) options = (addedOptions + "," + useParam[0]).split(",");
        }
        this.optionItemIds = new int[options.length];
        this.optionItemCounts = new int[options.length];
        for (int i = 0; i < options.length; i++) {
            String[] optionParts = options[i].split(":");
            try {
                this.optionItemIds[i] = Integer.parseInt(optionParts[0]);
            } catch (NumberFormatException ignored) {
                this.optionItemIds[i] = INVALID;
            }
            try {
                this.optionItemCounts[i] = Integer.parseInt(optionParts[1]);
            } catch (NumberFormatException | IndexOutOfBoundsException ignored) {
                this.optionItemCounts[i] = INVALID;
            }
        }
    }

    @Override
    public ItemUseOp getItemUseOp() {
        return ItemUseOp.ITEM_USE_CHEST_SELECT_ITEM;
    }

    @Override
    public boolean useItem(UseItemParams params) {
        if (params.optionIds.size() <= 1) return super.useItem(params);
        if (params.optionIds.size() != params.count) return false;

        var counts = new LinkedHashMap<Integer, Integer>();
        for (int option : params.optionIds) {
            int itemId = getItemId(option);
            int count = getItemCount(option);
            if (count <= 0 || !GameData.getItemDataMap().containsKey(itemId)) return false;
            int current = counts.getOrDefault(itemId, 0);
            if (count > Integer.MAX_VALUE - current) return false;
            counts.put(itemId, current + count);
        }

        var items = counts.entrySet().stream()
                .map(entry -> new ItemParamData(entry.getKey(), entry.getValue()))
                .toList();
        var inventory = params.player.getInventory();
        synchronized (inventory) {
            if (!inventory.hasRoomFor(items)) return false;
            inventory.addItems(items.stream().map(GameItem::new).toList(), ActionReason.Shop);
        }
        return true;
    }

    @Override
    protected int getItemCount(int index) {
		if ((optionItemCounts == null) || (index < 0) || (index >= optionItemCounts.length)) {
			return INVALID;
		}
		return this.optionItemCounts[index];
	}
}
