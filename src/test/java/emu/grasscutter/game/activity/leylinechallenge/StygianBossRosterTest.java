package emu.grasscutter.game.activity.leylinechallenge;

// Ported from AstaPS (MeChen618/AstaPS, GPL-3.0), commit abb1ac9

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class StygianBossRosterTest {
    @Test
    void resolvesBossesByIconAndTier() {
        assertEquals(25139002, StygianBossRoster.monster(1, "UI_MonsterIcon_Karzelek_Tsereteli_01"));
        assertEquals(25139002, StygianBossRoster.monster(3, "UI_MonsterIcon_Karzelek_Tsereteli_01"));
        assertEquals(25139005, StygianBossRoster.monster(6, "UI_MonsterIcon_Karzelek_Tsereteli_01"));
        assertEquals(24090502, StygianBossRoster.monster(4, "UI_MonsterIcon_DragonCollar"));
        assertEquals(25135207, StygianBossRoster.monster(6, "UI_MonsterIcon_Snegurochka_Contessa_02"));
        assertEquals(0, StygianBossRoster.monster(2, "UI_MonsterIcon_Chimera_Manticore"));
        assertThrows(IllegalArgumentException.class, () -> StygianBossRoster.monster(7, "x"));
    }
}
