import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class Game extends JFrame {
    private static final Color BACKGROUND = new Color(22, 27, 45);
    private static final Color PANEL = new Color(34, 41, 65);
    private static final Color ACCENT = new Color(111, 132, 255);
    private static final Color TEXT = new Color(239, 242, 255);
    private static final Color MUTED = new Color(174, 183, 210);

    private final QuizLogic gameLogic = new QuizLogic();
    private final DefaultListModel<String> playerListModel = new DefaultListModel<>();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardPanel = new JPanel(cardLayout);
    private final JTextField nameField = new JTextField(18);
    private final JButton startButton = new JButton("Start quiz battle");
    private final JLabel turnLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel questionLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel feedbackLabel = new JLabel("Choose an answer, then lock it in.", SwingConstants.CENTER);
    private final ButtonGroup answerGroup = new ButtonGroup();
    private final JRadioButton[] answerButtons = new JRadioButton[QuizLogic.CHOICE_COUNT];
    private final JButton submitButton = new JButton("Lock in answer");
    private final JButton nextButton = new JButton("Next question");
    private final JTextArea resultsArea = new JTextArea();

    private int currentPlayerIndex;
    private int currentQuestionIndex;

    public Game() {
        super("Quiz Battle Arena");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(760, 580));
        setSize(900, 660);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BACKGROUND);
        getContentPane().setLayout(new BorderLayout(18, 18));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(22, 28, 24, 28));

        JLabel title = new JLabel("QUIZ BATTLE ARENA", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 28));
        title.setForeground(TEXT);
        getContentPane().add(title, BorderLayout.NORTH);

        cardPanel.setOpaque(false);
        cardPanel.add(createSetupPanel(), "setup");
        cardPanel.add(createQuizPanel(), "quiz");
        cardPanel.add(createResultsPanel(), "results");
        getContentPane().add(cardPanel, BorderLayout.CENTER);

        startButton.addActionListener(event -> startGame());
    }

    private JPanel createSetupPanel() {
        JPanel panel = createCardPanel();
        panel.setLayout(new BorderLayout(14, 14));

        JLabel intro = createLabel(
            "<html><div style='text-align:center'>Add at least two players, then take turns answering "
                + QuizLogic.getQuestionCount() + " questions each.</div></html>",
            17, MUTED);
        panel.add(intro, BorderLayout.NORTH);

        JPanel entryPanel = new JPanel(new BorderLayout(10, 0));
        entryPanel.setOpaque(false);
        nameField.setFont(new Font("SansSerif", Font.PLAIN, 16));
        nameField.setToolTipText("Enter a player name");
        JButton addButton = createButton("Add player");
        addButton.addActionListener(event -> addPlayer());
        nameField.addActionListener(event -> addPlayer());
        entryPanel.add(nameField, BorderLayout.CENTER);
        entryPanel.add(addButton, BorderLayout.EAST);

        JList<String> playerList = new JList<>(playerListModel);
        playerList.setFont(new Font("SansSerif", Font.PLAIN, 16));
        playerList.setBackground(PANEL);
        playerList.setForeground(TEXT);
        playerList.setSelectionBackground(ACCENT);
        JScrollPane playerScroll = new JScrollPane(playerList);
        playerScroll.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(72, 81, 113)), "Players", 0, 0,
            new Font("SansSerif", Font.BOLD, 14), MUTED));

        JPanel middle = new JPanel(new BorderLayout(12, 12));
        middle.setOpaque(false);
        middle.add(entryPanel, BorderLayout.NORTH);
        middle.add(playerScroll, BorderLayout.CENTER);
        panel.add(middle, BorderLayout.CENTER);

        startButton.setEnabled(false);
        startButton.setFont(new Font("SansSerif", Font.BOLD, 16));
        stylePrimaryButton(startButton);
        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.setOpaque(false);
        JLabel hint = createLabel("Correct answers earn 1 point. Highest score wins!", 14, MUTED);
        hint.setHorizontalAlignment(SwingConstants.CENTER);
        bottom.add(hint, BorderLayout.NORTH);
        bottom.add(startButton, BorderLayout.SOUTH);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createQuizPanel() {
        JPanel panel = createCardPanel();
        panel.setLayout(new BorderLayout(18, 18));

        turnLabel.setFont(new Font("SansSerif", Font.BOLD, 17));
        turnLabel.setForeground(ACCENT);
        questionLabel.setFont(new Font("SansSerif", Font.BOLD, 23));
        questionLabel.setForeground(TEXT);

        JPanel promptPanel = new JPanel(new GridLayout(2, 1, 0, 14));
        promptPanel.setOpaque(false);
        promptPanel.add(turnLabel);
        promptPanel.add(questionLabel);
        panel.add(promptPanel, BorderLayout.NORTH);

        JPanel choices = new JPanel(new GridLayout(4, 1, 8, 8));
        choices.setOpaque(false);
        for (int i = 0; i < answerButtons.length; i++) {
            answerButtons[i] = new JRadioButton();
            answerButtons[i].setFont(new Font("SansSerif", Font.PLAIN, 17));
            answerButtons[i].setForeground(TEXT);
            answerButtons[i].setBackground(PANEL);
            answerButtons[i].setFocusPainted(false);
            answerGroup.add(answerButtons[i]);
            choices.add(answerButtons[i]);
        }
        panel.add(choices, BorderLayout.CENTER);

        feedbackLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        feedbackLabel.setForeground(MUTED);
        submitButton.setFont(new Font("SansSerif", Font.BOLD, 15));
        stylePrimaryButton(submitButton);
        submitButton.addActionListener(event -> submitAnswer());
        nextButton.setFont(new Font("SansSerif", Font.BOLD, 15));
        stylePrimaryButton(nextButton);
        nextButton.setVisible(false);
        nextButton.addActionListener(event -> advanceQuestion());

        JPanel controls = new JPanel(new BorderLayout(10, 10));
        controls.setOpaque(false);
        controls.add(feedbackLabel, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        buttons.add(submitButton);
        buttons.add(nextButton);
        controls.add(buttons, BorderLayout.SOUTH);
        panel.add(controls, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createResultsPanel() {
        JPanel panel = createCardPanel();
        panel.setLayout(new BorderLayout(14, 14));

        JLabel heading = createLabel("FINAL LEADERBOARD", 22, ACCENT);
        heading.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(heading, BorderLayout.NORTH);

        resultsArea.setEditable(false);
        resultsArea.setFont(new Font("Monospaced", Font.PLAIN, 17));
        resultsArea.setForeground(TEXT);
        resultsArea.setBackground(PANEL);
        resultsArea.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        panel.add(resultsArea, BorderLayout.CENTER);

        JButton playAgainButton = createButton("Play again with these players");
        playAgainButton.addActionListener(event -> resetGame());
        panel.add(playAgainButton, BorderLayout.SOUTH);
        return panel;
    }

    private void addPlayer() {
        String name = nameField.getText().trim();
        try {
            QuizLogic.Player player = gameLogic.addPlayer(name);
            playerListModel.addElement(gameLogic.getPlayers().size() + ". " + player.getName());
        } catch (IllegalArgumentException exception) {
            showMessage(exception.getMessage());
            nameField.selectAll();
            nameField.requestFocusInWindow();
            return;
        }
        nameField.setText("");
        startButton.setEnabled(gameLogic.getPlayers().size() >= 2);
        nameField.requestFocusInWindow();
    }

    private void startGame() {
        if (gameLogic.getPlayers().size() < 2) {
            showMessage("Add at least two players to start the battle.");
            return;
        }
        currentPlayerIndex = 0;
        currentQuestionIndex = 0;
        showQuestion();
        cardLayout.show(cardPanel, "quiz");
    }

    private void showQuestion() {
        QuizLogic.Player player = gameLogic.getPlayers().get(currentPlayerIndex);
        QuizLogic.Question question = gameLogic.getQuestion(currentQuestionIndex);
        turnLabel.setText(player.getName() + "  |  Question " + (currentQuestionIndex + 1)
            + " of " + QuizLogic.getQuestionCount() + "  |  Score: " + player.getScore());
        questionLabel.setText("<html><div style='text-align:center;width:600px'>"
            + question.getPrompt() + "</div></html>");

        answerGroup.clearSelection();
        for (int i = 0; i < answerButtons.length; i++) {
            answerButtons[i].setText(question.getChoice(i));
            answerButtons[i].setEnabled(true);
        }
        feedbackLabel.setText("Choose an answer, then lock it in.");
        feedbackLabel.setForeground(MUTED);
        submitButton.setEnabled(true);
        submitButton.setVisible(true);
        nextButton.setVisible(false);
    }

    private void submitAnswer() {
        int selected = -1;
        for (int i = 0; i < answerButtons.length; i++) {
            if (answerButtons[i].isSelected()) {
                selected = i;
                break;
            }
        }
        if (selected < 0) {
            feedbackLabel.setText("Select one answer before continuing.");
            feedbackLabel.setForeground(new Color(255, 196, 99));
            return;
        }

        QuizLogic.Question question = gameLogic.getQuestion(currentQuestionIndex);
        boolean correct = gameLogic.submitAnswer(
            gameLogic.getPlayers().get(currentPlayerIndex), currentQuestionIndex, selected);
        if (correct) {
            feedbackLabel.setText("Correct! +1 point");
            feedbackLabel.setForeground(new Color(112, 225, 163));
        } else {
            feedbackLabel.setText("Not quite. The answer is "
                + question.getChoice(question.getCorrectChoiceIndex()) + ".");
            feedbackLabel.setForeground(new Color(255, 145, 145));
        }
        QuizLogic.Player player = gameLogic.getPlayers().get(currentPlayerIndex);
        turnLabel.setText(player.getName() + "  |  Question "
            + (currentQuestionIndex + 1) + " of " + QuizLogic.getQuestionCount()
            + "  |  Score: " + player.getScore());
        for (JRadioButton answerButton : answerButtons) {
            answerButton.setEnabled(false);
        }
        submitButton.setVisible(false);
        nextButton.setText(currentQuestionIndex == QuizLogic.getQuestionCount() - 1
            && currentPlayerIndex == gameLogic.getPlayers().size() - 1
            ? "View leaderboard" : "Next question");
        nextButton.setVisible(true);
    }

    private void advanceQuestion() {
        currentQuestionIndex++;
        if (currentQuestionIndex >= QuizLogic.getQuestionCount()) {
            currentQuestionIndex = 0;
            currentPlayerIndex++;
        }
        if (currentPlayerIndex >= gameLogic.getPlayers().size()) {
            showResults();
            return;
        }
        showQuestion();
    }

    private void showResults() {
        QuizLogic.Player[] rankedPlayers = gameLogic.getRankedPlayers();
        StringBuilder output = new StringBuilder();
        output.append(String.format("%-6s %-24s %s%n", "RANK", "PLAYER", "SCORE"));
        output.append("------------------------------------------\n");
        for (int i = 0; i < rankedPlayers.length; i++) {
            output.append(String.format("%-6d %-24s %d / %d%n",
                i + 1, rankedPlayers[i].getName(), rankedPlayers[i].getScore(),
                QuizLogic.getQuestionCount()));
        }
        output.append("\nRanked using manually implemented Counting Sort.");
        output.append("\nTime: O(n + k)   Space: O(n + k)");
        resultsArea.setText(output.toString());
        resultsArea.setCaretPosition(0);
        cardLayout.show(cardPanel, "results");
    }

    private void resetGame() {
        gameLogic.resetScores();
        currentPlayerIndex = 0;
        currentQuestionIndex = 0;
        startButton.setEnabled(gameLogic.getPlayers().size() >= 2);
        cardLayout.show(cardPanel, "setup");
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Quiz Battle Arena", JOptionPane.INFORMATION_MESSAGE);
    }

    private static JPanel createCardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(PANEL);
        panel.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        return panel;
    }

    private static JLabel createLabel(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    private static JButton createButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 15));
        stylePrimaryButton(button);
        return button;
    }

    private static void stylePrimaryButton(JButton button) {
        button.setBackground(ACCENT);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Game().setVisible(true));
    }

}
