package visual;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.GeneralPath;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Mob {
    public enum Team {
        WATER, FIRE
    }

    private final Team team;
    private double x;
    private double y;
    private final double vx;
    private double vy;
    private boolean alive = true;
    private double animPhase;

    // Kesirli ve tam hasarları (ör. 2, 5, 2/3, 4/3) tam tutabilmek için pay ve payda
    private int damageNum = 1;
    private int damageDen = 1;

    private final Set<Integer> passedGateIds = new HashSet<>();

    public Mob(Team team, double x, double y, double vx, double vy) {
        this(team, x, y, vx, vy, 1, 1);
    }

    public Mob(Team team, double x, double y, double vx, double vy, int baseDamage) {
        this(team, x, y, vx, vy, baseDamage, 1);
    }

    public Mob(Team team, double x, double y, double vx, double vy, int damageNum, int damageDen) {
        this.team = team;
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.animPhase = Math.random() * Math.PI * 2;
        setFractionDamage(damageNum, damageDen);
    }

    private void setFractionDamage(int num, int den) {
        if (den <= 0) den = 1;
        if (num <= 0) {
            this.damageNum = 0;
            this.damageDen = 1;
            return;
        }
        int g = gcd(num, den);
        this.damageNum = num / g;
        this.damageDen = den / g;
    }

    private static int gcd(int a, int b) {
        a = Math.abs(a);
        b = Math.abs(b);
        while (b != 0) {
            int t = b;
            b = a % b;
            a = t;
        }
        return Math.max(1, a);
    }

    public void multiplyDamageBy(int factor) {
        if (factor > 1) {
            setFractionDamage(this.damageNum * factor, this.damageDen);
        }
    }

    public void addDamage(int amount) {
        if (amount > 0) {
            setFractionDamage(this.damageNum + (amount * this.damageDen), this.damageDen);
        }
    }

    public void divideDamageBy(int divisor) {
        if (divisor > 1) {
            setFractionDamage(this.damageNum, this.damageDen * divisor);
        }
    }

    /**
     * Karşıt damla ile çarpışınca rakibin hasarını kendi hasarından çıkarır.
     * Örn: 5'lik damla 3'lük damlayı yener ve gücü 5 - 3 = 2'ye düşer.
     */
    public void subtractDamageFrom(Mob other) {
        int newNum = (this.damageNum * other.damageDen) - (other.damageNum * this.damageDen);
        int newDen = this.damageDen * other.damageDen;
        if (newNum <= 0) {
            kill();
        } else {
            setFractionDamage(newNum, newDen);
        }
    }

    public double getDamageValue() {
        return (double) damageNum / (double) damageDen;
    }

    public String getDamageLabel() {
        if (damageDen == 1) {
            return String.valueOf(damageNum);
        }
        return damageNum + "/" + damageDen;
    }

    public int getDamageNum() {
        return damageNum;
    }

    public int getDamageDen() {
        return damageDen;
    }

    public void applyCrowdSeparation(List<Mob> allMobs) {
        double minSeparation = GameConfig.MOB_RADIUS * 2.1;
        double minSepSq = minSeparation * minSeparation;
        double pushX = 0;
        double pushY = 0;

        for (Mob other : allMobs) {
            if (other == this || !other.alive || other.team != this.team) continue;

            double dx = this.x - other.x;
            double dy = this.y - other.y;
            double distSq = dx * dx + dy * dy;

            if (distSq > 0.001 && distSq < minSepSq) {
                double dist = Math.sqrt(distSq);
                double overlap = (minSeparation - dist) / minSeparation;
                pushX += (dx / dist) * overlap * 0.65;
                pushY += (dy / dist) * overlap * 0.95;
            }
        }

        this.x += Math.max(-1.2, Math.min(1.2, pushX));
        this.y += pushY;
        this.vy += pushY * 0.12;
        this.vy *= 0.92;
    }

    public void update() {
        boolean inEnemyTerritory = (team == Team.WATER && x > GameConfig.MID_X)
                || (team == Team.FIRE && x < GameConfig.MID_X);
        double speedMultiplier = inEnemyTerritory ? 0.5 : 1.0;

        x += vx * speedMultiplier;
        y += vy;
        animPhase += 0.18 * speedMultiplier;

        int minY = GameConfig.PLAYFIELD_TOP + GameConfig.MOB_RADIUS;
        int maxY = GameConfig.PLAYFIELD_BOTTOM - GameConfig.MOB_RADIUS;
        if (y < minY) {
            y = minY;
            vy = Math.abs(vy);
        } else if (y > maxY) {
            y = maxY;
            vy = -Math.abs(vy);
        }
    }

    public boolean hasPassedGate(int gateId) {
        return passedGateIds.contains(gateId);
    }

    public void markGatePassed(int gateId) {
        passedGateIds.add(gateId);
    }

    public void copyPassedGatesFrom(Mob other) {
        this.passedGateIds.addAll(other.passedGateIds);
        this.damageNum = other.damageNum;
        this.damageDen = other.damageDen;
    }

    public Team getTeam() {
        return team;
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

    public double getVx() {
        return vx;
    }

    public double getVy() {
        return vy;
    }

    public void setVy(double vy) {
        this.vy = vy;
    }

    public boolean isAlive() {
        return alive;
    }

    public void kill() {
        this.alive = false;
    }

    public boolean collidesWith(Mob other) {
        double dx = this.x - other.x;
        double dy = this.y - other.y;
        double minDist = GameConfig.MOB_RADIUS * 2.0;
        return (dx * dx + dy * dy) <= (minDist * minDist);
    }

    public void draw(Graphics2D g2d) {
        double dmgVal = getDamageValue();
        int sizeBonus = (dmgVal >= 5.0) ? 7 : (dmgVal >= 4.0) ? 6 : (dmgVal >= 2.0) ? 4 : (dmgVal < 1.0) ? -2 : 0;
        int r = Math.max(7, GameConfig.MOB_RADIUS + sizeBonus);

        double bob = Math.sin(animPhase) * 1.5;
        int cx = (int) x;
        int cy = (int) (y + bob);

        if (team == Team.WATER) {
            drawWaterDroplet(g2d, cx, cy, r, dmgVal);
        } else {
            drawFireBall(g2d, cx, cy, r, dmgVal);
        }

        if (damageNum != damageDen) {
            String badge = getDamageLabel();
            g2d.setFont(new Font("SansSerif", Font.BOLD, 9));
            FontMetrics fm = g2d.getFontMetrics();
            int bw = Math.max(14, fm.stringWidth(badge) + 6);
            int bh = 13;
            int bx = cx - bw / 2;
            int by = cy - r - 14;

            g2d.setColor(dmgVal > 1.0 ? new Color(234, 179, 8) : new Color(168, 85, 247));
            g2d.fillRoundRect(bx, by, bw, bh, 8, 8);

            g2d.setColor(new Color(15, 23, 42));
            g2d.setStroke(new BasicStroke(1.1f));
            g2d.drawRoundRect(bx, by, bw, bh, 8, 8);

            g2d.setColor(dmgVal > 1.0 ? new Color(15, 23, 42) : Color.WHITE);
            g2d.drawString(badge, cx - fm.stringWidth(badge) / 2, by + 10);
        }
    }

    private void drawWaterDroplet(Graphics2D g2d, int cx, int cy, int r, double dmgVal) {
        GeneralPath drop = new GeneralPath();
        drop.moveTo(cx, cy - r - 3);
        drop.curveTo(cx + r + 2, cy - 2, cx + r + 1, cy + r, cx, cy + r);
        drop.curveTo(cx - r - 1, cy + r, cx - r - 2, cy - 2, cx, cy - r - 3);
        drop.closePath();

        g2d.setColor(dmgVal > 1.0 ? new Color(3, 105, 161) : GameConfig.WATER_PRIMARY);
        g2d.fill(drop);

        g2d.setColor(dmgVal > 1.0 ? new Color(250, 204, 21) : new Color(1, 87, 155));
        g2d.setStroke(new BasicStroke(dmgVal > 1.0 ? 2.0f : 1.5f));
        g2d.draw(drop);

        g2d.setColor(GameConfig.WATER_HIGHLIGHT);
        g2d.fillOval(cx - r / 2, cy - r / 3, 4, 6);

        g2d.setColor(Color.WHITE);
        g2d.fillOval(cx - 1, cy - 2, 5, 5);
        g2d.fillOval(cx + 4, cy - 2, 5, 5);
        g2d.setColor(Color.BLACK);
        g2d.fillOval(cx + 1, cy - 1, 2, 3);
        g2d.fillOval(cx + 6, cy - 1, 2, 3);
    }

    private void drawFireBall(Graphics2D g2d, int cx, int cy, int r, double dmgVal) {
        GeneralPath flame = new GeneralPath();
        flame.moveTo(cx, cy - r - 4);
        flame.curveTo(cx + r + 3, cy - 4, cx + r + 1, cy + r, cx, cy + r);
        flame.curveTo(cx - r - 1, cy + r, cx - r - 3, cy - 4, cx, cy - r - 4);
        flame.closePath();

        g2d.setColor(dmgVal > 1.0 ? new Color(185, 28, 28) : GameConfig.FIRE_PRIMARY);
        g2d.fill(flame);

        g2d.setColor(GameConfig.FIRE_HIGHLIGHT);
        g2d.fillOval(cx - r / 2, cy - r / 4, r, r);

        g2d.setColor(dmgVal > 1.0 ? new Color(250, 204, 21) : new Color(191, 54, 12));
        g2d.setStroke(new BasicStroke(dmgVal > 1.0 ? 2.0f : 1.5f));
        g2d.draw(flame);

        g2d.setColor(Color.WHITE);
        g2d.fillOval(cx - 8, cy - 2, 5, 5);
        g2d.fillOval(cx - 3, cy - 2, 5, 5);
        g2d.setColor(Color.BLACK);
        g2d.fillOval(cx - 7, cy - 1, 2, 3);
        g2d.fillOval(cx - 2, cy - 1, 2, 3);
    }
}