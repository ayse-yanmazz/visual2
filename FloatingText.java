package visual;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;

public class FloatingText {
    private final double x;
    private double y;
    private final String text;
    private final Color color;
    private int life = 42;
    private final int maxLife = 42;

    public FloatingText(double x, double y, String text, Color color) {
        this.x = x;
        this.y = y;
        this.text = text;
        this.color = color;
    }

    public void update() {
        y -= 0.7;
        life--;
    }

    public boolean isAlive() {
        return life > 0;
    }

    public void draw(Graphics2D g2d) {
        float alpha = Math.max(0f, life / (float) maxLife);
        Composite old = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g2d.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2d.setColor(Color.WHITE);
        g2d.drawString(text, (int) x + 1, (int) y + 1);
        g2d.setColor(color);
        g2d.drawString(text, (int) x, (int) y);
        g2d.setComposite(old);
    }
}