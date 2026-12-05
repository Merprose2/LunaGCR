package emu.grasscutter.command.commands;

import static emu.grasscutter.utils.lang.Language.translate;

import emu.grasscutter.command.*;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.world.SceneGroupInstance;
import java.util.List;

@Command(
        label = "group",
        aliases = {"gr"},
        usage = {"refresh <groupId> [<suiteId>]", "reset <groupId> [<groupId>...]"},
        permission = "player.group",
        permissionTargeted = "player.group.others")
public final class GroupCommand implements CommandHandler {

    @Override
    public void execute(Player sender, Player targetPlayer, List<String> args) {
        if (args.isEmpty()) {
            return;
        }
        String cmd = args.remove(0).toLowerCase();

        if (cmd.equals("reset")) {
            this.reset(sender, targetPlayer, args);
            return;
        }

        int groupId = 0;
        int suiteId = 0;
        switch (args.size()) {
            case 2:
                try {
                    suiteId = Integer.parseInt(args.get(1));
                } catch (Exception e) {
                    CommandHandler.sendMessage(sender, translate(sender, "commands.group.invalid_suiteid"));
                    return;
                } // Fallthrough
            case 1:
                try {
                    groupId = Integer.parseInt(args.get(0));
                } catch (Exception e) {
                    CommandHandler.sendMessage(sender, translate(sender, "commands.group.invalid_groupid"));
                    return;
                }
                break;
            default:
                sendUsageMessage(sender);
                return;
        }

        switch (cmd) {
            case "refresh" -> {
                SceneGroupInstance groupInstance =
                        targetPlayer.getScene().getScriptManager().getGroupInstanceById(groupId);
                if (groupInstance == null) {
                    CommandHandler.sendMessage(
                            sender, translate(sender, "commands.group.group_not_found", groupId));
                    return;
                }

                if (args.size() >= 2) {
                    targetPlayer.getScene().getScriptManager().refreshGroup(groupInstance, suiteId, false);
                } else {
                    targetPlayer.getScene().getScriptManager().refreshGroup(groupInstance);
                }

                CommandHandler.sendMessage(sender, translate(sender, "commands.group.refreshed", groupId));
            }
            default -> {
                sendUsageMessage(sender);
            }
        }
    }

    /** Puts groups back to how a new player finds them: puzzles unsolved, chests closed. */
    private void reset(Player sender, Player targetPlayer, List<String> args) {
        if (args.isEmpty()) {
            sendUsageMessage(sender);
            return;
        }
        var scriptManager = targetPlayer.getScene().getScriptManager();
        for (String arg : args) {
            int groupId;
            try {
                groupId = Integer.parseInt(arg);
            } catch (NumberFormatException e) {
                CommandHandler.sendMessage(sender, translate(sender, "commands.group.invalid_groupid"));
                return;
            }
            var instance = scriptManager.getGroupInstanceById(groupId);
            if (instance == null || !scriptManager.resetGroup(instance)) {
                CommandHandler.sendMessage(
                        sender, "Group " + groupId + " is not loaded. Stand next to it and try again.");
                continue;
            }
            CommandHandler.sendMessage(sender, "Group " + groupId + " reset.");
        }
    }
}
