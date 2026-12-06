package emu.grasscutter.game;

import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Id;
import emu.grasscutter.database.DatabaseHelper;

// Ported from AstaPS (MeChen618/AstaPS, GPL-3.0), commit b93fb530
/** An IP address that is refused at login. */
@Entity(value = "banned_ips", useDiscriminator = false)
public class BannedIp {
    /** The address itself is the document id, so a ban is looked up by primary key. */
    @Id private String ip;

    private String reason;

    /** Epoch seconds. Zero means no expiration. */
    private int endTime;

    private long banTime;

    @Deprecated // Morphia only. Do not use.
    public BannedIp() {}

    public BannedIp(String ip, String reason) {
        this(ip, reason, 0);
    }

    public BannedIp(String ip, String reason, int endTime) {
        this.ip = ip;
        this.reason = reason;
        this.endTime = endTime;
        this.banTime = System.currentTimeMillis() / 1000;
    }

    /** Evaluate expiration without mutating the record; endTime 0 never expires. */
    public boolean isActiveAt(long now) {
        return endTime == 0 || endTime > now;
    }

    /** End time shown on the ban screen for a ban without one: the account ban default. */
    public static final int NO_EXPIRY_DISPLAY_TIME = 2051190000;

    /** The login refusal carries a signed int end time. */
    public int accountBanEndTime() {
        return endTime == 0 ? NO_EXPIRY_DISPLAY_TIME : endTime;
    }

    public int getEndTime() {
        return endTime;
    }

    public String getIp() {
        return this.ip;
    }

    public String getReason() {
        return this.reason;
    }

    public long getBanTime() {
        return this.banTime;
    }

    public void save() {
        DatabaseHelper.saveBannedIp(this);
    }
}
