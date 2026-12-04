package quizbattlearena.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public final class MainMenu extends JFrame {
    private static final Color BACKGROUND = new Color(10, 10, 22);
    private static final Color PANEL = new Color(19, 20, 38);
    private static final Color ACCENT = new Color(187, 111, 255);
    private static final Color CYAN = new Color(51, 210, 230);
    private static final Color TEXT = new Color(246, 244, 255);
    private static final Color MUTED = new Color(157, 160, 188);

    public MainMenu() {
        super("Quiz Battle Arena");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(760, 520);
        setMinimumSize(new Dimension(620, 440));
        setLocationRelativeTo(null);

        JPanel content = new JPanel(new BorderLayout(18, 24));
        content.setBackground(BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(42, 48, 42, 48));
        setContentPane(content);

        JPanel heading = new JPanel(new GridLayout(2, 1, 0, 10));
        heading.setOpaque(false);
        JLabel title = new JLabel("QUIZ BATTLE ARENA", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 32));
        title.setForeground(TEXT);
        JLabel subtitle = new JLabel("Choose a game mode", SwingConstants.CENTER);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 16));
        subtitle.setForeground(MUTED);
        heading.add(title);
        heading.add(subtitle);
        content.add(heading, BorderLayout.NORTH);

        JPanel modes = new JPanel(new GridLayout(1, 2, 18, 0));
        modes.setOpaque(false);
        modes.add(createModeCard("Quiz Battle Arena",
            "Play 10 questions, earn points, and see the sorted leaderboard.",
            "Start Quiz Battle", () ->
                new QuizBattleArena(scores -> new Game(scores).setVisible(true)).setVisible(true)));
        modes.add(createModeCard("Counting Sort",
            "Enter an array and watch each Counting Sort step animate.",
            "Start Counting Sort", () -> new Game().setVisible(true)));
        content.add(modes, BorderLayout.CENTER);

        JLabel footer = new JLabel("After the quiz, continue to the animated Counting Sort steps.",
            SwingConstants.CENTER);
        footer.setFont(new Font("SansSerif", Font.PLAIN, 13));
        footer.setForeground(CYAN);
        content.add(footer, BorderLayout.SOUTH);
    }

    private JPanel createModeCard(String title, String description, String buttonText,
        Runnable startAction) {
        JPanel card = new JPanel(new BorderLayout(12, 16));
        card.setBackground(PANEL);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(57, 55, 83)),
            BorderFactory.createEmptyBorder(22, 20, 22, 20)));

        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        titleLabel.setForeground(title.startsWith("Quiz") ? ACCENT : CYAN);
        JLabel descriptionLabel = new JLabel(
            "<html><div style='text-align:center'>" + description + "</div></html>",
            SwingConstants.CENTER);
        descriptionLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        descriptionLabel.setForeground(MUTED);

        JButton startButton = new JButton(buttonText);
        startButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        startButton.setBackground(new Color(119, 77, 195));
        startButton.setForeground(Color.WHITE);
        startButton.setFocusPainted(false);
        startButton.setBorder(BorderFactory.createEmptyBorder(11, 12, 11, 12));
        startButton.addActionListener(event -> startAction.run());

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(descriptionLabel, BorderLayout.CENTER);
        card.add(startButton, BorderLayout.SOUTH);
        return card;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainMenu().setVisible(true));
    }
}
