// Adapted from AstaPS (MeChen618/AstaPS, GPL-3.0), commit 6c69d056
package emu.grasscutter.game.quest.exec;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.world.WeatherData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class ExecModifyWeatherAreaTest {
    private static final int A = 997043;
    private static final int B = 997044;

    @AfterEach
    void cleanup() {
        GameData.getWeatherDataMap().remove(A);
        GameData.getWeatherDataMap().remove(B);
    }

    private static void register(int id, int scene) {
        GameData.getWeatherDataMap()
                .put(id, new Gson().fromJson("{\"areaID\":" + id + ",\"sceneID\":" + scene + "}", WeatherData.class));
    }

    @Test
    void parsesSingleAndSemicolonBatches() {
        register(A, 3);
        register(B, 3);
        var single = ExecModifyWeatherArea.parseEntries(String.valueOf(A), "1");
        assertEquals(1, single.size());
        assertTrue(single.get(0).enabled());
        var batch = ExecModifyWeatherArea.parseEntries(A + ";" + B, "0;1");
        assertEquals(2, batch.size());
        assertFalse(batch.get(0).enabled());
        assertTrue(batch.get(1).enabled());
    }

    @Test
    void rejectsMismatchedUnknownOrNonBinaryEntries() {
        register(A, 3);
        assertNull(ExecModifyWeatherArea.parseEntries(A + ";" + B, "1"));
        assertNull(ExecModifyWeatherArea.parseEntries(String.valueOf(B), "1")); // B not registered
        assertNull(ExecModifyWeatherArea.parseEntries(String.valueOf(A), "2"));
        assertNull(ExecModifyWeatherArea.parseEntries("x", "1"));
        assertNull(ExecModifyWeatherArea.parseEntries("", ""));
    }
}
