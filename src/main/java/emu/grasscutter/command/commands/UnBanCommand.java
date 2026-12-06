package emu.grasscutter.command.commands;

import emu.grasscutter.command.*;
import emu.grasscutter.database.DatabaseHelper;
import emu.grasscutter.game.Account;
import emu.grasscutter.game.player.Player;
import java.util.List;

@Command(
        label = "unban",
        usage = {"", "<IPv4>"},
        permission = "server.ban",
        targetRequirement = Command.TargetRequirement.NONE)
public final class UnBanCommand implements CommandHandler {

    private boolean unBanAccount(Player targetPlayer) {
        Account account = targetPlayer.getAccount();

        if (account == null) {
            return false;
        }

        account.setBanReason(null);
        account.setBanEndTime(0);
        account.setBanStartTime(0);
        account.setBanned(false);
        account.save();

        return true;
    }

    @Override
    public void execute(Player sender, Player targetPlayer, List<String> args) {
        // Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit b93fb530
        if (!args.isEmpty() && BanCommand.isIpv4(args.get(0))) {
            String ip = args.get(0);
            CommandHandler.sendMessage(
                    sender,
                    DatabaseHelper.removeBannedIp(ip)
                            ? "Unbanned IP " + ip + "."
                            : "IP " + ip + " is not banned.");
            return;
        }

        if (targetPlayer == null) {
            this.sendUsageMessage(sender);
            CommandHandler.sendTranslatedMessage(sender, "commands.execution.need_target");
            return;
        }

        if (unBanAccount(targetPlayer)) {
            CommandHandler.sendTranslatedMessage(sender, "commands.unban.success");
        } else {
            CommandHandler.sendTranslatedMessage(sender, "commands.unban.failure");
        }
    }
}
