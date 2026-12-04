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
 * With Seamless Co-Op and questing.hostQuests on: the host's quest steps a guest is not on are shown
 * to the guest for as long as they are in the host's world, and what the guest does for them counts
 * for the host. This only concerns the guest's client. The guest's own quests are neither changed
 * nor saved, so nothing of this is left once the session ends.
 */
public final class HostQuestView {
    private static final int SYNC_DELAY_SECONDS = 2;

    private final Player guest;
    /** Steps of the host shown to the guest, with the state that was sent. */
    private final Map<Integer, QuestState> shown = new ConcurrentHashMap<>();
    /** Main quests those steps belong to, with the quest variables that were sent. */
    private final Map<Integer, int[]> shownMains = new ConcurrentHashMap<>();

    private final AtomicBoolean queued = new AtomicBoolean();

    HostQuestView(Player guest) {
        this.guest = guest;
    }

    private Player getHost() {
        if (!GAME_OPTIONS.questing.hostQuests || !this.guest.getQuestManager().isCoopQuesting()) {
            return null;
        }
        var host = this.guest.getWorld().getHost();
        return host == this.guest ? null : host;
    }

    /**
     * Brings the guest's client up to date a moment later. The delay lets a step everyone reaches
     * together start for the guest too, instead of being shown first.
     */
    public void queueSync() {
        if (this.getHost() == null && this.shown.isEmpty() && this.shownMains.isEmpty()) return;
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
                                        .error("Failed to show the host's quests to uid {}", this.guest.getUid(), e);
                            }
                        });
    }

    private boolean hasStarted(int subQuestId) {
        var own = this.guest.getQuestManager().getQuestById(subQuestId);
        return own != null && own.getState() != QuestState.QUEST_STATE_UNSTARTED;
    }

    private static boolean isOver(GameMainQuest quest) {
        return quest.isFinished() || quest.getState() == ParentQuestState.PARENT_QUEST_STATE_FINISHED;
    }

    private synchronized void sync() {
        var quests = this.guest.getQuestManager();
        var mains = new LinkedHashMap<Integer, GameMainQuest>();
        var steps = new LinkedHashMap<Integer, GameQuest>();
        var host = this.getHost();
        if (host != null) {
            for (var main : host.getQuestManager().getActiveMainQuests()) {
                var own = quests.getMainQuestById(main.getParentQuestId());
                if (isOver(main) || (own != null && isOver(own))) continue;
                if (main.getActiveQuests().stream().allMatch(q -> this.hasStarted(q.getSubQuestId()))) {
                    continue;
                }
                mains.put(main.getParentQuestId(), main);
                main.getChildQuests().values().stream()
                        .filter(
                                q ->
                                        q.getState() == QuestState.QUEST_STATE_UNFINISHED
                                                || q.getState() == QuestState.QUEST_STATE_FINISHED)
                        .filter(q -> !this.hasStarted(q.getSubQuestId()))
                        .forEach(q -> steps.put(q.getSubQuestId(), q));
            }
        }

        // What is no longer shown. Steps the guest started meanwhile were sent as their own.
        for (int id : List.copyOf(this.shown.keySet())) {
            if (steps.containsKey(id)) continue;
            this.shown.remove(id);
            if (!this.hasStarted(id)) this.guest.sendPacket(new PacketDelQuestNotify(id));
        }
        for (int id : List.copyOf(this.shownMains.keySet())) {
            if (mains.containsKey(id)) continue;
            this.shownMains.remove(id);
            var own = quests.getMainQuestById(id);
            if (own != null) {
                this.guest.sendPacket(new PacketQuestUpdateQuestVarNotify(id, own.getQuestVars()));
            }
        }

        var added = 0;
        for (var main : mains.values()) {
            int id = main.getParentQuestId();
            var vars = main.getQuestVars().clone();
            var old = this.shownMains.put(id, vars);
            if (old == null && quests.getMainQuestById(id) == null) {
                this.guest.sendPacket(new PacketFinishedParentQuestUpdateNotify(main));
            } else if (!Arrays.equals(old, vars)) {
                this.guest.sendPacket(new PacketQuestUpdateQuestVarNotify(id, vars));
            }
            if (old == null) added++;
        }
        var changed =
                steps.values().stream()
                        .filter(q -> this.shown.put(q.getSubQuestId(), q.getState()) != q.getState())
                        .toList();
        if (!changed.isEmpty()) this.guest.sendPacket(new PacketQuestListUpdateNotify(changed));
        if (added > 0) {
            Grasscutter.getLogger()
                    .info(
                            "[Coop] Guest {} is shown quests of host {}: {}",
                            this.guest.getUid(),
                            host.getUid(),
                            mains.keySet());
        }
    }

    /** The host's main quest, if it is shown to the guest. */
    public GameMainQuest getMainQuest(int mainQuestId) {
        var host = this.getHost();
        return host == null || !this.shownMains.containsKey(mainQuestId)
                ? null
                : host.getQuestManager().getMainQuestById(mainQuestId);
    }

    /** The host's main quest, if the given step of it is shown to the guest. */
    public GameMainQuest getMainQuestOfStep(int subQuestId) {
        var data = GameData.getQuestDataMap().get(subQuestId);
        return data == null || !this.shown.containsKey(subQuestId)
                ? null
                : this.getMainQuest(data.getMainId());
    }

    /**
     * A talk of a shown quest counts for the host instead of the guest, unless the guest's own step
     * waits for it.
     *
     * @return Whether the talk was handled here.
     */
    public boolean onTalk(int talkId, int npcEntityId) {
        var talk = GameData.getTalkConfigDataMap().get(talkId);
        if (talk == null
                || this.getMainQuest(talk.getQuestId()) == null
                || this.guest.getQuestManager().isWaitingForTalk(talkId)) return false;
        var host = this.getHost();
        if (host == null) return false;
        if (host.getScene() == this.guest.getScene()) {
            host.getTalkManager().triggerTalkAction(talkId, npcEntityId);
        } else {
            host.getTalkManager().completeSharedTalk(talkId);
        }
        return true;
    }

    /** Using a gadget also counts for the host's shown steps. */
    public void onInteractGadget(int gadgetId) {
        var host = this.getHost();
        if (host == null || this.shown.isEmpty()) return;
        host.getQuestManager().queueEvent(QuestContent.QUEST_CONTENT_INTERACT_GADGET, gadgetId);
    }

    /** Reaching a spot also counts for the host's shown steps. */
    void checkRegions() {
        var host = this.getHost();
        var scene = this.guest.getScene();
        if (host == null || scene == null || this.shown.isEmpty()) return;
        host.getQuestManager()
                .forEachActiveQuest(
                        quest -> {
                            if (quest.getState() != QuestState.QUEST_STATE_UNFINISHED
                                    || !this.shown.containsKey(quest.getSubQuestId())) return;
                            for (var region : quest.getEnterRegions(scene.getId())) {
                                if (region.contains(this.guest.getPosition())) host.onEnterRegion(region);
                            }
                        });
    }
}
