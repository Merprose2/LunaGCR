package emu.grasscutter.game.world;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.quest.*;
import emu.grasscutter.scripts.constants.ScriptGadgetState;
import emu.grasscutter.scripts.data.SceneGroup;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * With Seamless Co-Op on, a guest can be on a step the world's owner is not on. The groups that step
 * needs are then added to the owner's world, unless the owner's own quests use them, and put back
 * the way they were once the guest leaves the scene.
 */
public final class GuestQuestGroups {
    /** Players who share a step reach it at about the same time; its world changes run once. */
    private static final long SAME_STEP_MS = 10_000;

    private record Run(int uid, long time) {}

    private record Saved(
            int uid,
            boolean loaded,
            int suite,
            Set<Integer> dead,
            Map<Integer, Integer> gadgets,
            Map<String, Integer> variables) {}

    private final Scene scene;
    private final Map<Integer, Saved> shown = new ConcurrentHashMap<>();
    private final Map<String, Run> runs = new ConcurrentHashMap<>();

    GuestQuestGroups(Scene scene) {
        this.scene = scene;
    }

    /** Whether this player is the one to run a step's world change, and not a repeat of it. */
    public boolean claim(Player player, String change) {
        if (!player.getQuestManager().isCoopQuesting()) return true;
        long now = System.currentTimeMillis();
        this.runs.values().removeIf(run -> now - run.time() > SAME_STEP_MS);
        var run =
                this.runs.compute(
                        change,
                        (key, old) ->
                                old == null || old.uid() == player.getUid()
                                        ? new Run(player.getUid(), now)
                                        : old);
        return run.uid() == player.getUid();
    }

    /** Whether a guest's quest may use the group in this world. */
    public boolean isFree(Player guest, int groupId) {
        var host = this.scene.getWorld().getHost();
        return host != null
                && guest.getQuestManager().isCoopQuesting()
                && host.getQuestManager().getSceneGroupSuite(this.scene.getId()).stream()
                        .noneMatch(suite -> suite.getGroup() == groupId);
    }

    /**
     * The owner's quests now use the group, so it is no longer put back. Call this after the owner's
     * quest recorded the group: until then, a guest's quest can still add it.
     */
    public synchronized void takeOver(int groupId) {
        this.shown.remove(groupId);
    }

    /** Loads a group for the owner's quest, which keeps it from being put back. */
    public synchronized int registerForOwner(GameQuest quest, int groupId) {
        int suite = this.scene.loadDynamicGroup(groupId);
        if (suite == -1) return -1;
        quest
                .getMainQuest()
                .getQuestGroupSuites()
                .add(
                        QuestGroupSuite.of()
                                .scene(this.scene.getId())
                                .group(groupId)
                                .suite(suite)
                                .build());
        this.takeOver(groupId);
        return suite;
    }

    public void showAll(Player guest, Collection<QuestGroupSuite> suites) {
        var latest = new LinkedHashMap<Integer, Integer>();
        suites.forEach(suite -> latest.put(suite.getGroup(), suite.getSuite()));
        latest.forEach(
                (groupId, suite) -> {
                    var current = this.scene.getScriptManager().getGroupInstanceById(groupId);
                    if (current == null || current.getActiveSuiteId() != suite) {
                        this.show(guest, groupId, suite);
                    }
                });
    }

    public synchronized void show(Player guest, int groupId, int suite) {
        if (suite <= 0 || guest.getScene() != this.scene || !this.isFree(guest, groupId)) return;
        this.save(guest, groupId);
        this.scene.getScriptManager().refreshGroupSuite(groupId, suite);
        this.keepLoaded(groupId, true);
        Grasscutter.getLogger()
                .info("[Coop] Group {} shows suite {} for the quest of guest {}", groupId, suite, guest.getUid());
    }

    private void keepLoaded(int groupId, boolean keep) {
        var group = this.scene.getScriptManager().findGroup(groupId);
        if (group != null) group.dontUnload = keep;
    }

