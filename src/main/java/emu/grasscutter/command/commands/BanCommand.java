package emu.grasscutter.command.commands;

import emu.grasscutter.command.*;
import emu.grasscutter.game.Account;
import emu.grasscutter.game.BannedIp;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.server.game.GameSession;
import java.util.List;

@Command(
        label = "ban",
        usage = {"[<time> [<reason>]]", "<IPv4> [<time> [<reason...>]]"},
        permission = "server.ban",
        targetRequirement = Command.TargetRequirement.NONE)
public final class BanCommand implements CommandHandler {

    private boolean banAccount(Player targetPlayer, int time, String reason) {
        Account account = targetPlayer.getAccount();

        if (account == null) {
            return false;
        }

        account.setBanReason(reason);
        account.setBanEndTime(time);
        account.setBanStartTime((int) (System.currentTimeMillis() / 1000));
        account.setBanned(true);
        account.save();

        GameSession session = targetPlayer.getSession();
        if (session != null) {
            session.close();
        }
        return true;
    }

    // Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit b93fb530
    /** An IP ban as typed: the address, its end time (0 = permanent) and the reason. */
    record IpBan(String ip, int endTime, String reason) {}

    /** True for a complete dotted IPv4 address (no leading zeros, octets up to 255). */
    static boolean isIpv4(String value) {
        if (value == null || !value.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) return false;
        for (String octet : value.split("\\.")) {
            if ((octet.length() > 1 && octet.startsWith("0")) || Integer.parseInt(octet) > 255) {
                return false;
            }
        }
        return true;
    }

    /**
     * Reads {@code <IPv4> [time] [reason...]}. An omitted time is a permanent ban; a given one must
     * be 0 (permanent) or a Unix time in the future.
     */
    static IpBan parseIpBan(List<String> args, long nowSeconds) {
        if (args.isEmpty() || !isIpv4(args.get(0))) {
            throw new IllegalArgumentException("Invalid IPv4 address.");
        }
        int endTime = 0;
        int offset = 1;
        if (args.size() > 1 && args.get(1).matches("[0-9]+")) {
            try {
                endTime = Integer.parseInt(args.get(1));
            } catch (NumberFormatException tooLarge) {
                throw new IllegalArgumentException("Invalid ban end time: " + args.get(1));
            }
            if (endTime != 0 && endTime <= nowSeconds) {
                throw new IllegalArgumentException(
                        "IP ban time must be 0 (permanent) or a future Unix timestamp.");
            }
            offset = 2;
        }
        String reason =
                args.size() > offset
                        ? String.join(" ", args.subList(offset, args.size()))
                        : "Reason not specified.";
        return new IpBan(args.get(0), endTime, reason);
    }

    @Override
    public void execute(Player sender, Player targetPlayer, List<String> args) {
        if (!args.isEmpty() && isIpv4(args.get(0))) {
            IpBan ban;
            try {
                ban = parseIpBan(args, System.currentTimeMillis() / 1000);
            } catch (IllegalArgumentException invalid) {
                CommandHandler.sendMessage(sender, invalid.getMessage());
                return;
            }
            new BannedIp(ban.ip(), ban.reason(), ban.endTime()).save();
            CommandHandler.sendMessage(
                    sender,
                    "Banned IP "
                            + ban.ip()
                            + (ban.endTime() == 0 ? " permanently." : " until " + ban.endTime() + ".")
                            + " Reason: "
                            + ban.reason());
            return;
        }

        if (targetPlayer == null) {
            this.sendUsageMessage(sender);
            CommandHandler.sendTranslatedMessage(sender, "commands.execution.need_target");
            return;
        }

        int time = 2051190000;
        String reason = "Reason not specified.";

        switch (args.size()) {
            case 2:
                reason = args.get(1); // Fall-through
            case 1:
                try {
                    time = Integer.parseInt(args.get(0));
                } catch (NumberFormatException ignored) {
                    CommandHandler.sendTranslatedMessage(sender, "commands.ban.invalid_time");
                    return;
                } // Fall-through, unimportant
            default:
                break;
        }

        if (banAccount(targetPlayer, time, reason)) {
            CommandHandler.sendTranslatedMessage(sender, "commands.ban.success");
        } else {
            CommandHandler.sendTranslatedMessage(sender, "commands.ban.failure");
        }
    }
}
