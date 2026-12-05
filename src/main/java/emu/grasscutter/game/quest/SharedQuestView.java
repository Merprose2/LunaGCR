package emu.grasscutter.game.quest;

import static emu.grasscutter.config.Configuration.GAME_OPTIONS;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.GameData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.*;
import emu.grasscutter.game.quest.enums.*;
import emu.grasscutter.server.packet.send.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * With Seamless Co-Op and questing.hostQuests on: quest steps the others in the world are on are shown
 * to this player for as long as they are in the world together, and what this player does for them
 * counts for the one whose quest it is. That includes quests this player already finished. It only
 * concerns this player's client: their own quests are neither changed nor saved, and the client gets
 * its own state back afterwards.
 */
public final class SharedQuestView {
    private static final int SYNC_DELAY_SECONDS = 2;

    /** @param replaced Whether the client has the owner's state of the whole quest, not just some steps. */
    private record Shown(Player owner, int[] vars, boolean replaced) {}

    private final Player viewer;
    /** Steps shown to the viewer, with the state that was sent. Unstarted ones were removed. */
    private final Map<Integer, QuestState> steps = new ConcurrentHashMap<>();
    /** Main quests those steps belong to. */
    private final Map<Integer, Shown> mains = new ConcurrentHashMap<>();

    private final AtomicBoolean queued = new AtomicBoolean();

    SharedQuestView(Player viewer) {
        this.viewer = viewer;
    }

    /** The players whose quests are shown, the host first. */
    private List<Player> getOwners() {
        if (!GAME_OPTIONS.questing.hostQuests) return List.of();
        var partners = this.viewer.getQuestManager().getCoopPartners();
        if (partners.isEmpty()) return partners;
        var host = this.viewer.getWorld().getHost();
        return partners.stream().sorted(Comparator.comparing(player -> player != host)).toList();
    }

    /**
     * Brings the viewer's client up to date a moment later. The delay lets a step everyone reaches
     * together start for the viewer too, instead of being shown first.
     */
    public void queueSync() {
        if (this.steps.isEmpty() && this.mains.isEmpty() && this.getOwners().isEmpty()) return;
        if (!this.queued.compareAndSet(false, true)) return;
        CompletableFuture.delayedExecutor(
                        SYNC_DELAY_SECONDS, TimeUnit.SECONDS, QuestManager.eventExecutor)
                .execute(
                        () -> {
                            this.queued.set(false);
                            try {
                                this.sync();
                            } catch (Exception e) {
                                Grasscutter.getLogger()
                                        .error("Failed to show shared quests to uid {}", this.viewer.getUid(), e);
                            }
                        });
    }

    private QuestState getOwnState(int subQuestId) {
        var own = this.viewer.getQuestManager().getQuestById(subQuestId);
        return own == null || own.getState() == null ? QuestState.QUEST_STATE_UNSTARTED : own.getState();
    }

    private static boolean isOver(GameMainQuest quest) {
        return quest != null
                && (quest.isFinished() || quest.getState() == ParentQuestState.PARENT_QUEST_STATE_FINISHED);
    }

    /** Whether the quest is in its owner's quest list, and not one that works in the background. */
    private static boolean isListed(GameMainQuest quest) {
        return !QuestManager.isOnlyWaiting(quest)
                && quest.getActiveQuests().stream()
                        .anyMatch(
                                q ->
                                        q.getQuestData() != null
                                                && !"QUEST_HIDDEN".equals(q.getQuestData().getShowType()));
    }

    /** The steps of another player's quest whose state differs from the viewer's own. */
    private Map<GameQuest, QuestState> getStepsToShow(GameMainQuest quest, boolean replace) {
        var result = new LinkedHashMap<GameQuest, QuestState>();
        for (var step : quest.getChildQuests().values()) {
            var own = this.getOwnState(step.getSubQuestId());
            var state = step.getState();
            boolean show =
                    switch (state) {
                        case QUEST_STATE_UNFINISHED -> own != QuestState.QUEST_STATE_UNFINISHED;
                        case QUEST_STATE_FINISHED -> own == QuestState.QUEST_STATE_UNSTARTED;
                        case QUEST_STATE_UNSTARTED -> replace && own != QuestState.QUEST_STATE_UNSTARTED;
                        default -> false;
                    };
            if (show) result.put(step, state);
        }
        // Without a step to help with there is nothing to see.
        return result.containsValue(QuestState.QUEST_STATE_UNFINISHED) ? result : Map.of();
    }