    /** Adds a group that is only loaded while a quest needs it. */
    public synchronized void register(Player guest, int groupId) {
        if (guest.getScene() != this.scene
                || !this.isFree(guest, groupId)
                || this.scene.getScriptManager().getGroupInstanceById(groupId) != null) return;
        this.save(guest, groupId);
        this.scene.loadDynamicGroup(groupId);
        Grasscutter.getLogger()
                .info("[Coop] Group {} added for the quest of guest {}", groupId, guest.getUid());
    }

    public void unregister(Player guest, int groupId) {
        var saved = this.shown.get(groupId);
        if (saved == null || saved.uid() != guest.getUid()) return;
        this.shown.remove(groupId);
        this.putBack(groupId, saved);
    }

    void onPlayerLeft(Player player) {
        for (var entry : Map.copyOf(this.shown).entrySet()) {
            int groupId = entry.getKey();
            var saved = entry.getValue();
            if (saved.uid() != player.getUid() || !this.shown.remove(groupId, saved)) continue;

            // The stored state must be right even if the scene closes now; the rest can follow.
            if (this.scene.getPlayers().isEmpty()) {
                var state = this.scene.getScriptManager().getCachedGroupInstances().get(groupId);
                if (state != null) state.setActiveSuiteId(saved.suite());
                this.restoreState(groupId, saved);
                continue;
            }
            this.restoreState(groupId, saved);
            QuestManager.eventExecutor.submit(
                    () -> {
                        try {
                            this.putBack(groupId, saved);
                        } catch (Exception e) {
                            Grasscutter.getLogger()
                                    .error("Failed to put back group {} after a guest left", groupId, e);
                        }
                    });
        }
    }

    private void save(Player guest, int groupId) {
        this.shown.computeIfAbsent(
                groupId,
                id -> {
                    var scripts = this.scene.getScriptManager();
                    boolean loaded = scripts.getGroupInstanceById(id) != null;
                    var state = scripts.getCachedGroupInstanceById(id);
                    return state == null
                            ? new Saved(guest.getUid(), false, 0, Set.of(), Map.of(), Map.of())
                            : new Saved(
                                    guest.getUid(),
                                    loaded,
                                    state.getActiveSuiteId(),
                                    new HashSet<>(state.getDeadEntities()),
                                    new HashMap<>(state.getCachedGadgetStates()),
                                    new HashMap<>(state.getCachedVariables()));
                });
    }

    private void putBack(int groupId, Saved saved) {
        Grasscutter.getLogger()
                .info("[Coop] Group {} is put back after the quest of guest {}", groupId, saved.uid());
        this.keepLoaded(groupId, false);
        if (saved.loaded() && saved.suite() > 0) {
            this.scene.getScriptManager().refreshGroupSuite(groupId, saved.suite());
        } else if (!saved.loaded()) {
            this.scene.unregisterDynamicGroup(groupId);
        }
        this.restoreState(groupId, saved);
    }

    private void restoreState(int groupId, Saved saved) {
        var state = this.scene.getScriptManager().getCachedGroupInstances().get(groupId);
        if (state == null) return;
        var group = state.getLuaGroup();

        // Loot the owner got meanwhile stays taken.
        state.getDeadEntities().removeIf(id -> !saved.dead().contains(id) && !isLoot(group, state, id));
        state
                .getCachedGadgetStates()
                .entrySet()
                .removeIf(
                        gadget ->
                                !saved.gadgets().containsKey(gadget.getKey())
                                        && gadget.getValue() != ScriptGadgetState.ChestOpened);
        saved
                .gadgets()
                .forEach(
                        (id, value) ->
                                state
                                        .getCachedGadgetStates()
                                        .compute(
                                                id,
                                                (key, now) ->
                                                        now != null && now == ScriptGadgetState.ChestOpened
                                                                ? now
                                                                : value));
        state.getCachedVariables().keySet().retainAll(saved.variables().keySet());
        state.getCachedVariables().putAll(saved.variables());
        state.save();
    }

    private static boolean isLoot(SceneGroup group, SceneGroupInstance state, int configId) {
        if (Integer.valueOf(ScriptGadgetState.ChestOpened)
                .equals(state.getCachedGadgetStates().get(configId))) return true;
        var gadget = group == null || group.gadgets == null ? null : group.gadgets.get(configId);
        return gadget != null && gadget.point_type != 0;
    }
}
