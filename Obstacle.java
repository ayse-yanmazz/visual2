package visual;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Obstacle: Su ve Ateş bölgelerinde belirli aralıklarla ortaya çıkan
 * ve birimleri yön değiştirmeye zorlayan geçici engellerdir.
 */
public class Obstacle {
    private final double x;
    private final double y;
    private final double width = 26;
    private final double height = 105;
    private final boolean isWaterSide;

    public Obstacle(double x, double y, boolean isWaterSide) {
        this.x = x;
        this.y = y;
        this.isWaterSide = isWaterSide;
    }

    public void resolveCollision(Mob mob) {
        double mx = mob.getX();
        double my = mob.getY();
        int r = GameConfig.MOB_RADIUS;

        if (mx + r >= x && mx - r <= x + width && my + r >= y && my - r <= y + height) {
            // Engelin üst yarısına çarptıysa yukarı, alt yarısına çarptıysa aşağı yönlendir
            double centerY = y + height / 2.0;
            if (my < centerY) {
                mob.setY(y - r - 1);
                mob.setVy(-Math.max(1.4, Math.abs(mob.getVy())));
            } else {
                mob.setY(y + height + r + 1);
                mob.setVy(Math.max(1.4, Math.abs(mob.getVy())));
            }
        }
    }

    public void draw(Graphics2D g2d) {
        RoundRectangle2D rect = new RoundRectangle2D.Double(x, y, width, height, 12, 12);

        // Su tarafında buz/mercan kayası, Ateş tarafında volkanik obsidyen kaya
        Color fill = isWaterSide ? new Color(14, 116, 144, 210) : new Color(127, 29, 29, 210);
        Color border = isWaterSide ? new Color(186, 230, 253) : new Color(254, 202, 202);

        g2d.setColor(fill);
        g2d.fill(rect);

        g2d.setColor(border);
        g2d.setStroke(new BasicStroke(2.2f));
        g2d.draw(rect);

        // İç doku çizgileri
        g2d.setColor(new Color(255, 255, 255, 70));
        g2d.drawLine((int) x + 7, (int) y + 16, (int) x + 7, (int) (y + height - 16));
        g2d.drawLine((int) x + 18, (int) y + 26, (int) x + 18, (int) (y + height - 26));
    }
}