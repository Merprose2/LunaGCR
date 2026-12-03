package emu.grasscutter.data.excels;

import emu.grasscutter.data.*;
import emu.grasscutter.data.common.ItemParamData;
import java.util.*;
import lombok.Getter;

/** What interacting with a placed gadget needs, costs and does (the placement's interact_id). */
@ResourceType(name = "GadgetInteractExcelConfigData.json")
@Getter
public class GadgetInteractData extends GameResource {
    private int interactId;

    /** Whether the cost items are used up, or only have to be in the bag. */
    private boolean consumeItemNum;

    private boolean isMpModeInteract;
    private List<Action> actionList;
    private List<Cond> condList;
    private List<ItemParamData> costItems;

    @Override
    public int getId() {
        return interactId;
    }

    @Override
    public void onLoad() {
        // The data pads each list with empty entries.
        this.actionList =
                actionList == null ? List.of() : actionList.stream().filter(a -> a.actionType != null).toList();
        this.condList =
                condList == null ? List.of() : condList.stream().filter(c -> c.condType != null).toList();
        this.costItems =
                costItems == null
                        ? List.of()
                        : costItems.stream().filter(i -> i.getId() > 0 && i.getCount() > 0).toList();
    }

    @Getter
    public static class Action {
        private String actionType;
        private int[] param;
    }

    @Getter
    public static class Cond {
        private String condType;
        private String[] param;
    }
}
