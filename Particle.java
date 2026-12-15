package visual;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;

public class Particle {
    private double x;
    private double y;
    private final double vx;
    private final double vy;
    private final int size;
    private final Color color;
    private int life = 24;
    private final int maxLife = 24;

    public Particle(double x, double y, double vx, double vy, int size, Color color) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.size = size;
        this.color = color;
    }

    public void update() {
        x += vx;
        y += vy;
        life--;
    }

    public boolean isAlive() {
        return life > 0;
    }

    public void draw(Graphics2D g2d) {
        float alpha = Math.max(0f, life / (float) maxLife);
        Composite old = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g2d.setColor(color);
        g2d.fillOval((int) (x - size / 2.0), (int) (y - size / 2.0), size, size);
        g2d.setComposite(old);
    }
}