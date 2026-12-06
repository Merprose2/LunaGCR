package emu.grasscutter.game.activity.leylinechallenge;

// Ported from AstaPS (MeChen618/AstaPS, GPL-3.0), commit abb1ac9

import emu.grasscutter.data.excels.monster.MonsterData;
import emu.grasscutter.game.entity.EntityMonster;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.game.world.Scene;
import emu.grasscutter.net.proto.SceneEntityInfoOuterClass.SceneEntityInfo;

/** Stygian Onslaught encounter boss, always shown with the top boss health bar. */
public final class StygianBossMonster extends EntityMonster {
    public StygianBossMonster(
            Scene scene, MonsterData data, Position pos, Position rot, int level) {
        super(scene, data, pos, rot, level);
    }

    @Override
    public SceneEntityInfo toProto() {
        var info = super.toProto();
        return info.toBuilder()
                .setMonster(info.getMonster().toBuilder().setIsElite(true))
                .build();
    }
}
