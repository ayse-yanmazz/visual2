package visual;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class GamePanel extends JPanel {

    private enum State {
        MENU, PLAYING, PAUSED, GAME_OVER
    }

    private State gameState = State.MENU;
    private GameConfig.GameMode gameMode = GameConfig.GameMode.VS_AI;
    private GameConfig.Difficulty difficulty = GameConfig.Difficulty.EASY;

    private final Timer gameTimer;
    private final Random random = new Random();
    private final Set<Integer> pressedKeys = new HashSet<>();

    private Pump waterPump;
    private Pump firePump;

    private final List<Mob> mobs = new ArrayList<>();
    private final List<Gate> gates = new ArrayList<>();
    private final List<Obstacle> obstacles = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();

    private double waterBaseHp;
    private double fireBaseHp;
    private int waterScore;
    private int fireScore;
    private int extinguishedCount;
    private int mathComboCount;
    private String winnerText = "";

    private static final int KILLS_FOR_ULTIMATE = 50;
    private int waterKills = 0;
    private int fireKills = 0;
    private boolean waterUltReady = false;
    private boolean fireUltReady = false;

    private long lastAiSpawnMs = 0;
    private double aiTargetY = 350;
    private long lastGateRefreshMs = 0;
    private static final long GATE_REFRESH_MS = 10000;

    private long lastObstacleCycleMs = 0;
    private boolean obstaclesActive = false;
    private static final long OBSTACLE_INTERVAL_MS = 12000;
    private static final long OBSTACLE_DURATION_MS = 6000;

    public GamePanel() {
        setPreferredSize(new Dimension(GameConfig.PANEL_WIDTH, GameConfig.PANEL_HEIGHT));
        setFocusable(true);
        setDoubleBuffered(true);

        initGameObjects();
        setupKeyListener();

        gameTimer = new Timer(GameConfig.TIMER_DELAY_MS, e -> {
            if (gameState == State.PLAYING) {
                updateGame();
            }
            repaint();
        });
        gameTimer.start();
    }

    private void initGameObjects() {
        double centerY = (GameConfig.PLAYFIELD_TOP + GameConfig.PLAYFIELD_BOTTOM) / 2.0;
        waterPump = new Pump(Mob.Team.WATER, GameConfig.WATER_PUMP_X, centerY);
        firePump = new Pump(Mob.Team.FIRE, GameConfig.FIRE_PUMP_X, centerY);

        mobs.clear();
        obstacles.clear();
        particles.clear();
        floatingTexts.clear();

        waterBaseHp = GameConfig.MAX_BASE_HP;
        fireBaseHp = GameConfig.MAX_BASE_HP;
        waterScore = 0;
        fireScore = 0;
        extinguishedCount = 0;
        mathComboCount = 0;
        winnerText = "";

        waterKills = 0;
        fireKills = 0;
        waterUltReady = false;
        fireUltReady = false;

        obstaclesActive = false;
        spawnGates();
        lastAiSpawnMs = System.currentTimeMillis();
        lastGateRefreshMs = System.currentTimeMillis();
        lastObstacleCycleMs = System.currentTimeMillis();
    }

    private void spawnGates() {
        gates.clear();
        int areaHeight = GameConfig.PLAYFIELD_BOTTOM - GameConfig.PLAYFIELD_TOP;
        int gateCount = 3;
        int gateHeight = 96;
        int gateWidth = 54;

        double gapY = (areaHeight - (gateCount * gateHeight)) / (double) (gateCount + 1);
        double centerX = GameConfig.MID_X - (gateWidth / 2.0);
        double baseSpeed = difficulty.gatesMove ? 1.15 : 0.0;

        for (int i = 0; i < gateCount; i++) {
            double gy = GameConfig.PLAYFIELD_TOP + gapY + i * (gateHeight + gapY);
            double dir = (i % 2 == 0) ? 1.0 : -1.0;
            double vy = baseSpeed * dir;

            gates.add(createRandomGate(centerX, gy, vy));
        }
    }

    private void spawnTemporaryObstacles() {
        obstacles.clear();
        int minY = GameConfig.PLAYFIELD_TOP + 30;
        int maxY = GameConfig.PLAYFIELD_BOTTOM - 140;

        double waterObsX = GameConfig.WATER_PUMP_X + 160 + random.nextInt(140);
        double waterObsY = minY + random.nextInt(Math.max(1, maxY - minY));
        obstacles.add(new Obstacle(waterObsX, waterObsY, true));

        double fireObsX = GameConfig.FIRE_PUMP_X - 186 - random.nextInt(140);
        double fireObsY = minY + random.nextInt(Math.max(1, maxY - minY));
        obstacles.add(new Obstacle(fireObsX, fireObsY, false));

        if (difficulty != GameConfig.Difficulty.EASY) {
            double secondWaterY = (waterObsY > (minY + maxY) / 2.0) ? minY + 15 : maxY - 15;
            double secondFireY = (fireObsY > (minY + maxY) / 2.0) ? minY + 15 : maxY - 15;
            obstacles.add(new Obstacle(waterObsX + 95, secondWaterY, true));
            obstacles.add(new Obstacle(fireObsX - 95, secondFireY, false));
        }
    }

    private Gate createRandomGate(double x, double y, double vy) {
        int roll = random.nextInt(100);
        GateOperation op;
        int val;

        if (difficulty == GameConfig.Difficulty.EASY) {
            if (roll < 42) {
                op = GateOperation.MULTIPLY;
                val = (random.nextInt(3) == 0) ? 3 : 2;
            } else if (roll < 75) {
                op = GateOperation.ADD;
                val = 2 + random.nextInt(2);
            } else {
                op = GateOperation.SUBTRACT;
                val = 3 + random.nextInt(3);
            }
        } else if (difficulty == GameConfig.Difficulty.MEDIUM) {
            if (roll < 38) {
                op = GateOperation.MULTIPLY;
                val = (random.nextInt(3) == 0) ? 4 : 3;
            } else if (roll < 62) {
                op = GateOperation.ADD;
                val = 2 + random.nextInt(3);
            } else if (roll < 80) {
                op = GateOperation.SUBTRACT;
                val = 5 + random.nextInt(4);
            } else {
                op = GateOperation.DIVIDE;
                val = (random.nextInt(3) == 0) ? 3 : 2;
            }
        } else {
            if (roll < 36) {
                op = GateOperation.MULTIPLY;
                val = (random.nextInt(2) == 0) ? 3 : 4;
            } else if (roll < 58) {
                op = GateOperation.ADD;
                val = 3 + random.nextInt(2);
            } else if (roll < 78) {
                op = GateOperation.SUBTRACT;
                val = 7 + random.nextInt(4);
            } else {
                op = GateOperation.DIVIDE;
                val = (random.nextInt(2) == 0) ? 2 : 3;
            }
        }

        return new Gate(x, y, op, val, vy);
    }

    private void setupKeyListener() {
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                pressedKeys.add(code);

                if (code == KeyEvent.VK_F11) {
                    java.awt.Window win = SwingUtilities.getWindowAncestor(GamePanel.this);
                    if (win instanceof JFrame) {
                        JFrame frame = (JFrame) win;
                        if ((frame.getExtendedState() & JFrame.MAXIMIZED_BOTH) == JFrame.MAXIMIZED_BOTH) {
                            frame.setExtendedState(JFrame.NORMAL);
                        } else {
                            frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
                        }
                    }
                } else if (code == KeyEvent.VK_P) {
                    togglePause();
                } else if (code == KeyEvent.VK_R) {
                    startNewGame();
                } else if (code == KeyEvent.VK_ENTER && gameState == State.MENU) {
                    startNewGame();
                } else if (gameState == State.PLAYING) {
                    if (code == KeyEvent.VK_M && waterUltReady) {
                        activateUltimate(Mob.Team.WATER);
                    }
                    if (code == KeyEvent.VK_Q && gameMode == GameConfig.GameMode.TWO_PLAYER && fireUltReady) {
                        activateUltimate(Mob.Team.FIRE);
                    }
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                pressedKeys.remove(e.getKeyCode());
            }
        });
    }

    private void activateUltimate(Mob.Team team) {
        if (team == Mob.Team.WATER) {
            waterUltReady = false;
            waterKills = 0;
            double startX = waterPump.getSpawnX();
            double centerY = waterPump.getY();

            for (int i = 0; i < 15; i++) {
                double rowOffset = (i - 7.0) * 14;
                double arcX = -Math.abs(i - 7.0) * 4.5;
                double spawnY = Math.max(GameConfig.PLAYFIELD_TOP + 16,
                        Math.min(GameConfig.PLAYFIELD_BOTTOM - 16, centerY + rowOffset));
                double vy = (i - 7.0) * 0.08;
                int dmg = (i % 3 == 0) ? 2 : 1;
                mobs.add(new Mob(Mob.Team.WATER, startX + arcX, spawnY, GameConfig.MOB_SPEED * 1.15, vy, dmg));
            }
            spawnBurst(startX + 15, centerY, GameConfig.WATER_HIGHLIGHT, 20);
            floatingTexts.add(new FloatingText(startX, centerY - 25, "TSUNAMİ ULTİSİ!", GameConfig.WATER_PRIMARY));
            SoundManager.playVictory();
        } else {
            fireUltReady = false;
            fireKills = 0;
            double startX = firePump.getSpawnX();
            double centerY = firePump.getY();

            for (int i = 0; i < 15; i++) {
                double rowOffset = (i - 7.0) * 14;
                double arcX = Math.abs(i - 7.0) * 4.5;
                double spawnY = Math.max(GameConfig.PLAYFIELD_TOP + 16,
                        Math.min(GameConfig.PLAYFIELD_BOTTOM - 16, centerY + rowOffset));
                double vy = (i - 7.0) * 0.08;
                int dmg = (i % 3 == 0) ? 2 : 1;
                mobs.add(new Mob(Mob.Team.FIRE, startX + arcX, spawnY, -GameConfig.MOB_SPEED * 1.15, vy, dmg));
            }
            spawnBurst(startX - 15, centerY, GameConfig.FIRE_HIGHLIGHT, 20);
            floatingTexts.add(new FloatingText(startX - 120, centerY - 25, "ALEV FIRTINASI ULTİSİ!", GameConfig.FIRE_PRIMARY));
            SoundManager.playVictory();
        }
    }

    public void startNewGame() {
        initGameObjects();
        gameState = State.PLAYING;
        requestFocusInWindow();
    }

    public void togglePause() {
        if (gameState == State.PLAYING) {
            gameState = State.PAUSED;
        } else if (gameState == State.PAUSED) {
            gameState = State.PLAYING;
        }
        requestFocusInWindow();
    }

    public void setGameMode(GameConfig.GameMode mode) {
        this.gameMode = mode;
        requestFocusInWindow();
    }

    public void setDifficulty(GameConfig.Difficulty difficulty) {
        this.difficulty = difficulty;
        spawnGates();
        requestFocusInWindow();
    }

    public void showHowToPlay() {
        boolean wasPlaying = (gameState == State.PLAYING);
        if (wasPlaying) gameState = State.PAUSED;

        String msg = "SU vs ATEŞ: MATEMATİK SAVAŞI\n\n"
                + "• SU POMPASI (Sol): Yukarı / Aşağı Ok + SPACE (Ulti: M)\n"
                + "• ATEŞ POMPASI (Sağ): W / S + E (Ulti: Q)\n"
                + "• GÜÇ ÇARPIŞMASI: 5'lik damla ile 3'lük ateş çarpışırsa 3'lük yok olur, 5'lik damlanın gücü 5 - 3 = 2'ye düşer!\n\n"
                + "• MATEMATİK LEVHALARI (10 Saniyede Bir Yenilenir):\n"
                + "  ×2, ×3, ×4 : 1'lik damlayı sayıca çoğaltır; 2'lik damlayı tek parça halinde katlar (2 × 3 = 6 hasar)!\n"
                + "  +2, +3, +4 : 1'lik damla girdiğinde toplam sayıyı 1 + N yapar (1 + 3 = 4); 2'lik damlada hasara eklenir (2 + 3 = 5)!\n"
                + "  ÷2, ÷3     : Sayıyı böler ve kalanların hasarını kesirli olarak böler (2'lik damla ÷3'te 2/3 hasar)!\n"
                + "  -5, -8     : Önüne çıkan birimleri eksiltir.\n\n"
                + "• ENGELLER: Bölgelerde arada bir geçici kaya/buz engelleri çıkar!\n"
                + "• SAHA KURALI: Rakip alana geçen birimlerin hızı yarıya düşer.";

        JOptionPane.showMessageDialog(this, msg, "Nasıl Oynanır?", JOptionPane.INFORMATION_MESSAGE);

        if (wasPlaying) gameState = State.PLAYING;
        requestFocusInWindow();
    }

    private void updateGame() {
        long now = System.currentTimeMillis();

        handlePlayerInput(now);
        if (gameMode == GameConfig.GameMode.VS_AI) {
            updateFireAI(now);
        }

        for (Gate gate : gates) {
            gate.update(difficulty.gatesMove);
        }
        if (now - lastGateRefreshMs >= GATE_REFRESH_MS) {
            spawnGates();
            lastGateRefreshMs = now;
            floatingTexts.add(new FloatingText(GameConfig.MID_X - 65, GameConfig.PLAYFIELD_TOP + 28,
                    "Yeni Levhalar!", new Color(30, 41, 59)));
        }

        if (!obstaclesActive && (now - lastObstacleCycleMs >= OBSTACLE_INTERVAL_MS)) {
            spawnTemporaryObstacles();
            obstaclesActive = true;
            lastObstacleCycleMs = now;
            floatingTexts.add(new FloatingText(GameConfig.MID_X - 75, GameConfig.PLAYFIELD_BOTTOM - 28,
                    "Engeller Çıktı!", new Color(71, 85, 105)));
        } else if (obstaclesActive && (now - lastObstacleCycleMs >= OBSTACLE_DURATION_MS)) {
            obstacles.clear();
            obstaclesActive = false;
            lastObstacleCycleMs = now;
        }

        List<Mob> newlySpawned = new ArrayList<>();
        for (Mob mob : mobs) {
            if (!mob.isAlive()) continue;
            mob.applyCrowdSeparation(mobs);
            mob.update();

            for (Obstacle obs : obstacles) {
                obs.resolveCollision(mob);
            }

            checkGateCollisions(mob, newlySpawned, now);
            checkBaseCollisions(mob);
        }
        mobs.addAll(newlySpawned);

        for (int i = 0; i < gates.size(); i++) {
            if (gates.get(i).isExhausted()) {
                Gate old = gates.get(i);
                double vy = difficulty.gatesMove ? ((random.nextBoolean() ? 1 : -1) * 1.15) : 0.0;
                floatingTexts.add(new FloatingText(old.getX(), old.getY(), "Levha Bitti!", GameConfig.GATE_NEGATIVE));
                gates.set(i, createRandomGate(old.getX(), old.getY(), vy));
            }
        }

        handleMobVsMobCollisions();

        mobs.removeIf(m -> !m.isAlive());
        updateEffects();

        if (waterBaseHp <= 0.001 || fireBaseHp <= 0.001) {
            waterBaseHp = Math.max(0, waterBaseHp);
            fireBaseHp = Math.max(0, fireBaseHp);
            gameState = State.GAME_OVER;
            if (fireBaseHp <= 0.001 && waterBaseHp <= 0.001) {
                winnerText = "BERABERE!";
            } else if (fireBaseHp <= 0.001) {
                winnerText = "SU TAKIMI KAZANDI!";
            } else {
                winnerText = "ATEŞ TAKIMI KAZANDI!";
            }
            SoundManager.playVictory();
        }
    }

    private void handlePlayerInput(long now) {
        if (pressedKeys.contains(KeyEvent.VK_UP)) {
            waterPump.moveUp();
        }
        if (pressedKeys.contains(KeyEvent.VK_DOWN)) {
            waterPump.moveDown();
        }
        if (pressedKeys.contains(KeyEvent.VK_SPACE) && waterPump.canSpawn(now)) {
            spawnMobFromPump(Mob.Team.WATER, waterPump, now);
            SoundManager.playWaterSpawn();
        }

        if (pressedKeys.contains(KeyEvent.VK_W)) {
            firePump.moveUp();
        }
        if (pressedKeys.contains(KeyEvent.VK_S)) {
            firePump.moveDown();
        }
        if (gameMode == GameConfig.GameMode.TWO_PLAYER
                && (pressedKeys.contains(KeyEvent.VK_E) || pressedKeys.contains(KeyEvent.VK_F))
                && firePump.canSpawn(now)) {
            spawnMobFromPump(Mob.Team.FIRE, firePump, now);
            SoundManager.playFireSpawn();
        }
    }

    private void updateFireAI(long now) {
        if (fireUltReady) {
            activateUltimate(Mob.Team.FIRE);
            return;
        }

        if (now - lastAiSpawnMs >= difficulty.aiSpawnIntervalMs) {
            List<Gate> positiveGates = new ArrayList<>();
            for (Gate g : gates) {
                if (g.isPositive()) positiveGates.add(g);
            }
            if (!positiveGates.isEmpty()) {
                Gate target = positiveGates.get(random.nextInt(positiveGates.size()));
                aiTargetY = target.getY() + target.getHeight() / 2.0;
            } else {
                aiTargetY = GameConfig.PLAYFIELD_TOP + 60
                        + random.nextInt(GameConfig.PLAYFIELD_BOTTOM - GameConfig.PLAYFIELD_TOP - 120);
            }

            if (firePump.canSpawn(now)) {
                spawnMobFromPump(Mob.Team.FIRE, firePump, now);
                lastAiSpawnMs = now;
            }
        }

        if (!pressedKeys.contains(KeyEvent.VK_W) && !pressedKeys.contains(KeyEvent.VK_S)) {
            if (firePump.getY() < aiTargetY - 6) {
                firePump.moveDown();
            } else if (firePump.getY() > aiTargetY + 6) {
                firePump.moveUp();
            }
        }
    }

    private void spawnMobFromPump(Mob.Team team, Pump pump, long now) {
        if (countMobs(team) >= GameConfig.MAX_MOBS_PER_TEAM) return;
        int dmg = pump.getNextMobDamage();
        pump.markSpawned(now);

        double vx = (team == Mob.Team.WATER) ? GameConfig.MOB_SPEED : -GameConfig.MOB_SPEED;
        double vy = (random.nextDouble() - 0.5) * 0.4;
        mobs.add(new Mob(team, pump.getSpawnX(), pump.getY(), vx, vy, dmg));
    }

    private void checkGateCollisions(Mob mob, List<Mob> newlySpawned, long now) {
        for (Gate gate : gates) {
            if (mob.hasPassedGate(gate.getId())) continue;
            if (!gate.intersects(mob)) continue;

            mob.markGatePassed(gate.getId());
            GateOperation op = gate.getOperation();
            int val = gate.getValue();

            if (op == GateOperation.MULTIPLY) {
                if (mob.getDamageValue() > 1.0) {
                    mob.multiplyDamageBy(val);
                    if (mob.getTeam() == Mob.Team.WATER) {
                        mathComboCount++;
                        waterScore += (int) Math.round(10 * mob.getDamageValue());
                    } else {
                        fireScore += (int) Math.round(10 * mob.getDamageValue());
                    }
                    floatingTexts.add(new FloatingText(gate.getX(), gate.getY() - 8,
                            op.format(val) + " (" + mob.getDamageLabel() + "x)!", GameConfig.GATE_POSITIVE));
                    SoundManager.playGateBonus();
                } else {
                    int currentTeamCount = countMobs(mob.getTeam()) + newlySpawned.size();
                    int copiesToCreate = Math.min(val - 1, Math.max(0, GameConfig.MAX_MOBS_PER_TEAM - currentTeamCount));
                    for (int i = 0; i < copiesToCreate; i++) {
                        double spreadX = (mob.getTeam() == Mob.Team.WATER ? 1 : -1) * (6 + i * 6);
                        double offsetY = (i - copiesToCreate / 2.0) * 12 + (random.nextDouble() - 0.5) * 6;
                        double offsetVy = (random.nextDouble() - 0.5) * 0.8;
                        Mob clone = new Mob(mob.getTeam(), mob.getX() + spreadX, mob.getY() + offsetY,
                                mob.getVx(), offsetVy, mob.getDamageNum(), mob.getDamageDen());
                        clone.copyPassedGatesFrom(mob);
                        newlySpawned.add(clone);
                    }
                    if (mob.getTeam() == Mob.Team.WATER) {
                        mathComboCount++;
                        waterScore += 10 * val;
                    } else {
                        fireScore += 10 * val;
                    }
                    floatingTexts.add(new FloatingText(gate.getX(), gate.getY() - 8,
                            op.format(val) + "!", GameConfig.GATE_POSITIVE));
                    SoundManager.playGateBonus();
                }

            } else if (op == GateOperation.ADD) {
                if (mob.getDamageValue() > 1.0) {
                    mob.addDamage(val);
                    if (mob.getTeam() == Mob.Team.WATER) {
                        mathComboCount++;
                        waterScore += 8 * val;
                    } else {
                        fireScore += 8 * val;
                    }
                    floatingTexts.add(new FloatingText(gate.getX(), gate.getY() - 8,
                            "+" + val + " (" + mob.getDamageLabel() + "x)!", GameConfig.GATE_POSITIVE));
                    SoundManager.playGateBonus();
                } else if (gate.canTriggerAdd(mob.getTeam(), now)) {
                    int currentTeamCount = countMobs(mob.getTeam()) + newlySpawned.size();
                    int toAdd = Math.min(val, Math.max(0, GameConfig.MAX_MOBS_PER_TEAM - currentTeamCount));
                    double dir = (mob.getTeam() == Mob.Team.WATER) ? 1.0 : -1.0;

                    for (int i = 0; i < toAdd; i++) {
                        double spawnX = mob.getX() + dir * (10 + i * 8);
                        double offsetY = (i - (toAdd - 1) / 2.0) * 13;
                        Mob extra = new Mob(mob.getTeam(), spawnX, mob.getY() + offsetY,
                                mob.getVx(), (random.nextDouble() - 0.5) * 0.5, 1);
                        extra.copyPassedGatesFrom(mob);
                        newlySpawned.add(extra);
                    }
                    if (mob.getTeam() == Mob.Team.WATER) {
                        mathComboCount++;
                        waterScore += 5 * val;
                    } else {
                        fireScore += 5 * val;
                    }
                    floatingTexts.add(new FloatingText(gate.getX(), gate.getY() - 8,
                            "1+" + val + "=" + (1 + toAdd) + "!", GameConfig.GATE_POSITIVE));
                    SoundManager.playGateBonus();
                }

            } else if (op == GateOperation.SUBTRACT) {
                if (gate.consumeSubtract()) {
                    mob.kill();
                    spawnBurst(mob.getX(), mob.getY(), GameConfig.GATE_NEGATIVE, 5);
                    floatingTexts.add(new FloatingText(mob.getX(), mob.getY() - 6,
                            "-1", GameConfig.GATE_NEGATIVE));
                    SoundManager.playGatePenalty();
                }

            } else if (op == GateOperation.DIVIDE) {
                if (!gate.shouldSurviveDivide(mob.getTeam())) {
                    mob.kill();
                    spawnBurst(mob.getX(), mob.getY(), GameConfig.GATE_DIVIDE, 4);
                    floatingTexts.add(new FloatingText(mob.getX(), mob.getY() - 6,
                            "÷" + val, GameConfig.GATE_DIVIDE));
                    SoundManager.playGatePenalty();
                } else {
                    mob.divideDamageBy(val);
                    floatingTexts.add(new FloatingText(mob.getX(), mob.getY() - 8,
                            "HASAR " + mob.getDamageLabel(), GameConfig.GATE_DIVIDE));
                    SoundManager.playGatePenalty();
                }
            }
        }
    }

    private void checkBaseCollisions(Mob mob) {
        if (!mob.isAlive()) return;

        double dmg = mob.getDamageValue();
        String dmgLabel = mob.getDamageLabel();

        if (mob.getTeam() == Mob.Team.WATER && mob.getX() >= GameConfig.PANEL_WIDTH - GameConfig.BASE_WIDTH) {
            mob.kill();
            fireBaseHp = Math.max(0.0, fireBaseHp - dmg);
            waterScore += (int) Math.round(15 * dmg);
            spawnBurst(mob.getX(), mob.getY(), GameConfig.WATER_HIGHLIGHT, 8);
            floatingTexts.add(new FloatingText(mob.getX() - 55, mob.getY(), "-" + dmgLabel + " HP", GameConfig.WATER_PRIMARY));
        } else if (mob.getTeam() == Mob.Team.FIRE && mob.getX() <= GameConfig.BASE_WIDTH) {
            mob.kill();
            waterBaseHp = Math.max(0.0, waterBaseHp - dmg);
            fireScore += (int) Math.round(15 * dmg);
            spawnBurst(mob.getX(), mob.getY(), GameConfig.FIRE_HIGHLIGHT, 8);
            floatingTexts.add(new FloatingText(mob.getX() + 10, mob.getY(), "-" + dmgLabel + " HP", GameConfig.FIRE_PRIMARY));
        }
    }

    private void handleMobVsMobCollisions() {
        for (int i = 0; i < mobs.size(); i++) {
            Mob a = mobs.get(i);
            if (!a.isAlive()) continue;

            for (int j = i + 1; j < mobs.size(); j++) {
                Mob b = mobs.get(j);
                if (!b.isAlive() || a.getTeam() == b.getTeam()) continue;

                if (a.collidesWith(b)) {
                    double midX = (a.getX() + b.getX()) / 2.0;
                    double midY = (a.getY() + b.getY()) / 2.0;

                    double dmgA = a.getDamageValue();
                    double dmgB = b.getDamageValue();

                    if (Math.abs(dmgA - dmgB) < 0.0001) {
                        // Güçleri eşitse ikisi de yok olur
                        a.kill();
                        b.kill();
                    } else if (dmgA > dmgB) {
                        // A daha güçlüyse B yok olur, A'nın gücü (dmgA - dmgB)'ye düşer
                        a.subtractDamageFrom(b);
                        b.kill();
                        floatingTexts.add(new FloatingText(a.getX(), a.getY() - 10,
                                a.getDamageLabel() + "x KALDI",
                                a.getTeam() == Mob.Team.WATER ? GameConfig.WATER_PRIMARY : GameConfig.FIRE_PRIMARY));
                    } else {
                        // B daha güçlüyse A yok olur, B'nin gücü (dmgB - dmgA)'ya düşer
                        b.subtractDamageFrom(a);
                        a.kill();
                        floatingTexts.add(new FloatingText(b.getX(), b.getY() - 10,
                                b.getDamageLabel() + "x KALDI",
                                b.getTeam() == Mob.Team.WATER ? GameConfig.WATER_PRIMARY : GameConfig.FIRE_PRIMARY));
                    }

                    extinguishedCount++;
                    waterScore += 5;
                    fireScore += 5;

                    // Yok edilen rakip birimler ulti barını doldurur
                    if (!b.isAlive() && !waterUltReady) {
                        waterKills++;
                        if (waterKills >= KILLS_FOR_ULTIMATE) {
                            waterUltReady = true;
                            floatingTexts.add(new FloatingText(GameConfig.WATER_PUMP_X - 20, waterPump.getY() - 45,
                                    "SU ULTİSİ HAZIR (M)!", GameConfig.WATER_PRIMARY));
                            SoundManager.playGateBonus();
                        }
                    }
                    if (!a.isAlive() && !fireUltReady) {
                        fireKills++;
                        if (fireKills >= KILLS_FOR_ULTIMATE) {
                            fireUltReady = true;
                            floatingTexts.add(new FloatingText(GameConfig.FIRE_PUMP_X - 110, firePump.getY() - 45,
                                    "ATEŞ ULTİSİ HAZIR (Q)!", GameConfig.FIRE_PRIMARY));
                            SoundManager.playGateBonus();
                        }
                    }

                    spawnBurst(midX, midY, Color.WHITE, 6);
                    SoundManager.playSplash();

                    if (!a.isAlive()) break;
                }
            }
        }
    }

    private void spawnBurst(double x, double y, Color color, int count) {
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double speed = 1.0 + random.nextDouble() * 2.2;
            particles.add(new Particle(x, y, Math.cos(angle) * speed, Math.sin(angle) * speed,
                    4 + random.nextInt(5), color));
        }
    }

    private void updateEffects() {
        Iterator<Particle> pIt = particles.iterator();
        while (pIt.hasNext()) {
            Particle p = pIt.next();
            p.update();
            if (!p.isAlive()) pIt.remove();
        }

        Iterator<FloatingText> fIt = floatingTexts.iterator();
        while (fIt.hasNext()) {
            FloatingText ft = fIt.next();
            ft.update();
            if (!ft.isAlive()) fIt.remove();
        }
    }

    private int countMobs(Mob.Team team) {
        int count = 0;
        for (Mob m : mobs) {
            if (m.isAlive() && m.getTeam() == team) count++;
        }
        return count;
    }

    private String formatHp(double hp) {
        if (Math.abs(hp - Math.round(hp)) < 0.01) {
            return String.valueOf((int) Math.round(hp));
        }
        return String.format(Locale.US, "%.2f", hp);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        double scaleX = getWidth() / (double) GameConfig.PANEL_WIDTH;
        double scaleY = getHeight() / (double) GameConfig.PANEL_HEIGHT;
        g2d.scale(scaleX, scaleY);

        long now = System.currentTimeMillis();

        drawSplitArena(g2d);
        drawBases(g2d);
        drawHud(g2d);

        for (Obstacle obs : obstacles) {
            obs.draw(g2d);
        }

        for (Gate gate : gates) {
            gate.draw(g2d);
        }

        waterPump.draw(g2d, now, waterKills / (double) KILLS_FOR_ULTIMATE, waterUltReady);
        firePump.draw(g2d, now, fireKills / (double) KILLS_FOR_ULTIMATE, fireUltReady);

        for (Mob mob : mobs) {
            if (mob.isAlive()) mob.draw(g2d);
        }

        for (Particle p : particles) {
            p.draw(g2d);
        }

        for (FloatingText ft : floatingTexts) {
            ft.draw(g2d);
        }

        if (gameState == State.MENU) {
            drawOverlay(g2d, "SU vs ATEŞ: MATEMATİK SAVAŞI",
                    "Başlamak için ENTER'a bas veya üstteki 'Başlat / Yenile' butonuna tıkla!",
                    "Su: Ok Tuşları + SPACE (Ulti: M)   |   Ateş: W / S + E (Ulti: Q)",
                    GameConfig.WATER_PRIMARY);
        } else if (gameState == State.PAUSED) {
            drawOverlay(g2d, "OYUN DURAKLATILDI",
                    "Devam etmek için P tuşuna bas",
                    "Zorluk ve mod ayarlarını üst menüden değiştirebilirsin.",
                    GameConfig.HUD_BG);
        } else if (gameState == State.GAME_OVER) {
            Color winColor = (waterBaseHp <= 0.001 && fireBaseHp > 0.001) ? GameConfig.FIRE_PRIMARY
                    : (fireBaseHp <= 0.001 && waterBaseHp > 0.001) ? GameConfig.WATER_PRIMARY
                    : GameConfig.HUD_BG;

            drawOverlay(g2d, winnerText,
                    "Söndürülen Ateş: " + extinguishedCount + "  |  Matematik Kombon: " + mathComboCount,
                    "Tekrar oynamak için R tuşuna bas!",
                    winColor);
        }
    }

    private void drawSplitArena(Graphics2D g2d) {
        int h = GameConfig.PANEL_HEIGHT - GameConfig.HUD_HEIGHT;

        GradientPaint waterGrad = new GradientPaint(0, 0, GameConfig.WATER_BG_DARK,
                GameConfig.MID_X, 0, GameConfig.WATER_BG_LIGHT);
        g2d.setPaint(waterGrad);
        g2d.fillRect(0, GameConfig.HUD_HEIGHT, GameConfig.MID_X, h);

        GradientPaint fireGrad = new GradientPaint(GameConfig.MID_X, 0, GameConfig.FIRE_BG_LIGHT,
                GameConfig.PANEL_WIDTH, 0, GameConfig.FIRE_BG_DARK);
        g2d.setPaint(fireGrad);
        g2d.fillRect(GameConfig.MID_X, GameConfig.HUD_HEIGHT, GameConfig.MID_X, h);

        Stroke oldStroke = g2d.getStroke();
        g2d.setColor(new Color(100, 116, 139, 130));
        g2d.setStroke(new BasicStroke(3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10f, new float[]{12f, 10f}, 0f));
        g2d.drawLine(GameConfig.MID_X, GameConfig.HUD_HEIGHT + 8, GameConfig.MID_X, GameConfig.PANEL_HEIGHT - 8);
        g2d.setStroke(oldStroke);
    }

    private void drawBases(Graphics2D g2d) {
        int top = GameConfig.PLAYFIELD_TOP;
        int height = GameConfig.PLAYFIELD_BOTTOM - GameConfig.PLAYFIELD_TOP;

        g2d.setColor(new Color(2, 119, 189, 200));
        g2d.fillRoundRect(8, top, GameConfig.BASE_WIDTH - 14, height, 18, 18);
        g2d.setColor(Color.WHITE);
        g2d.setFont(GameConfig.FONT_HUD);
        g2d.drawString("SU", 24, top + height / 2 - 8);
        g2d.drawString("ÜSSÜ", 16, top + height / 2 + 14);

        g2d.setColor(new Color(216, 67, 21, 200));
        g2d.fillRoundRect(GameConfig.PANEL_WIDTH - GameConfig.BASE_WIDTH + 6, top,
                GameConfig.BASE_WIDTH - 14, height, 18, 18);
        g2d.setColor(Color.WHITE);
        g2d.drawString("ATEŞ", GameConfig.PANEL_WIDTH - GameConfig.BASE_WIDTH + 14, top + height / 2 - 8);
        g2d.drawString("ÜSSÜ", GameConfig.PANEL_WIDTH - GameConfig.BASE_WIDTH + 14, top + height / 2 + 14);
    }

    private void drawHud(Graphics2D g2d) {
        g2d.setColor(GameConfig.HUD_BG);
        g2d.fillRect(0, 0, GameConfig.PANEL_WIDTH, GameConfig.HUD_HEIGHT);

        drawHpBar(g2d, 20, 10, 260, 24, waterBaseHp, GameConfig.WATER_PRIMARY,
                "SU CANI: " + formatHp(waterBaseHp) + "  (Birim: " + countMobs(Mob.Team.WATER) + ")");

        String waterUltText = waterUltReady
                ? "ULTİ HAZIR! (M TUŞU)"
                : "Ulti Dolumu: " + waterKills + " / " + KILLS_FOR_ULTIMATE;
        drawUltBar(g2d, 20, 40, 260, 16, waterKills, GameConfig.WATER_HIGHLIGHT, waterUltText, waterUltReady);

        drawHpBar(g2d, GameConfig.PANEL_WIDTH - 280, 10, 260, 24, fireBaseHp, GameConfig.FIRE_PRIMARY,
                "ATEŞ CANI: " + formatHp(fireBaseHp) + "  (Birim: " + countMobs(Mob.Team.FIRE) + ")");

        String fireUltText = fireUltReady
                ? "ULTİ HAZIR! (Q TUŞU)"
                : "Ulti Dolumu: " + fireKills + " / " + KILLS_FOR_ULTIMATE;
        drawUltBar(g2d, GameConfig.PANEL_WIDTH - 280, 40, 260, 16, fireKills, GameConfig.FIRE_HIGHLIGHT, fireUltText, fireUltReady);

        g2d.setColor(Color.WHITE);
        g2d.setFont(GameConfig.FONT_HUD);
        String centerText = "SU PUAN: " + waterScore + "   |   ATEŞ PUAN: " + fireScore;
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(centerText, (GameConfig.PANEL_WIDTH - fm.stringWidth(centerText)) / 2, 28);

        g2d.setFont(GameConfig.FONT_SMALL);
        g2d.setColor(new Color(148, 163, 184));
        String subText = difficulty.label + " • " + gameMode.label;
        FontMetrics fmSmall = g2d.getFontMetrics();
        g2d.drawString(subText, (GameConfig.PANEL_WIDTH - fmSmall.stringWidth(subText)) / 2, 50);
    }

    private void drawHpBar(Graphics2D g2d, int x, int y, int w, int h, double hp, Color fill, String text) {
        g2d.setColor(new Color(51, 65, 85));
        g2d.fillRoundRect(x, y, w, h, 10, 10);

        int fillW = (int) (w * (hp / (double) GameConfig.MAX_BASE_HP));
        g2d.setColor(fill);
        g2d.fillRoundRect(x, y, fillW, h, 10, 10);

        g2d.setColor(Color.WHITE);
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.drawRoundRect(x, y, w, h, 10, 10);

        g2d.setFont(GameConfig.FONT_SMALL);
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(text, x + (w - fm.stringWidth(text)) / 2, y + 17);
    }

    private void drawUltBar(Graphics2D g2d, int x, int y, int w, int h, int kills, Color fill, String text, boolean ready) {
        g2d.setColor(new Color(15, 23, 42));
        g2d.fillRoundRect(x, y, w, h, 8, 8);

        double ratio = Math.min(1.0, kills / (double) KILLS_FOR_ULTIMATE);
        int fillW = (int) (w * ratio);
        g2d.setColor(ready ? new Color(250, 204, 21) : fill);
        g2d.fillRoundRect(x, y, fillW, h, 8, 8);

        g2d.setColor(ready ? Color.WHITE : new Color(100, 116, 139));
        g2d.setStroke(new BasicStroke(1.2f));
        g2d.drawRoundRect(x, y, w, h, 8, 8);

        g2d.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 11));
        g2d.setColor(ready ? new Color(15, 23, 42) : Color.WHITE);
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(text, x + (w - fm.stringWidth(text)) / 2, y + 12);
    }

    private void drawOverlay(Graphics2D g2d, String title, String line1, String line2, Color borderColor) {
        g2d.setColor(new Color(borderColor.getRed(), borderColor.getGreen(), borderColor.getBlue(), 145));
        g2d.fillRect(0, GameConfig.HUD_HEIGHT, GameConfig.PANEL_WIDTH,
                GameConfig.PANEL_HEIGHT - GameConfig.HUD_HEIGHT);

        int boxW = 680;
        int boxH = 220;
        int boxX = (GameConfig.PANEL_WIDTH - boxW) / 2;
        int boxY = (GameConfig.PANEL_HEIGHT - boxH) / 2;

        g2d.setColor(Color.WHITE);
        g2d.fillRoundRect(boxX, boxY, boxW, boxH, 24, 24);

        g2d.setColor(borderColor);
        g2d.setStroke(new BasicStroke(5f));
        g2d.drawRoundRect(boxX, boxY, boxW, boxH, 24, 24);

        g2d.setFont(GameConfig.FONT_TITLE);
        g2d.setColor(borderColor);
        FontMetrics fmTitle = g2d.getFontMetrics();
        g2d.drawString(title, boxX + (boxW - fmTitle.stringWidth(title)) / 2, boxY + 68);

        g2d.setFont(GameConfig.FONT_SUBTITLE);
        g2d.setColor(new Color(51, 65, 85));
        FontMetrics fmSub = g2d.getFontMetrics();
        g2d.drawString(line1, boxX + (boxW - fmSub.stringWidth(line1)) / 2, boxY + 125);

        g2d.setFont(GameConfig.FONT_SMALL);
        g2d.setColor(new Color(100, 116, 139));
        FontMetrics fmSmall = g2d.getFontMetrics();
        g2d.drawString(line2, boxX + (boxW - fmSmall.stringWidth(line2)) / 2, boxY + 170);
    }
}   