package visual;

import java.awt.Color;
import java.awt.Font;

public class GameConfig {

    // Pencere Boyutları
    public static final int PANEL_WIDTH = 1200;
    public static final int PANEL_HEIGHT = 700;
    public static final int HUD_HEIGHT = 64;
    public static final int PLAYFIELD_TOP = HUD_HEIGHT + 16;
    public static final int PLAYFIELD_BOTTOM = PANEL_HEIGHT - 20;

    // Ekranın Sağ ve Sol Olarak İkiye Ayrılması
    public static final int MID_X = PANEL_WIDTH / 2;
    public static final int BASE_WIDTH = 68;
    public static final int WATER_PUMP_X = 95;
    public static final int FIRE_PUMP_X = PANEL_WIDTH - 95;

    // Oyun Döngüsü (60 FPS için ~16 ms)
    public static final int TIMER_DELAY_MS = 16;

    // Pompa Ayarları
    public static final int PUMP_WIDTH = 44;
    public static final int PUMP_HEIGHT = 56;
    public static final double PUMP_SPEED = 6.0;
    public static final long SPAWN_COOLDOWN_MS = 360;

    // Minik Su ve Ateş (Mob) Ayarları
    public static final int MOB_RADIUS = 11;
    public static final double MOB_SPEED = 3.2;
    public static final int MAX_MOBS_PER_TEAM = 120;

    // Kale / Üs Canları
    public static final int MAX_BASE_HP = 100;

    // Renk Paleti
    public static final Color WATER_BG_LIGHT = new Color(227, 245, 255);
    public static final Color WATER_BG_DARK = new Color(187, 228, 252);
    public static final Color WATER_PRIMARY = new Color(2, 136, 209);
    public static final Color WATER_HIGHLIGHT = new Color(129, 212, 250);

    public static final Color FIRE_BG_LIGHT = new Color(255, 243, 224);
    public static final Color FIRE_BG_DARK = new Color(255, 213, 184);
    public static final Color FIRE_PRIMARY = new Color(230, 74, 25);
    public static final Color FIRE_HIGHLIGHT = new Color(255, 183, 77);

    public static final Color HUD_BG = new Color(30, 41, 59);
    public static final Color GATE_POSITIVE = new Color(46, 125, 50);
    public static final Color GATE_NEGATIVE = new Color(198, 40, 40);
    public static final Color GATE_DIVIDE = new Color(106, 27, 154);

    // Yazı Tipleri
    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 34);
    public static final Font FONT_SUBTITLE = new Font("SansSerif", Font.BOLD, 20);
    public static final Font FONT_HUD = new Font("SansSerif", Font.BOLD, 16);
    public static final Font FONT_GATE = new Font("SansSerif", Font.BOLD, 24);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 14);

    public enum Difficulty {
        EASY("Kolay (7-8 Yaş)", 2300, false),
        MEDIUM("Orta (8-9 Yaş)", 1700, true),
        HARD("Zor (9-10 Yaş)", 1250, true);

        public final String label;
        public final long aiSpawnIntervalMs;
        public final boolean gatesMove;

        Difficulty(String label, long aiSpawnIntervalMs, boolean gatesMove) {
            this.label = label;
            this.aiSpawnIntervalMs = aiSpawnIntervalMs;
            this.gatesMove = gatesMove;
        }
    }

    public enum GameMode {
        VS_AI("1 Oyuncu (Bilgisayara Karşı)"),
        TWO_PLAYER("2 Oyuncu (Aynı Klavyede)");

        public final String label;

        GameMode(String label) {
            this.label = label;
        }
    }
}