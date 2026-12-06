package emu.grasscutter.server.packet.send;

import com.google.protobuf.CodedInputStream;
import com.google.protobuf.CodedOutputStream;
import com.google.protobuf.WireFormat;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit ab8b7327
/**
 * Field numbers of the push tips (tutorial codex) messages as the 7.0 client reads and writes
 * them. There are no generated classes for these, so the messages are encoded by hand, the same way
 * as {@link PacketActivityScheduleInfoNotify}.
 */
public final class PushTipsWire {
    private PushTipsWire() {}

    // PushTipsAllDataNotify / PushTipsChangeNotify: repeated PushTipsData.
    public static final int ALL_DATA_LIST = 9;
    public static final int CHANGE_LIST = 4;

    // PushTipsData. Not confirmed against the client: taken from the generated message.
    public static final int DATA_STATE = 3;
    public static final int DATA_PUSH_TIPS_ID = 8;

    // PushTipsReadFinishReq (CmdId 23277) / Rsp (5659).
    public static final int READ_FINISH_REQ_ID = 7;
    public static final int READ_FINISH_RSP_ID = 5;
    public static final int READ_FINISH_RSP_RETCODE = 13;

    // GetPushTipsRewardReq (29846) / Rsp (23504).
    public static final int REWARD_REQ_LIST = 2;
    public static final int REWARD_RSP_LIST = 7;
    public static final int REWARD_RSP_RETCODE = 11;

    // SetCodexPushtipsReadReq (1418) / Rsp (8399). The Rsp ids are inferred from the Req.
    public static final int CODEX_READ_REQ_CODEX_ID = 8;
    public static final int CODEX_READ_REQ_TYPE_ID = 11;
    public static final int CODEX_READ_RSP_CODEX_ID = 4;
    public static final int CODEX_READ_RSP_TYPE_ID = 11;
    public static final int CODEX_READ_RSP_RETCODE = 12;

    // ReadPrivateChatReq (4231) / Rsp (25913).
    public static final int PRIVATE_CHAT_REQ_TARGET_UID = 1;
    public static final int PRIVATE_CHAT_RSP_RETCODE = 3;

    /** One PushTipsData entry. */
    public static byte[] tipData(int tipId, int state) {
        return write(
                out -> {
                    out.writeUInt32(DATA_STATE, state);
                    out.writeUInt32(DATA_PUSH_TIPS_ID, tipId);
                });
    }

    /** A message that holds the given entries as a repeated field. */
    public static byte[] tipList(int field, java.util.Map<Integer, Integer> states) {
        return write(
                out -> {
                    for (var e : states.entrySet()) {
                        out.writeByteArray(field, tipData(e.getKey(), e.getValue()));
                    }
                });
    }

    /** A message of plain varint fields, given as field, value pairs; zero values are omitted. */
    public static byte[] varints(int... fieldValuePairs) {
        return write(
                out -> {
                    for (int i = 0; i < fieldValuePairs.length; i += 2) {
                        if (fieldValuePairs[i + 1] != 0) {
                            out.writeInt32(fieldValuePairs[i], fieldValuePairs[i + 1]);
                        }
                    }
                });
    }

    /** Repeated uint32 field, one element per tag (readable whether or not the client packs). */
    public static byte[] ids(int field, int retcodeField, int retcode, List<Integer> ids) {
        return write(
                out -> {
                    for (int id : ids) out.writeUInt32(field, id);
                    if (retcode != 0) out.writeInt32(retcodeField, retcode);
                });
    }

    /** The first varint with this field number, or 0. Wrong wire types are skipped. */
    public static int readVarint(byte[] payload, int field) {
        try {
            var in = CodedInputStream.newInstance(payload);
            while (!in.isAtEnd()) {
                int tag = in.readTag();
                if (tag == 0) break;
                if (WireFormat.getTagFieldNumber(tag) == field
                        && WireFormat.getTagWireType(tag) == WireFormat.WIRETYPE_VARINT) {
                    return in.readInt32();
                }
                if (!in.skipField(tag)) break;
            }
        } catch (IOException e) {
            // Malformed payload: treated as absent.
        }
        return 0;
    }

    /** Every uint32 of a repeated field, packed or not. */
    public static List<Integer> readIds(byte[] payload, int field) {
        var result = new ArrayList<Integer>();
        try {
            var in = CodedInputStream.newInstance(payload);
            while (!in.isAtEnd()) {
                int tag = in.readTag();
                if (tag == 0) break;
                if (WireFormat.getTagFieldNumber(tag) == field) {
                    int type = WireFormat.getTagWireType(tag);
                    if (type == WireFormat.WIRETYPE_VARINT) {
                        result.add(in.readUInt32());
                        continue;
                    }
                    if (type == WireFormat.WIRETYPE_LENGTH_DELIMITED) {
                        int limit = in.pushLimit(in.readRawVarint32());
                        while (in.getBytesUntilLimit() > 0) result.add(in.readUInt32());
                        in.popLimit(limit);
                        continue;
                    }
                }
                if (!in.skipField(tag)) break;
            }
        } catch (IOException e) {
            // Malformed payload: what was read so far is returned.
        }
        return result;
    }

    interface Body {
        void write(CodedOutputStream out) throws IOException;
    }

    static byte[] write(Body body) {
        try {
            var bytes = new ByteArrayOutputStream();
            var out = CodedOutputStream.newInstance(bytes);
            body.write(out);
            out.flush();
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
