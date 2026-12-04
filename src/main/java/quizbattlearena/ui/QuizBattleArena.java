package quizbattlearena.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Random;
import java.util.function.Consumer;
import quizbattlearena.quiz.QuizLogic;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public final class QuizBattleArena extends JFrame {
    private static final Color BACKGROUND = new Color(10, 10, 22);
    private static final Color PANEL = new Color(19, 20, 38);
    private static final Color ACCENT = new Color(187, 111, 255);
    private static final Color CYAN = new Color(51, 210, 230);
    private static final Color TEXT = new Color(246, 244, 255);
    private static final Color MUTED = new Color(157, 160, 188);

    private final java.awt.CardLayout cardLayout = new java.awt.CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final DefaultListModel<String> playerNames = new DefaultListModel<>();
    private final JList<String> playerList = new JList<>(playerNames);
    private final JTextField playerNameField = new JTextField(18);
    private final JLabel playerProgress = new JLabel();
    private final JLabel questionPrompt = new JLabel("", SwingConstants.CENTER);
    private final JLabel feedback = new JLabel("Choose an answer to begin.", SwingConstants.CENTER);
    private final JLabel scoreStatus = new JLabel();
    private final JButton[] answerButtons = new JButton[QuizLogic.CHOICE_COUNT];
    private final JButton continueButton = createButton("Next question");
    private final JButton pauseRandomQuizButton = createButton("Pause");
    private final JButton increasingOrderButton = createButton("Increasing: low to high");
    private final JButton decreasingOrderButton = createButton("Decreasing: high to low");
    private final Random random = new Random();
    private final JPanel bucketPanel = new JPanel(new GridLayout(1, 11, 6, 0));
    private final JPanel unsortedPanel = new JPanel();
    private final JPanel rankingPanel = new JPanel();
    private final Timer rankingTimer;
    private final Timer randomQuizTimer;
    private final Consumer<int[]> nextStepAction;
    private final JButton nextStepButton = createButton("Next step: Counting Sort");

    private QuizLogic quiz = new QuizLogic();
    private int currentPlayerIndex;
    private int currentQuestionIndex;
    private int revealedPlayers;
    private int nextRandomPlayerId = 1;
    private boolean randomQuiz;
    private boolean answerSubmitted;
    private boolean ascendingRanking;
    private QuizLogic.Player[] rankedPlayers;

    public QuizBattleArena() {
        this(scores -> new Game(scores).setVisible(true));
    }

    public QuizBattleArena(Consumer<int[]> nextStepAction) {
        super("Quiz Battle Arena");
        if (nextStepAction == null) {
            throw new IllegalArgumentException("A Counting Sort next-step action is required.");
        }
        this.nextStepAction = nextStepAction;
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(820, 650));
        setSize(980, 740);
        setLocationRelativeTo(null);

        cards.setBackground(BACKGROUND);
        cards.add(createSetupPanel(), "setup");
        cards.add(createQuizPanel(), "quiz");
        cards.add(createResultsPanel(), "results");
        setContentPane(cards);

        rankingTimer = new Timer(550, event -> revealNextPlayer());
        randomQuizTimer = new Timer(650, event -> advanceRandomQuiz());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                rankingTimer.stop();
                randomQuizTimer.stop();
            }
        });
        showCard("setup");
    }

    private JPanel createSetupPanel() {
        JPanel panel = createPagePanel();
        panel.add(createTitle("QUIZ BATTLE ARENA",
            "Add players, answer manually, or let random quiz mode play automatically."),
            BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(18, 18));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(24, 0, 24, 0));

        JPanel entryPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        entryPanel.setOpaque(false);
        styleTextField(playerNameField);
        JButton addPlayerButton = createButton("Add player");
        addPlayerButton.addActionListener(event -> addPlayer());
        JButton addRandomPlayersButton = createButton("Randomize players (1-10)");
        addRandomPlayersButton.addActionListener(event -> addRandomPlayers());
        playerNameField.addActionListener(event -> addPlayer());
        entryPanel.add(playerNameField);
        entryPanel.add(addPlayerButton);
        entryPanel.add(addRandomPlayersButton);

        JPanel listPanel = createCardPanel();
        listPanel.setLayout(new BorderLayout(10, 10));
        JLabel listTitle = createLabel("Players in this match", 15, TEXT);
        listPanel.add(listTitle, BorderLayout.NORTH);
        playerList.setFont(new Font("SansSerif", Font.PLAIN, 16));
        playerList.setForeground(TEXT);
        playerList.setBackground(PANEL);
        playerList.setSelectionBackground(new Color(71, 48, 105));
        listPanel.add(new JScrollPane(playerList), BorderLayout.CENTER);

        JLabel instructions = createLabel(
            "Each correct answer adds 1 point. The leaderboard appears after every player finishes.",
            13, MUTED);
        instructions.setBorder(BorderFactory.createEmptyBorder(4, 2, 4, 2));
        JPanel playerControls = new JPanel(new BorderLayout(0, 12));
        playerControls.setOpaque(false);
        playerControls.add(entryPanel, BorderLayout.NORTH);
        playerControls.add(listPanel, BorderLayout.CENTER);
        playerControls.add(instructions, BorderLayout.SOUTH);
        center.add(playerControls, BorderLayout.CENTER);
        panel.add(center, BorderLayout.CENTER);

        JButton startButton = createButton("Start match");
        startButton.addActionListener(event -> startMatch());
        JButton randomQuizButton = createButton("Start random quiz");
        randomQuizButton.addActionListener(event -> startRandomQuiz());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        footer.add(randomQuizButton);
        footer.add(startButton);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createQuizPanel() {
        JPanel panel = createPagePanel();
        panel.add(createTitle("MATCH IN PROGRESS", "One point for every correct answer."),
            BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(16, 16));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(26, 0, 26, 0));
        JPanel status = createCardPanel();
        status.setLayout(new BorderLayout(8, 8));
        playerProgress.setFont(new Font("SansSerif", Font.BOLD, 15));
        playerProgress.setForeground(ACCENT);
        scoreStatus.setFont(new Font("SansSerif", Font.BOLD, 14));
        scoreStatus.setForeground(CYAN);
        status.add(playerProgress, BorderLayout.WEST);
        status.add(scoreStatus, BorderLayout.EAST);
        center.add(status, BorderLayout.NORTH);

        JPanel questionArea = createCardPanel();
        questionArea.setLayout(new BorderLayout(16, 22));
        questionPrompt.setFont(new Font("SansSerif", Font.BOLD, 24));
        questionPrompt.setForeground(TEXT);
        questionArea.add(questionPrompt, BorderLayout.NORTH);

        JPanel choices = new JPanel(new GridLayout(2, 2, 12, 12));
        choices.setOpaque(false);
        for (int i = 0; i < answerButtons.length; i++) {
            final int choiceIndex = i;
            JButton button = createButton("");
            button.setPreferredSize(new Dimension(260, 74));
            button.addActionListener(event -> submitAnswer(choiceIndex));
            answerButtons[i] = button;
            choices.add(button);
        }
        questionArea.add(choices, BorderLayout.CENTER);
        center.add(questionArea, BorderLayout.CENTER);
        panel.add(center, BorderLayout.CENTER);

        feedback.setFont(new Font("SansSerif", Font.BOLD, 15));
        feedback.setForeground(CYAN);
        continueButton.setEnabled(false);
        continueButton.addActionListener(event -> advanceQuestion());
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(feedback, BorderLayout.CENTER);
        JPanel nextPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        nextPanel.setOpaque(false);
        pauseRandomQuizButton.setVisible(false);
        pauseRandomQuizButton.addActionListener(event -> toggleRandomQuizPause());
        nextPanel.add(pauseRandomQuizButton);
        nextPanel.add(continueButton);
        footer.add(nextPanel, BorderLayout.SOUTH);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createResultsPanel() {
        JPanel panel = createPagePanel();
        panel.add(createTitle("FINAL LEADERBOARD", "Counting sort groups equal scores, then ranks highest first."),
            BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(12, 12));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 0));
        JPanel buckets = createCardPanel();
        buckets.setLayout(new BorderLayout(8, 10));
        buckets.add(createLabel("Score buckets (correct answers)", 14, TEXT), BorderLayout.NORTH);
        bucketPanel.setOpaque(false);
        buckets.add(bucketPanel, BorderLayout.CENTER);
        center.add(buckets, BorderLayout.NORTH);

        JPanel comparison = new JPanel(new GridLayout(1, 2, 12, 0));
        comparison.setOpaque(false);
        JPanel unsortedCard = createCardPanel();
        unsortedCard.setLayout(new BorderLayout(8, 8));
        unsortedCard.add(createLabel("Players before sorting", 14, MUTED), BorderLayout.NORTH);
        unsortedPanel.setOpaque(false);
        unsortedPanel.setLayout(new BoxLayout(unsortedPanel, BoxLayout.Y_AXIS));
        unsortedCard.add(unsortedPanel, BorderLayout.CENTER);
        JPanel rankedCard = createCardPanel();
        rankedCard.setLayout(new BorderLayout(8, 8));
        JPanel rankingHeader = new JPanel(new BorderLayout(8, 8));
        rankingHeader.setOpaque(false);
        rankingHeader.add(createLabel("Sorted ranking", 14, CYAN), BorderLayout.NORTH);
        JPanel orderControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        orderControls.setOpaque(false);
        increasingOrderButton.addActionListener(event -> setRankingOrder(true));
        decreasingOrderButton.addActionListener(event -> setRankingOrder(false));
        orderControls.add(increasingOrderButton);
        orderControls.add(decreasingOrderButton);
        rankingHeader.add(orderControls, BorderLayout.CENTER);
        rankedCard.add(rankingHeader, BorderLayout.NORTH);
        rankingPanel.setOpaque(false);
        rankingPanel.setLayout(new BoxLayout(rankingPanel, BoxLayout.Y_AXIS));
        rankedCard.add(rankingPanel, BorderLayout.CENTER);
        comparison.add(unsortedCard);
        comparison.add(rankedCard);
        center.add(comparison, BorderLayout.CENTER);
        panel.add(center, BorderLayout.CENTER);

        JButton newMatchButton = createButton("New match");
        newMatchButton.addActionListener(event -> startNewMatch());
        nextStepButton.addActionListener(event -> goToCountingSort());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        nextStepButton.setVisible(false);
        footer.add(nextStepButton);
        footer.add(newMatchButton);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createPagePanel() {
        JPanel panel = new JPanel(new BorderLayout(18, 16));
        panel.setBackground(BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(28, 32, 24, 32));
        return panel;
    }

    private JPanel createTitle(String heading, String detail) {
        JPanel titlePanel = new JPanel(new GridLayout(2, 1, 0, 7));
        titlePanel.setOpaque(false);
        JLabel headingLabel = createLabel(heading, 26, TEXT);
        headingLabel.setFont(new Font("SansSerif", Font.BOLD, 25));
        JLabel detailLabel = createLabel(detail, 14, MUTED);
        titlePanel.add(headingLabel);
        titlePanel.add(detailLabel);
        return titlePanel;
    }

    private JPanel createCardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(57, 55, 83)),
            BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        return panel;
    }

    private JLabel createLabel(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    private JButton createButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 14));
        button.setBackground(new Color(119, 77, 195));
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    private void styleTextField(JTextField field) {
        field.setFont(new Font("SansSerif", Font.PLAIN, 15));
        field.setForeground(TEXT);
        field.setCaretColor(CYAN);
        field.setBackground(new Color(12, 14, 28));
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(57, 55, 83)),
            BorderFactory.createEmptyBorder(9, 11, 9, 11)));
    }

    private void addPlayer() {
        try {
            QuizLogic.Player player = quiz.addPlayer(playerNameField.getText());
            playerNames.addElement(player.getName());
            playerNameField.setText("");
            playerNameField.requestFocusInWindow();
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                "Unable to add player", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void addRandomPlayers() {
        quiz = new QuizLogic();
        playerNames.clear();
        playerNameField.setText("");
        nextRandomPlayerId = 1;

        int count = random.nextInt(10) + 1;
        for (int i = 0; i < count; i++) {
            String name;
            do {
                name = "Random Player " + nextRandomPlayerId++;
            } while (containsPlayerName(name));
            QuizLogic.Player player = quiz.addPlayer(name);
            playerNames.addElement(player.getName());
        }
        JOptionPane.showMessageDialog(this, "Generated " + count + " random player"
            + (count == 1 ? "." : "s."), "Random players",
            JOptionPane.INFORMATION_MESSAGE);
    }

    private boolean containsPlayerName(String name) {
        for (QuizLogic.Player player : quiz.getPlayers()) {
            if (player.getName().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private void startMatch() {
        startMatch(false);
    }

    private void startRandomQuiz() {
        startMatch(true);
    }

    private void startMatch(boolean randomQuiz) {
        if (quiz.getPlayers().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Add at least one player to start.",
                "No players", JOptionPane.WARNING_MESSAGE);
            return;
        }
        randomQuizTimer.stop();
        this.randomQuiz = randomQuiz;
        currentPlayerIndex = 0;
        currentQuestionIndex = 0;
        showQuestion();
        pauseRandomQuizButton.setVisible(randomQuiz);
        pauseRandomQuizButton.setText("Pause");
        if (randomQuiz) {
            randomQuizTimer.start();
        }
        showCard("quiz");
    }

    private void showQuestion() {
        QuizLogic.Player player = quiz.getPlayers().get(currentPlayerIndex);
        QuizLogic.Question question = quiz.getQuestion(currentQuestionIndex);
        playerProgress.setText(player.getName() + "  |  Player " + (currentPlayerIndex + 1)
            + " of " + quiz.getPlayers().size() + "  |  Question "
            + (currentQuestionIndex + 1) + " of " + QuizLogic.getQuestionCount());
        scoreStatus.setText("Score: " + player.getScore());
        questionPrompt.setText("<html><div style='text-align:center;width:650px'>"
            + escapeHtml(question.getPrompt()) + "</div></html>");
        for (int i = 0; i < answerButtons.length; i++) {
            answerButtons[i].setText(question.getChoice(i));
            answerButtons[i].setEnabled(!randomQuiz);
        }
        answerSubmitted = false;
        feedback.setText("Choose an answer.");
        feedback.setForeground(CYAN);
        continueButton.setText(currentQuestionIndex == QuizLogic.getQuestionCount() - 1
            ? currentPlayerIndex == quiz.getPlayers().size() - 1 ? "Show results" : "Next player"
            : "Next question");
        continueButton.setEnabled(false);
    }

    private void submitAnswer(int choiceIndex) {
        if (answerSubmitted) {
            return;
        }
        QuizLogic.Player player = quiz.getPlayers().get(currentPlayerIndex);
        boolean correct = quiz.submitAnswer(player, currentQuestionIndex, choiceIndex);
        answerSubmitted = true;
        for (JButton button : answerButtons) {
            button.setEnabled(false);
        }
        if (correct) {
            feedback.setText("Correct! +1 point.");
            feedback.setForeground(CYAN);
        } else {
            feedback.setText("Not quite. No point this time.");
            feedback.setForeground(new Color(255, 160, 160));
        }
        scoreStatus.setText("Score: " + player.getScore());
        continueButton.setEnabled(!randomQuiz);
    }

    private void advanceRandomQuiz() {
        if (!randomQuiz || !isDisplayable()) {
            randomQuizTimer.stop();
            return;
        }
        if (answerSubmitted) {
            advanceQuestion();
        } else {
            submitAnswer(random.nextInt(QuizLogic.CHOICE_COUNT));
        }
    }

    private void toggleRandomQuizPause() {
        if (!randomQuiz) {
            return;
        }
        if (randomQuizTimer.isRunning()) {
            randomQuizTimer.stop();
            pauseRandomQuizButton.setText("Resume");
            feedback.setText("Random quiz paused.");
        } else {
            randomQuizTimer.start();
            pauseRandomQuizButton.setText("Pause");
            feedback.setText("Random quiz resumed.");
        }
    }

    private void advanceQuestion() {
        if (currentQuestionIndex + 1 < QuizLogic.getQuestionCount()) {
            currentQuestionIndex++;
        } else if (currentPlayerIndex + 1 < quiz.getPlayers().size()) {
            currentPlayerIndex++;
            currentQuestionIndex = 0;
        } else {
            randomQuizTimer.stop();
            pauseRandomQuizButton.setVisible(false);
            showResults();
            return;
        }
        showQuestion();
    }

    private void showResults() {
        rankedPlayers = quiz.getRankedPlayers(ascendingRanking);
        revealedPlayers = 0;
        bucketPanel.removeAll();
        unsortedPanel.removeAll();
        rankingPanel.removeAll();

        int[] scoreBuckets = new int[QuizLogic.getQuestionCount() + 1];
        for (QuizLogic.Player player : quiz.getPlayers()) {
            scoreBuckets[player.getScore()]++;
            unsortedPanel.add(createResultRow(player.getName(), player.getScore(), null));
        }
        for (int score = scoreBuckets.length - 1; score >= 0; score--) {
            bucketPanel.add(createBucket(score, scoreBuckets[score]));
        }
        rankingPanel.add(createLabel("Revealing sorted players...", 13, MUTED));
        updateRankingOrderButtons();
        nextStepButton.setVisible(false);
        unsortedPanel.revalidate();
        bucketPanel.revalidate();
        showCard("results");
        rankingTimer.restart();
    }

    private void setRankingOrder(boolean ascending) {
        if (ascendingRanking == ascending) {
            return;
        }

        ascendingRanking = ascending;
        rankedPlayers = quiz.getRankedPlayers(ascendingRanking);
        revealedPlayers = 0;
        rankingTimer.stop();
        rankingPanel.removeAll();
        rankingPanel.add(createLabel("Revealing sorted players...", 13, MUTED));
        nextStepButton.setVisible(false);
        nextStepButton.setEnabled(false);
        updateRankingOrderButtons();
        rankingPanel.revalidate();
        rankingPanel.repaint();
        rankingTimer.restart();
    }

    private void updateRankingOrderButtons() {
        Color selected = new Color(51, 125, 145);
        Color unselected = new Color(119, 77, 195);
        increasingOrderButton.setBackground(ascendingRanking ? selected : unselected);
        decreasingOrderButton.setBackground(ascendingRanking ? unselected : selected);
    }

    private void goToCountingSort() {
        int[] scores = new int[quiz.getPlayers().size()];
        for (int i = 0; i < scores.length; i++) {
            scores[i] = quiz.getPlayers().get(i).getScore();
        }
        dispose();
        nextStepAction.accept(scores);
    }

    private JPanel createBucket(int score, int count) {
        JPanel bucket = new JPanel(new BorderLayout(2, 4));
        bucket.setOpaque(false);
        bucket.add(createLabel(Integer.toString(count), 13, TEXT), BorderLayout.NORTH);
        JPanel bar = new JPanel();
        bar.setBackground(count > 0 ? ACCENT : new Color(45, 43, 62));
        int height = count == 0 ? 8 : Math.max(12, Math.min(54, 12 + count * 8));
        bar.setPreferredSize(new Dimension(28, height));
        JPanel barHolder = new JPanel(new BorderLayout());
        barHolder.setOpaque(false);
        barHolder.add(bar, BorderLayout.SOUTH);
        bucket.add(barHolder, BorderLayout.CENTER);
        bucket.add(createLabel(Integer.toString(score), 11, CYAN), BorderLayout.SOUTH);
        bucket.setToolTipText(count + " player(s) scored " + score);
        return bucket;
    }

    private JPanel createResultRow(String name, int score, String rank) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(5, 2, 5, 2));
        String label = rank == null ? name : rank + ".  " + name;
        JLabel nameLabel = createLabel(label, 14, TEXT);
        JLabel scoreLabel = createLabel(score + " / " + QuizLogic.getQuestionCount(), 13, CYAN);
        row.add(nameLabel, BorderLayout.CENTER);
        row.add(scoreLabel, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        return row;
    }

    private void revealNextPlayer() {
        if (revealedPlayers < rankedPlayers.length) {
            rankingPanel.removeAll();
            for (int i = 0; i <= revealedPlayers; i++) {
                QuizLogic.Player ranked = rankedPlayers[i];
                rankingPanel.add(createResultRow(ranked.getName(), ranked.getScore(),
                    Integer.toString(i + 1)));
            }
            if (revealedPlayers + 1 < rankedPlayers.length) {
                rankingPanel.add(Box.createVerticalStrut(8));
            }
            revealedPlayers++;
            rankingPanel.revalidate();
            rankingPanel.repaint();
            if (revealedPlayers == rankedPlayers.length) {
                nextStepButton.setVisible(true);
                nextStepButton.setEnabled(true);
            }
        } else {
            rankingTimer.stop();
        }
    }

    private void startNewMatch() {
        rankingTimer.stop();
        randomQuizTimer.stop();
        randomQuiz = false;
        answerSubmitted = false;
        ascendingRanking = false;
        updateRankingOrderButtons();
        nextStepButton.setVisible(false);
        nextStepButton.setEnabled(false);
        quiz = new QuizLogic();
        playerNames.clear();
        nextRandomPlayerId = 1;
        playerNameField.setText("");
        showCard("setup");
    }

    private void showCard(String name) {
        cardLayout.show(cards, name);
        cards.revalidate();
        cards.repaint();
    }

    private String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new QuizBattleArena().setVisible(true));
    }
}
