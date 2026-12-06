package emu.grasscutter.game.player;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.command.CommandHandler;
import emu.grasscutter.game.entity.*;
import emu.grasscutter.game.props.*;
import emu.grasscutter.net.proto.AttackResultOuterClass.AttackResult;
import emu.grasscutter.utils.Utils;
import emu.grasscutter.utils.lang.Language;
import java.util.*;
import java.util.stream.Collectors;

/** Adds up the damage a player's characters do, for the dps command. */
public final class DamageTracker {
    /** Longer breaks between hits don't count as fighting. */
    private static final long LONGEST_BREAK = 5000;

    private static final long LIVE_INTERVAL = 3000;

    /** A name to translate for the report only, so that hits don't have to look up texts. */
    private record Name(long textHash, String fallback) {}

    private final Player player;
    private final Map<Name, Double> elements = new HashMap<>();
    private final Map<Name, Double> characters = new HashMap<>();
    private final Map<Name, Double> abilities = new HashMap<>();
    private final Map<Name, Double> targets = new HashMap<>();

    /** How often each yes/no field of the hits was set, and the damage of those hits. */
    private final int[] flagHits = new int[5];

    private final double[] flagDamage = new double[5];

    private boolean running;
    private boolean live;
    private double total;
    private double best;
    private double overkill;
    private double taken;
    private double peak;
    private double secondTotal;
    private int hits;
    private long secondStart;
    private long firstHit;
    private long lastHit;
    private long breaks;
    private long lastLive;
    private double lastLiveTotal;

    public DamageTracker(Player player) {
        this.player = player;
    }

    public synchronized boolean isRunning() {
        return this.running;
    }

    public synchronized boolean hasHits() {
        return this.hits > 0 || this.taken > 0;
    }

    /**
     * Starts again from zero.
     *
     * @param live Whether to write the damage so far into the chat during the fight.
     */
    public synchronized void start(boolean live) {
        this.elements.clear();
        this.characters.clear();
        this.abilities.clear();
        this.targets.clear();
        this.total = this.best = this.overkill = this.taken = this.peak = 0;
        this.secondTotal = this.lastLiveTotal = 0;
        this.hits = 0;
        Arrays.fill(this.flagHits, 0);
        Arrays.fill(this.flagDamage, 0);
        this.secondStart = this.firstHit = this.lastHit = this.breaks = this.lastLive = 0;
        this.live = live;
        this.running = true;
    }

    public synchronized void stop() {
        if (this.running && this.hits > 0) this.logFlags();
        this.running = false;
    }

    /** Counts a hit for the player whose character did it, or who was hit. */
    public static void onHit(GameEntity target, GameEntity attacker, AttackResult hit) {
        float damage = hit.getDamage();
        if (!(damage > 0)) return;
        if (target instanceof EntityAvatar avatar) {
            avatar.getPlayer().getDamageTracker().addTaken(damage);
        } else if (target instanceof EntityMonster monster
                && findAvatar(attacker) instanceof EntityAvatar avatar) {
            var tracker = avatar.getPlayer().getDamageTracker();
            if (tracker.isRunning()) tracker.addHit(avatar, attacker, monster, hit);
        }
    }

    /** The character behind a hit: it can come from something the character placed. */
    private static GameEntity findAvatar(GameEntity attacker) {
        for (int i = 0; i < 8 && attacker != null && !(attacker instanceof EntityAvatar); i++) {
            if (attacker instanceof EntityClientGadget gadget) {
                attacker = gadget.getScene().getEntityById(gadget.getOwnerEntityId());
            } else if (attacker instanceof EntityGadget gadget) {
                attacker = gadget.getOwner();
            } else {
                return null;
            }
        }
        return attacker;
    }

    private synchronized void addTaken(float damage) {
        if (this.running) this.taken += damage;
    }

    private synchronized void addHit(
            EntityAvatar avatar, GameEntity attacker, EntityMonster monster, AttackResult hit) {
        if (!this.running) return;
        double damage = hit.getDamage();
        long now = System.currentTimeMillis();
        if (this.firstHit == 0) this.firstHit = now;
        else if (now - this.lastHit > LONGEST_BREAK) this.breaks += now - this.lastHit;
        this.lastHit = now;

        if (now - this.secondStart >= 1000) {
            this.secondStart = now;
            this.secondTotal = 0;
        }
        this.secondTotal += damage;
        this.peak = Math.max(this.peak, this.secondTotal);

        var flags = flags(hit);
        for (int i = 0; i < flags.length; i++) {
            if (!flags[i]) continue;
            this.flagHits[i]++;
            this.flagDamage[i] += damage;
        }

        this.hits++;
        this.total += damage;
        this.best = Math.max(this.best, damage);
        float hp = monster.getFightProperty(FightProperty.FIGHT_PROP_CUR_HP);
        this.overkill += Math.max(0, damage - Math.max(0, hp));

        this.elements.merge(new Name(0, elementName(hit.getElementType())), damage, Double::sum);
        this.characters.merge(
                new Name(avatar.getAvatar().getAvatarData().getNameTextMapHash(), "Character"),
                damage,
                Double::sum);
        this.abilities.merge(new Name(0, abilityName(attacker, hit)), damage, Double::sum);
        this.targets.merge(monsterName(monster), damage, Double::sum);
    }

