package emu.grasscutter.game.ability.actions;

import com.google.protobuf.ByteString;
import emu.grasscutter.Grasscutter;
import emu.grasscutter.data.binout.AbilityModifier.AbilityModifierAction;
import emu.grasscutter.game.ability.Ability;
import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.world.Position;
import java.util.Map;

// Ported from AstaPS (MeChen618/AstaPS, GPL-3.0), commit 0a5d9e90
/**
 * Writes an ability's global position. A summon's born block reads these back by name. Only
 * ConfigBornBySelf is resolved; other born types are skipped rather than guessed at.
 */
@AbilityAction(AbilityModifierAction.Type.SetGlobalPos)
public final class ActionSetGlobalPos extends AbilityActionHandler {
    @Override
    public boolean execute(
            Ability ability, AbilityModifierAction action, ByteString abilityData, GameEntity target) {
        if (target == null || target.getScene() == null || action.key == null) return true;
        Map<String, Object> born = action.born;
        if (born == null) return true;
        if (!"ConfigBornBySelf".equals(String.valueOf(born.get("$type")))) {
            Grasscutter.getLogger()
                    .debug("[SetGlobalPos] unsupported born {} for key {}", born.get("$type"), action.key);
            return true;
        }
        Position pos = new Position(target.getPosition());
        applyOffset(pos, born.get("offset"), Boolean.TRUE.equals(born.get("onGround")));
        target.getGlobalAbilityPositions().put(action.key, pos);
        return true;
    }

    /** With onGround the vertical component of the offset is lateral, so split points do not bury. */
    @SuppressWarnings("unchecked")
    private static void applyOffset(Position pos, Object offset, boolean onGround) {
        if (!(offset instanceof Map)) return;
        Map<String, Object> off = (Map<String, Object>) offset;
        float dy = asFloat(off.get("y"));
        pos.setX(pos.getX() + asFloat(off.get("x")));
        pos.setZ(pos.getZ() + asFloat(off.get("z")));
        if (onGround) pos.setX(pos.getX() + dy);
        else pos.setY(pos.getY() + dy);
    }

    private static float asFloat(Object value) {
        return value instanceof Number number ? number.floatValue() : 0f;
    }
}
