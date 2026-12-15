package visual;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Su vs Ateş: Matematik Savaşı");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new BorderLayout());
            frame.setResizable(true);

            GamePanel gamePanel = new GamePanel();

            JPanel topBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 8));
            topBar.setBackground(new Color(15, 23, 42));
            topBar.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, new Color(51, 65, 85)));

            JButton startBtn = createButton("Başlat / Yenile (R)", new Color(2, 136, 209));
            startBtn.addActionListener(e -> gamePanel.startNewGame());

            JButton pauseBtn = createButton("Duraklat (P)", new Color(71, 85, 105));
            pauseBtn.addActionListener(e -> gamePanel.togglePause());

            JComboBox<String> modeBox = new JComboBox<>(new String[]{
                    GameConfig.GameMode.VS_AI.label,
                    GameConfig.GameMode.TWO_PLAYER.label
            });
            modeBox.setFocusable(false);
            modeBox.addActionListener(e -> {
                if (modeBox.getSelectedIndex() == 0) {
                    gamePanel.setGameMode(GameConfig.GameMode.VS_AI);
                } else {
                    gamePanel.setGameMode(GameConfig.GameMode.TWO_PLAYER);
                }
            });

            JComboBox<String> diffBox = new JComboBox<>(new String[]{
                    GameConfig.Difficulty.EASY.label,
                    GameConfig.Difficulty.MEDIUM.label,
                    GameConfig.Difficulty.HARD.label
            });
            diffBox.setFocusable(false);
            diffBox.addActionListener(e -> {
                int idx = diffBox.getSelectedIndex();
                if (idx == 0) gamePanel.setDifficulty(GameConfig.Difficulty.EASY);
                else if (idx == 1) gamePanel.setDifficulty(GameConfig.Difficulty.MEDIUM);
                else gamePanel.setDifficulty(GameConfig.Difficulty.HARD);
            });

            JButton helpBtn = createButton("Nasıl Oynanır?", new Color(230, 74, 25));
            helpBtn.addActionListener(e -> gamePanel.showHowToPlay());

            JLabel modeLbl = new JLabel("Mod:");
            modeLbl.setForeground(Color.WHITE);
            JLabel diffLbl = new JLabel("Zorluk:");
            diffLbl.setForeground(Color.WHITE);

            topBar.add(startBtn);
            topBar.add(pauseBtn);
            topBar.add(modeLbl);
            topBar.add(modeBox);
            topBar.add(diffLbl);
            topBar.add(diffBox);
            topBar.add(helpBtn);

            frame.add(topBar, BorderLayout.NORTH);
            frame.add(gamePanel, BorderLayout.CENTER);

            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            gamePanel.requestFocusInWindow();
        });
    }

    private static JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        return btn;
    }
}