    /** The yes/no fields of a hit. None of them has a name in this version, the first is the crit. */
    private static boolean[] flags(AttackResult hit) {
        return new boolean[] {
            hit.getEPLABAAGCKE(),
            hit.getGGAMPLOEPMG(),
            hit.getPKOFLCBFEOA(),
            hit.getDMIEAHDCHFA(),
            hit.getOMJGKPMPFBI()
        };
    }

    /** Crits are about as frequent as the crit rate and clearly stronger, so this shows the right field. */
    private void logFlags() {
        var line = new StringBuilder("[DPS] %d hits. Set fields (hits, damage compared to the others):".formatted(this.hits));
        for (int i = 0; i < this.flagHits.length; i++) {
            int with = this.flagHits[i];
            int without = this.hits - with;
            double factor =
                    with == 0 || without == 0
                            ? 0
                            : (this.flagDamage[i] / with) / ((this.total - this.flagDamage[i]) / without);
            line.append(String.format(Locale.ROOT, " %d: %d, x%.2f;", i + 1, with, factor));
        }
        Grasscutter.getLogger().info(line.toString());
    }

    /** Called about once per second. */
    public void onTick() {
        String message = null;
        synchronized (this) {
            long now = System.currentTimeMillis();
            if (this.running
                    && this.live
                    && this.total > this.lastLiveTotal
                    && now - this.lastLive >= LIVE_INTERVAL) {
                this.lastLive = now;
                this.lastLiveTotal = this.total;
                double dps = this.total / this.seconds();
                message = "Damage: %s | DPS: %s | Grade: %s".formatted(number(this.total), number(dps), grade(dps));
            }
        }
        if (message != null) CommandHandler.sendMessage(this.player, message);
    }

    private double seconds() {
        return Math.max(1, (this.lastHit - this.firstHit - this.breaks) / 1000.0);
    }

    public synchronized List<String> report() {
        var lines = new ArrayList<String>();
        double dps = this.total / this.seconds();
        lines.add(
                "Total: %s | Time: %.0fs | DPS: %s | Grade: %s"
                        .formatted(number(this.total), this.seconds(), number(dps), grade(dps)));
        lines.add(
                "Best second: %s | Best hit: %s | Average hit: %s | Hits: %d"
                        .formatted(
                                number(this.peak),
                                number(this.best),
                                number(this.hits == 0 ? 0 : this.total / this.hits),
                                this.hits));
        lines.add(
                "Crits: %d%% (%d of %d) | Taken: %s | Overkill: %s"
                        .formatted(
                                this.hits == 0 ? 0 : Math.round(100.0 * this.flagHits[0] / this.hits),
                                this.flagHits[0],
                                this.hits,
                                number(this.taken),
                                number(this.overkill)));
        if (this.total > 0) {
            lines.add("Elements: " + this.shares(this.elements));
            lines.add("Characters: " + this.shares(this.characters));
            lines.add("Abilities: " + this.shares(this.abilities));
            lines.add("Targets: " + this.shares(this.targets));
        }
        return lines;
    }

    private String shares(Map<Name, Double> damage) {
        return damage.entrySet().stream()
                .sorted(Map.Entry.<Name, Double>comparingByValue().reversed())
                .limit(5)
                .map(e -> "%s %.0f%%".formatted(this.text(e.getKey()), 100 * e.getValue() / this.total))
                .collect(Collectors.joining(", "));
    }

    /** S at 20K DPS or more, then A 10K, B 5K, C 2K, otherwise D. */
    static String grade(double dps) {
        if (dps >= 20_000) return "S";
        if (dps >= 10_000) return "A";
        if (dps >= 5_000) return "B";
        if (dps >= 2_000) return "C";
        return "D";
    }

    private static String number(double value) {
        if (value >= 1_000_000) return String.format(Locale.ROOT, "%.2fM", value / 1_000_000);
        if (value >= 10_000) return String.format(Locale.ROOT, "%.1fK", value / 1000);
        return String.format(Locale.ROOT, "%.0f", value);
    }

    private static String elementName(int type) {
        return switch (ElementType.getTypeByValue(type)) {
            case Fire -> "Pyro";
            case Water -> "Hydro";
            case Grass -> "Dendro";
            case Electric -> "Electro";
            case Ice, Frozen -> "Cryo";
            case Wind -> "Anemo";
            case Rock -> "Geo";
            default -> "Physical";
        };
    }

    private static String abilityName(GameEntity attacker, AttackResult hit) {
        int index = hit.getAbilityIdentifier().getInstancedAbilityId() - 1;
        var abilities = attacker.getInstancedAbilities();
        if (index < 0 || index >= abilities.size()) return "Other";
        var ability = abilities.get(index);
        if (ability == null || ability.getData() == null || ability.getData().abilityName == null) {
            return "Other";
        }
        return ability.getData().abilityName.replaceFirst("^Avatar_", "").replace('_', ' ');
    }

    private static Name monsterName(EntityMonster monster) {
        var data = monster.getMonsterData();
        if (data == null) return new Name(0, "Enemy");
        var describe = data.getDescribeData();
        return new Name(
                describe == null ? 0 : describe.getNameTextMapHash(),
                data.getMonsterName() == null ? "Enemy" : data.getMonsterName().replace('_', ' '));
    }

    private String text(Name name) {
        var strings = name.textHash() == 0 ? null : Language.getTextMapKey(name.textHash());
        if (strings == null) return name.fallback();
        var account = this.player.getAccount();
        var text = strings.getGC(Utils.getLanguageCode(account == null ? Locale.US : account.getLocale()));
        return text == null || text.startsWith("[") ? name.fallback() : text;
    }
}
