package visual;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

public class Pump {
    private final Mob.Team team;
    private final double x;
    private double y;
    private long lastSpawnTimeMs = 0;
    private int shotCounter = 0; // Her 3 atışta bir 2 hasarlı (2x) damla üretir

    public Pump(Mob.Team team, double x, double y) {
        this.team = team;
        this.x = x;
        this.y = y;
    }

    public void moveUp() {
        y -= GameConfig.PUMP_SPEED;
        double minY = GameConfig.PLAYFIELD_TOP + GameConfig.PUMP_HEIGHT / 2.0 + 24;
        if (y < minY) y = minY;
    }

    public void moveDown() {
        y += GameConfig.PUMP_SPEED;
        double maxY = GameConfig.PLAYFIELD_BOTTOM - GameConfig.PUMP_HEIGHT / 2.0 - 6;
        if (y > maxY) y = maxY;
    }

    public boolean canSpawn(long now) {
        return (now - lastSpawnTimeMs) >= GameConfig.SPAWN_COOLDOWN_MS;
    }

    public void markSpawned(long now) {
        this.lastSpawnTimeMs = now;
        this.shotCounter++;
    }

    /**
     * Pompa sırayla 1'lik ve her 3 atışta bir 2'lik hasar veren damla/ateş üretir.
     */
    public int getNextMobDamage() {
        return ((shotCounter + 1) % 3 == 0) ? 2 : 1;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public void setY(double y) {
        this.y = y;
    }

    public double getSpawnX() {
        return (team == Mob.Team.WATER)
                ? (x + GameConfig.PUMP_WIDTH / 2.0 + 10)
                : (x - GameConfig.PUMP_WIDTH / 2.0 - 10);
    }

    public void draw(Graphics2D g2d, long now, double ultRatio, boolean ultReady) {
        int w = GameConfig.PUMP_WIDTH;
        int h = GameConfig.PUMP_HEIGHT;
        int left = (int) (x - w / 2.0);
        int top = (int) (y - h / 2.0);

        Color bodyColor = (team == Mob.Team.WATER) ? GameConfig.WATER_PRIMARY : GameConfig.FIRE_PRIMARY;
        Color accentColor = (team == Mob.Team.WATER) ? GameConfig.WATER_HIGHLIGHT : GameConfig.FIRE_HIGHLIGHT;

        drawUltBadge(g2d, left - 4, top - 22, w + 8, 17, ultRatio, ultReady);

        // Pompa namlusu (sıradaki atış 2'lik ise namlu ucu altın sarısı parlar)
        boolean nextIsHeavy = (getNextMobDamage() == 2);
        g2d.setColor(nextIsHeavy ? new Color(234, 179, 8) : new Color(71, 85, 105));
        if (team == Mob.Team.WATER) {
            g2d.fillRoundRect(left + w - 6, (int) (y - 10), 18, 20, 6, 6);
        } else {
            g2d.fillRoundRect(left - 12, (int) (y - 10), 18, 20, 6, 6);
        }

        RoundRectangle2D body = new RoundRectangle2D.Double(left, top, w, h, 14, 14);
        g2d.setColor(bodyColor);
        g2d.fill(body);

        g2d.setColor(accentColor);
        g2d.fillRoundRect(left + 6, top + 8, w - 12, h - 16, 8, 8);

        g2d.setColor(new Color(30, 41, 59));
        g2d.setStroke(new BasicStroke(2.2f));
        g2d.draw(body);

        // Pompa üzerinde sıradaki damlanın gücünü (1 veya 2) göster
        g2d.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2d.setColor(Color.WHITE);
        g2d.drawString(getNextMobDamage() + "x", (int) x - 7, (int) y + 4);

        double ratio = Math.min(1.0, (double) (now - lastSpawnTimeMs) / GameConfig.SPAWN_COOLDOWN_MS);
        g2d.setColor(new Color(255, 255, 255, 180));
        g2d.fillRect(left + 6, top + h - 10, (int) ((w - 12) * ratio), 4);
    }

    private void drawUltBadge(Graphics2D g2d, int bx, int by, int bw, int bh, double ratio, boolean ready) {
        double clamped = Math.max(0.0, Math.min(1.0, ready ? 1.0 : ratio));

        g2d.setColor(new Color(30, 41, 59, 200));
        g2d.fillRoundRect(bx, by, bw, bh, 8, 8);

        Color startColor = (team == Mob.Team.WATER)
                ? new Color(179, 229, 252)
                : new Color(255, 224, 178);
        Color endColor = (team == Mob.Team.WATER)
                ? new Color(1, 67, 130)
                : new Color(183, 28, 28);

        int r = (int) (startColor.getRed() + (endColor.getRed() - startColor.getRed()) * clamped);
        int g = (int) (startColor.getGreen() + (endColor.getGreen() - startColor.getGreen()) * clamped);
        int b = (int) (startColor.getBlue() + (endColor.getBlue() - startColor.getBlue()) * clamped);
        Color dynamicFill = new Color(r, g, b);

        int fillW = (int) (bw * clamped);
        if (fillW > 0) {
            g2d.setColor(dynamicFill);
            g2d.fillRoundRect(bx, by, fillW, bh, 8, 8);
        }

        g2d.setColor(ready ? new Color(250, 204, 21) : Color.WHITE);
        g2d.setStroke(new BasicStroke(ready ? 2.0f : 1.2f));
        g2d.drawRoundRect(bx, by, bw, bh, 8, 8);

        g2d.setFont(new Font("SansSerif", Font.BOLD, 10));
        FontMetrics fm = g2d.getFontMetrics();
        String label = "ULTİ";
        int tx = bx + (bw - fm.stringWidth(label)) / 2;
        int ty = by + (bh + fm.getAscent()) / 2 - 2;

        g2d.setColor(new Color(0, 0, 0, 140));
        g2d.drawString(label, tx + 1, ty + 1);
        g2d.setColor(ready ? new Color(254, 240, 138) : Color.WHITE);
        g2d.drawString(label, tx, ty);
    }
}