    private synchronized void sync() {
        var quests = this.viewer.getQuestManager();
        var host = this.viewer.getWorld() == null ? null : this.viewer.getWorld().getHost();
        var newMains = new LinkedHashMap<Integer, Shown>();
        var sources = new HashMap<Integer, GameMainQuest>();
        var newSteps = new LinkedHashMap<Integer, GameQuest>();
        for (var owner : this.getOwners()) {
            for (var main : owner.getQuestManager().getActiveMainQuests()) {
                int id = main.getParentQuestId();
                if (isOver(main) || newMains.containsKey(id)) continue;
                boolean replace = isOver(quests.getMainQuestById(id));
                if ((replace || owner != host) && !isListed(main)) continue;
                var show = this.getStepsToShow(main, replace);
                if (show.isEmpty()) continue;
                newMains.put(id, new Shown(owner, main.getQuestVars().clone(), replace));
                sources.put(id, main);
                show.keySet().forEach(step -> newSteps.put(step.getSubQuestId(), step));
            }
        }

        // What is no longer shown gets the viewer's own state back.
        var restored = new ArrayList<GameQuest>();
        for (int id : List.copyOf(this.steps.keySet())) {
            if (newSteps.containsKey(id)) continue;
            this.steps.remove(id);
            if (this.getOwnState(id) == QuestState.QUEST_STATE_UNSTARTED) {
                this.viewer.sendPacket(new PacketDelQuestNotify(id));
            } else {
                restored.add(quests.getQuestById(id));
            }
        }
        if (!restored.isEmpty()) this.viewer.sendPacket(new PacketQuestListUpdateNotify(restored));
        for (int id : List.copyOf(this.mains.keySet())) {
            if (newMains.containsKey(id)) continue;
            var old = this.mains.remove(id);
            var own = quests.getMainQuestById(id);
            if (own == null) continue;
            if (old.replaced()) {
                this.viewer.sendPacket(new PacketFinishedParentQuestUpdateNotify(own));
            }
            this.viewer.sendPacket(new PacketQuestUpdateQuestVarNotify(id, own.getQuestVars()));
        }

        var added = new ArrayList<String>();
        newMains.forEach(
                (id, shown) -> {
                    var old = this.mains.put(id, shown);
                    var own = quests.getMainQuestById(id);
                    boolean isNew = old == null || old.owner() != shown.owner();
                    if (isNew) added.add(id + " of " + shown.owner().getUid());
                    if (isNew && (own == null || shown.replaced())) {
                        this.viewer.sendPacket(new PacketFinishedParentQuestUpdateNotify(sources.get(id)));
                    } else if (old == null || !Arrays.equals(old.vars(), shown.vars())) {
                        // The viewer's own steps in the same quest need the viewer's variables.
                        if (own == null || isOver(own) || own.getActiveQuests().isEmpty()) {
                            this.viewer.sendPacket(new PacketQuestUpdateQuestVarNotify(id, shown.vars()));
                        }
                    }
                });
        var changed = new ArrayList<GameQuest>();
        newSteps.forEach(
                (id, step) -> {
                    var state = step.getState();
                    if (this.steps.put(id, state) == state) return;
                    if (state == QuestState.QUEST_STATE_UNSTARTED) {
                        this.viewer.sendPacket(new PacketDelQuestNotify(id));
                    } else {
                        changed.add(step);
                    }
                });
        if (!changed.isEmpty()) this.viewer.sendPacket(new PacketQuestListUpdateNotify(changed));
        if (!added.isEmpty()) {
            Grasscutter.getLogger()
                    .info("[Coop] Player {} is shown quests: {}", this.viewer.getUid(), added);
        }
    }

    private Player getOwner(int mainQuestId) {
        var shown = this.mains.get(mainQuestId);
        return shown != null && this.getOwners().contains(shown.owner()) ? shown.owner() : null;
    }

    /** The other player's main quest, if it is shown to the viewer. */
    public GameMainQuest getMainQuest(int mainQuestId) {
        var owner = this.getOwner(mainQuestId);
        return owner == null ? null : owner.getQuestManager().getMainQuestById(mainQuestId);
    }

    /** The other player's main quest, if the given step of it is shown to the viewer. */
    public GameMainQuest getMainQuestOfStep(int subQuestId) {
        var data = GameData.getQuestDataMap().get(subQuestId);
        return data == null || !this.steps.containsKey(subQuestId)
                ? null
                : this.getMainQuest(data.getMainId());
    }

    /**
     * A talk of a shown quest counts for the quest's owner instead of the viewer, unless the viewer's
     * own step waits for it.
     *
     * @return Whether the talk was handled here.
     */
    public boolean onTalk(int talkId, int npcEntityId) {
        var talk = GameData.getTalkConfigDataMap().get(talkId);
        if (talk == null || this.viewer.getQuestManager().isWaitingForTalk(talkId)) return false;
        var owner = this.getOwner(talk.getQuestId());
        if (owner == null) return false;
        if (owner.getScene() == this.viewer.getScene()) {
            owner.getTalkManager().triggerTalkAction(talkId, npcEntityId);
        } else {
            owner.getTalkManager().completeSharedTalk(talkId);
        }
        return true;
    }

    /** Using a gadget also counts for the shown steps. */
    public void onInteractGadget(int gadgetId) {
        var owners = this.getOwners();
        this.mains.values().stream()
                .map(Shown::owner)
                .distinct()
                .filter(owners::contains)
                .forEach(
                        owner ->
                                owner.getQuestManager()
                                        .queueEvent(QuestContent.QUEST_CONTENT_INTERACT_GADGET, gadgetId));
    }

    /** Reaching a spot also counts for the shown steps. */
    void checkRegions() {
        var scene = this.viewer.getScene();
        if (scene == null || this.steps.isEmpty()) return;
        this.steps.forEach(
                (id, state) -> {
                    if (state != QuestState.QUEST_STATE_UNFINISHED) return;
                    var main = this.getMainQuestOfStep(id);
                    var quest = main == null ? null : main.getChildQuestById(id);
                    if (quest == null || quest.getState() != QuestState.QUEST_STATE_UNFINISHED) return;
                    for (var region : quest.getEnterRegions(scene.getId())) {
                        if (region.contains(this.viewer.getPosition())) main.getOwner().onEnterRegion(region);
                    }
                });
    }
}
