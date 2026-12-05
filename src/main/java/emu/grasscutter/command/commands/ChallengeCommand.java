package emu.grasscutter.command.commands;

import emu.grasscutter.command.*;
import emu.grasscutter.game.player.Player;
import java.util.List;

@Command(
        label = "challenge",
        usage = {"stop", "status"},
        permission = "server.challenge",
        permissionTargeted = "server.challenge.others")
public final class ChallengeCommand implements CommandHandler {

    @Override
    public void execute(Player sender, Player targetPlayer, List<String> args) {
        var scene = targetPlayer.getScene();
        var action = args.isEmpty() ? "status" : args.get(0).toLowerCase();
        var challenge = scene.getChallenge();
        switch (action) {
            case "status" -> CommandHandler.sendMessage(
                    sender,
                    challenge == null || !challenge.inProgress()
                            ? "No challenge is running in this scene."
                            : "Challenge " + challenge.getChallengeId() + " of group "
                                    + (challenge.getGroup() == null ? 0 : challenge.getGroup().id)
                                    + " is running.");
            case "stop" -> CommandHandler.sendMessage(
                    sender,
                    scene.stopChallenge()
                            ? "Stopped the running challenge."
                            : "No challenge was running; cleared any leftover.");
            default -> sendUsageMessage(sender);
        }
    }
}
