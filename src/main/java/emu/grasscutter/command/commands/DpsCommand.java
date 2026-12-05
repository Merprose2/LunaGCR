package emu.grasscutter.command.commands;

import static emu.grasscutter.utils.lang.Language.translate;

import emu.grasscutter.command.*;
import emu.grasscutter.game.player.Player;
import java.util.List;

@Command(
        label = "dps",
        aliases = {"damage"},
        usage = {"start", "live", "report", "stop"},
        permissionTargeted = "player.dps.others")
public final class DpsCommand implements CommandHandler {

    @Override
    public void execute(Player sender, Player targetPlayer, List<String> args) {
        var tracker = targetPlayer.getDamageTracker();
        switch (args.isEmpty() ? "" : args.get(0).toLowerCase()) {
            case "start", "live" -> {
                tracker.start(args.get(0).equalsIgnoreCase("live"));
                CommandHandler.sendMessage(sender, translate(sender, "commands.dps.started"));
            }
            case "report" -> this.report(sender, targetPlayer);
            case "stop" -> {
                tracker.stop();
                this.report(sender, targetPlayer);
            }
            default -> this.sendUsageMessage(sender);
        }
    }

    private void report(Player sender, Player targetPlayer) {
        var tracker = targetPlayer.getDamageTracker();
        if (!tracker.hasHits()) {
            CommandHandler.sendMessage(sender, translate(sender, "commands.dps.no_hits"));
            return;
        }
        tracker.report().forEach(line -> CommandHandler.sendMessage(sender, line));
    }
}
