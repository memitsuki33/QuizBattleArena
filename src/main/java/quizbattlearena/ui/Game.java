package quizbattlearena.ui;

import java.awt.BorderLayout;
import java.awt.AlphaComposite;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class Game extends JFrame {
    private static final Color BACKGROUND = new Color(10, 10, 22);
    private static final Color PANEL = new Color(19, 20, 38);
    private static final Color ACCENT = new Color(187, 111, 255);
    private static final Color CYAN = new Color(51, 210, 230);
    private static final Color TEXT = new Color(246, 244, 255);
    private static final Color MUTED = new Color(157, 160, 188);
    private static final int MAX_INPUT_SIZE = 30;
    private static final int MAX_VALUE_RANGE = 100;
    private final Random random = new Random();
    private final Timer animationTimer = new Timer(420, event -> advanceOneStep());

    private final JTextField inputField =
        new JTextField("4, -2, 2, 8, -2, 3, 3, 1", 24);
    private final AnimatedPagePanel pageCards = new AnimatedPagePanel();
    private final JLabel pageIndicator = new JLabel("01  /  04     INPUT ARRAY");
    private final JLabel scoreLabel = new JLabel("COUNTING SORT");
    private final JPanel inputCard = new RoundedPanel(PANEL, 18);
    private final ArrayStrip inputPreview = new ArrayStrip("Original array");
    private final ArrayStrip inputCountStrip = new ArrayStrip("Input array");
    private final ArrayStrip frequencyStrip = new ArrayStrip("Frequency array  |  slot = value", true);
    private final ArrayStrip frequencyPrefixStrip =
        new ArrayStrip("Frequency array  |  slot = value", true);
    private final ArrayStrip cumulativeStrip =
        new ArrayStrip("Cumulative count array  |  slot = value", true);
    private final ArrayStrip inputPlacementStrip = new ArrayStrip("Input array  |  scanned right to left");
    private final ArrayStrip outputFrequencyStrip =
        new ArrayStrip("Frequency array  |  slot = value", true);
    private final ArrayStrip outputCumulativeStrip =
        new ArrayStrip("Cumulative count array  |  slot = value", true);
    private final ArrayStrip outputStrip = new ArrayStrip("Output array  |  index = sorted position");
    private final JLabel statusLabel = new JLabel(
        "Load an array, then use Next step to play the Counting Sort animation.",
        SwingConstants.CENTER);
    private final JButton backButton = createButton("Previous step");
    private final JButton nextButton = createButton("Next step");
    private final JButton playAnimationButton = createButton("Play animation");
    private final JButton resetButton = createButton("Edit array");
    private final JButton addElementsButton = createButton("New array");

    private int[] values;
    private int[] frequencies;
    private int[] frequencyProgress;
    private int[] cumulativeCounts;
    private int[] cumulativeProgress;
    private int[] placementPositions;
    private int[] output;
    private boolean[] outputFilled;
    private int minValue;
    private int phase;
    private int currentPage;
    private int animationIndex;
    private int runningTotal;
    private int highlightedInputIndex = -1;
    private int highlightedFrequencyIndex = -1;
    private int highlightedOutputIndex = -1;
    private int roundNumber;
    private final Deque<StepSnapshot> stepHistory = new ArrayDeque<>();

    public Game() {
        this(null);
    }

    public Game(int[] initialValues) {
        super("Counting Sort Game");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(820, 650));
        setSize(980, 740);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                animationTimer.stop();
            }
        });

        JPanel content = new GlowPanel();
        content.setLayout(new BorderLayout(18, 18));
        content.setBorder(BorderFactory.createEmptyBorder(24, 30, 24, 30));
        setContentPane(content);

        JLabel title = new JLabel("Counting Sort");
        title.setFont(new Font("SansSerif", Font.BOLD, 34));
        title.setForeground(TEXT);
        JPanel heroCopy = new JPanel(new BorderLayout());
        heroCopy.setOpaque(false);
        heroCopy.add(title);
        scoreLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        scoreLabel.setForeground(CYAN);
        heroCopy.add(scoreLabel, BorderLayout.EAST);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(heroCopy, BorderLayout.CENTER);
        content.add(header, BorderLayout.NORTH);

        JPanel workspace = new JPanel(new BorderLayout(14, 14));
        workspace.setOpaque(false);

        JPanel inputControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        inputControls.setOpaque(false);
        JLabel inputLabel = new JLabel("Numbers (comma or space separated):");
        inputLabel.setForeground(MUTED);
        inputField.setFont(new Font("SansSerif", Font.PLAIN, 15));
        inputField.setForeground(TEXT);
        inputField.setCaretColor(CYAN);
        inputField.setBackground(new Color(12, 14, 28));
        inputField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(57, 55, 83)),
            BorderFactory.createEmptyBorder(9, 11, 9, 11)));
        JButton startButton = createButton("Load array");
        startButton.addActionListener(event -> startVisualization());
        inputField.addActionListener(event -> startVisualization());
        inputControls.add(inputLabel);
        inputControls.add(inputField);
        inputControls.add(startButton);
        inputCard.setLayout(new BorderLayout());
        inputCard.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        inputCard.add(inputControls, BorderLayout.CENTER);
        workspace.add(inputCard, BorderLayout.NORTH);

        pageCards.setOpaque(false);
        pageCards.addPage(createPage("01  /  04", "Input array",
            "Counting Sort starts by reading the values in your input.", inputPreview), "input");
        pageCards.addPage(createPage("02  /  04", "Count each value",
            "Each time a value appears, increase its frequency by one.",
            inputCountStrip, frequencyStrip), "frequency");
        pageCards.addPage(createPage("03  /  04", "Build cumulative counts",
            "Add each frequency to the total of all smaller values.",
            frequencyPrefixStrip, cumulativeStrip), "cumulative");
        pageCards.addPage(createPage("04  /  04", "Place values in order",
            "Use the cumulative counts to place values from right to left. All four arrays stay visible.",
            inputPlacementStrip, outputFrequencyStrip, outputCumulativeStrip, outputStrip), "output");
        workspace.add(pageCards, BorderLayout.CENTER);
        JPanel main = new JPanel(new BorderLayout(0, 12));
        main.setOpaque(false);
        pageIndicator.setFont(new Font("SansSerif", Font.BOLD, 11));
        pageIndicator.setForeground(ACCENT);
        main.add(pageIndicator, BorderLayout.NORTH);
        main.add(workspace, BorderLayout.CENTER);
        content.add(main, BorderLayout.CENTER);

        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        statusLabel.setForeground(CYAN);
        statusLabel.setHorizontalAlignment(SwingConstants.LEFT);
        JPanel footer = new RoundedPanel(new Color(17, 18, 34), 18);
        footer.setLayout(new BorderLayout(8, 8));
        footer.setBorder(BorderFactory.createEmptyBorder(13, 16, 13, 16));
        footer.setOpaque(false);
        footer.add(statusLabel, BorderLayout.NORTH);

        JPanel stepControls = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        stepControls.setOpaque(false);
        backButton.setEnabled(false);
        backButton.addActionListener(event -> stepBackward());
        nextButton.setEnabled(false);
        playAnimationButton.setEnabled(false);
        animationTimer.setRepeats(true);
        nextButton.addActionListener(event -> nextStep());
        playAnimationButton.addActionListener(event -> toggleAnimation());
        resetButton.addActionListener(event -> resetVisualization());
        addElementsButton.setVisible(false);
        addElementsButton.addActionListener(event -> startNewPuzzle());
        stepControls.add(backButton);
        stepControls.add(nextButton);
        stepControls.add(playAnimationButton);
        stepControls.add(resetButton);
        stepControls.add(addElementsButton);
        footer.add(stepControls, BorderLayout.SOUTH);
        content.add(footer, BorderLayout.SOUTH);

        showInitialPanels();
        if (initialValues != null) {
            if (initialValues.length == 0 || initialValues.length > MAX_INPUT_SIZE) {
                throw new IllegalArgumentException("Initial array must contain 1 to "
                    + MAX_INPUT_SIZE + " values.");
            }
            inputField.setText(formatValues(initialValues));
            startVisualization();
            scoreLabel.setText("PLAYER SCORES");
            statusLabel.setText(
                "Quiz scores loaded. Select Next step to animate the Counting Sort process.");
        }
    }

    private void startVisualization() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) {
            showError("Enter at least one integer.");
            return;
        }

        String[] parts = text.split("[,\\s]+");
        if (parts.length > MAX_INPUT_SIZE) {
            showError("Enter no more than " + MAX_INPUT_SIZE + " integers.");
            return;
        }

        int[] parsedValues = new int[parts.length];
        try {
            for (int i = 0; i < parts.length; i++) {
                parsedValues[i] = Integer.parseInt(parts[i]);
            }
        } catch (NumberFormatException exception) {
            showError("Use whole numbers separated by commas or spaces.");
            return;
        }

        int smallest = parsedValues[0];
        int largest = parsedValues[0];
        for (int i = 1; i < parsedValues.length; i++) {
            if (parsedValues[i] < smallest) {
                smallest = parsedValues[i];
            }
            if (parsedValues[i] > largest) {
                largest = parsedValues[i];
            }
        }

        long range = (long) largest - smallest + 1;
        if (range > MAX_VALUE_RANGE) {
            showError("For a clear visualization, use values whose range is at most "
                + MAX_VALUE_RANGE + ".");
            return;
        }

        values = parsedValues;
        stepHistory.clear();
        backButton.setEnabled(false);
        minValue = smallest;
        frequencies = new int[(int) range];
        for (int value : values) {
            frequencies[value - minValue]++;
        }
        cumulativeCounts = new int[(int) range];
        for (int i = 0; i < frequencies.length; i++) {
            cumulativeCounts[i] = frequencies[i] + (i == 0 ? 0 : cumulativeCounts[i - 1]);
        }
        frequencyProgress = new int[frequencies.length];
        cumulativeProgress = new int[cumulativeCounts.length];
        placementPositions = null;
        output = new int[values.length];
        outputFilled = new boolean[values.length];
        phase = 0;
        currentPage = 0;
        animationIndex = 0;
        runningTotal = 0;
        highlightedInputIndex = -1;
        highlightedFrequencyIndex = -1;
        highlightedOutputIndex = -1;
        roundNumber++;
        scoreLabel.setText("ARRAY " + roundNumber);

        inputCard.setVisible(false);
        showPlacementContext(true);
        addElementsButton.setVisible(false);
        nextButton.setVisible(true);
        nextButton.setText("Next step");
        playAnimationButton.setVisible(true);
        playAnimationButton.setText("Play animation");
        playAnimationButton.setEnabled(true);
        resetButton.setVisible(true);
        showInitialPanels();
        updatePanels();
        showPage(0, "input");
        statusLabel.setText("Array ready. Use Next step, Previous step, or Play animation to control the sort.");
        nextButton.setEnabled(true);
    }

    private void nextStep() {
        if (values == null || animationTimer.isRunning() || isAnimationComplete()) {
            return;
        }

        advanceOneStep();
    }

    private void toggleAnimation() {
        if (values == null || isAnimationComplete()) {
            return;
        }

        if (animationTimer.isRunning()) {
            animationTimer.stop();
            playAnimationButton.setText("Play animation");
            nextButton.setEnabled(true);
            statusLabel.setText("Animation paused. Use Next step or resume playback.");
        } else {
            playAnimationButton.setText("Pause animation");
            nextButton.setEnabled(false);
            statusLabel.setText("Playing the Counting Sort animation...");
            animationTimer.start();
        }
    }

    private void advanceOneStep() {
        if (phase == 3 && animationIndex < 0) {
            return;
        }
        stepHistory.push(new StepSnapshot(this));
        backButton.setEnabled(true);

        if (phase == 0) {
            phase = 1;
            animationIndex = 0;
            Arrays.fill(frequencyProgress, 0);
            showPage(1, "frequency");
        } else if (phase == 1 && animationIndex >= values.length) {
            phase = 2;
            animationIndex = 0;
            runningTotal = 0;
            Arrays.fill(cumulativeProgress, 0);
            showPage(2, "cumulative");
        } else if (phase == 2 && animationIndex >= cumulativeProgress.length) {
            phase = 3;
            animationIndex = values.length - 1;
            placementPositions = cumulativeCounts.clone();
            output = new int[values.length];
            outputFilled = new boolean[values.length];
            showPage(3, "output");
        }
        highlightedInputIndex = -1;
        highlightedFrequencyIndex = -1;
        highlightedOutputIndex = -1;
        updatePanels();
        animateStep();
    }

    private void animateStep() {
        if (phase == 1) {
            highlightedInputIndex = animationIndex;
            int value = values[animationIndex];
            highlightedFrequencyIndex = value - minValue;
            frequencyProgress[value - minValue]++;
            animationIndex++;
            updatePanels();
            if (animationIndex >= values.length) {
                statusLabel.setText("Frequency counts complete. Next step builds cumulative counts.");
            } else {
                statusLabel.setText("Counted " + animationIndex + " of " + values.length + " values.");
            }
        } else if (phase == 2) {
            int frequencyIndex = animationIndex;
            highlightedFrequencyIndex = frequencyIndex;
            runningTotal += frequencies[frequencyIndex];
            cumulativeProgress[frequencyIndex] = runningTotal;
            animationIndex++;
            updatePanels();
            if (animationIndex >= cumulativeProgress.length) {
                statusLabel.setText("Cumulative counts complete. Next step places the values.");
            } else {
                statusLabel.setText("Built " + animationIndex + " of "
                    + cumulativeProgress.length + " cumulative counts.");
            }
        } else if (phase == 3) {
            highlightedInputIndex = animationIndex;
            int value = values[animationIndex];
            int countIndex = value - minValue;
            highlightedFrequencyIndex = countIndex;
            int outputIndex = --placementPositions[countIndex];
            cumulativeProgress[countIndex]--;
            output[outputIndex] = value;
            outputFilled[outputIndex] = true;
            highlightedOutputIndex = outputIndex;
            animationIndex--;
            updatePanels();
            if (animationIndex < 0) {
                finishAnimation();
            } else {
                int placedCount = values.length - 1 - animationIndex;
                statusLabel.setText("Placed " + placedCount + " of " + values.length + " values.");
            }
        }
    }

    private void stepBackward() {
        if (stepHistory.isEmpty()) {
            return;
        }
        if (animationTimer.isRunning()) {
            animationTimer.stop();
            playAnimationButton.setText("Play animation");
        }

        StepSnapshot previous = stepHistory.pop();
        phase = previous.phase;
        currentPage = previous.currentPage;
        animationIndex = previous.animationIndex;
        runningTotal = previous.runningTotal;
        frequencyProgress = previous.frequencyProgress;
        cumulativeProgress = previous.cumulativeProgress;
        placementPositions = previous.placementPositions;
        output = previous.output;
        outputFilled = previous.outputFilled;
        highlightedInputIndex = previous.highlightedInputIndex;
        highlightedFrequencyIndex = previous.highlightedFrequencyIndex;
        highlightedOutputIndex = previous.highlightedOutputIndex;

        String[] pageNames = {"input", "frequency", "cumulative", "output"};
        showPage(currentPage, pageNames[currentPage]);
        updatePanels();
        backButton.setEnabled(!stepHistory.isEmpty());
        nextButton.setEnabled(!isAnimationComplete());
        playAnimationButton.setEnabled(!isAnimationComplete());
        playAnimationButton.setText("Play animation");
        addElementsButton.setVisible(false);
        statusLabel.setText("Stepped back. Continue with Next step or Play animation.");
    }

    private void finishAnimation() {
        animationTimer.stop();
        highlightedInputIndex = -1;
        highlightedFrequencyIndex = -1;
        highlightedOutputIndex = -1;
        updatePanels();
        statusLabel.setText("Sorted! The Counting Sort animation is complete.");
        nextButton.setEnabled(false);
        playAnimationButton.setEnabled(false);
        playAnimationButton.setText("Animation complete");
        addElementsButton.setVisible(true);
    }

    private boolean isAnimationComplete() {
        return phase == 3 && animationIndex < 0;
    }

    private String formatValues(int[] values) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(values[i]);
        }
        return text.toString();
    }

    private void startNewPuzzle() {
        int[] puzzle = new int[8];
        for (int i = 0; i < puzzle.length; i++) {
            puzzle[i] = random.nextInt(9) - 3;
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < puzzle.length; i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(puzzle[i]);
        }
        inputField.setText(text.toString());
        startVisualization();
    }

    private void resetVisualization() {
        animationTimer.stop();
        stepHistory.clear();
        values = null;
        frequencies = null;
        frequencyProgress = null;
        cumulativeCounts = null;
        cumulativeProgress = null;
        placementPositions = null;
        output = null;
        outputFilled = null;
        phase = 0;
        currentPage = 0;
        animationIndex = 0;
        runningTotal = 0;
        highlightedInputIndex = -1;
        highlightedFrequencyIndex = -1;
        highlightedOutputIndex = -1;
        inputCard.setVisible(true);
        showPlacementContext(true);
        nextButton.setVisible(true);
        nextButton.setText("Next step");
        nextButton.setEnabled(false);
        backButton.setEnabled(false);
        playAnimationButton.setVisible(true);
        playAnimationButton.setText("Play animation");
        playAnimationButton.setEnabled(false);
        resetButton.setVisible(true);
        addElementsButton.setVisible(false);
        showInitialPanels();
        showPage(0, "input");
        statusLabel.setText("Load an array, then use Next step to play the Counting Sort animation.");
    }

    private void updatePanels() {
        inputPreview.setArray(values, 0, null, -1);
        inputCountStrip.setArray(values, 0, null,
            phase == 1 ? highlightedInputIndex : -1);
        frequencyStrip.setArray(phase >= 1 ? frequencyProgress : null, minValue, null,
            phase == 1 ? highlightedFrequencyIndex : -1);
        frequencyPrefixStrip.setArray(phase >= 2 ? frequencyProgress : null, minValue, null,
            phase == 2 ? highlightedFrequencyIndex : -1);
        cumulativeStrip.setArray(phase >= 2 ? cumulativeProgress : null, minValue, null,
            phase == 2 ? highlightedFrequencyIndex : -1);
        inputPlacementStrip.setArray(values, 0, null,
            phase == 3 ? highlightedInputIndex : -1);
        outputFrequencyStrip.setArray(phase >= 3 ? frequencyProgress : null, minValue, null, -1);
        outputCumulativeStrip.setArray(phase >= 3 ? cumulativeProgress : null, minValue, null,
            phase == 3 ? highlightedFrequencyIndex : -1);
        outputStrip.setArray(phase >= 3 ? output : null, 0, outputFilled,
            phase == 3 ? highlightedOutputIndex : -1);
    }

    private void showInitialPanels() {
        inputPreview.setArray(null, 0, null, -1);
        inputCountStrip.setArray(null, 0, null, -1);
        frequencyStrip.setArray(null, 0, null, -1);
        frequencyPrefixStrip.setArray(null, 0, null, -1);
        cumulativeStrip.setArray(null, 0, null, -1);
        inputPlacementStrip.setArray(null, 0, null, -1);
        outputFrequencyStrip.setArray(null, 0, null, -1);
        outputCumulativeStrip.setArray(null, 0, null, -1);
        outputStrip.setArray(null, 0, null, -1);
    }

    private void showPage(int page, String cardName) {
        currentPage = page;
        pageCards.showPage(cardName);
        String[] names = {"INPUT ARRAY", "FREQUENCY ARRAY", "CUMULATIVE ARRAY", "OUTPUT ARRAY"};
        pageIndicator.setText(String.format("%02d  /  04     %s", page + 1, names[page]));
        pageCards.revalidate();
        pageCards.repaint();
    }

    private void showPlacementContext(boolean visible) {
        java.awt.Container arrayList = outputStrip.getParent();
        if (arrayList == null) {
            return;
        }
        if (visible && inputPlacementStrip.getParent() != arrayList) {
            arrayList.add(inputPlacementStrip, 0);
        } else if (!visible && inputPlacementStrip.getParent() == arrayList) {
            arrayList.remove(inputPlacementStrip);
        }
        arrayList.revalidate();
        arrayList.repaint();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Invalid input", JOptionPane.WARNING_MESSAGE);
    }

    private static JPanel createPage(String step, String title, String description,
        ArrayStrip... arrays) {
        JPanel panel = new JPanel(new BorderLayout(8, 14));
        panel.setOpaque(false);

        JLabel stepLabel = new JLabel(step + "   •   COUNTING SORT");
        stepLabel.setFont(new Font("SansSerif", Font.BOLD, 10));
        stepLabel.setForeground(CYAN);
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("SansSerif", Font.BOLD, 23));
        heading.setForeground(TEXT);
        JLabel detail = new JLabel(description);
        detail.setFont(new Font("SansSerif", Font.PLAIN, 13));
        detail.setForeground(MUTED);
        JPanel pageHeader = new JPanel(new GridLayout(3, 1, 0, 5));
        pageHeader.setOpaque(false);
        pageHeader.add(stepLabel);
        pageHeader.add(heading);
        pageHeader.add(detail);
        panel.add(pageHeader, BorderLayout.NORTH);

        JPanel arrayList = new JPanel();
        arrayList.setLayout(new javax.swing.BoxLayout(arrayList, javax.swing.BoxLayout.Y_AXIS));
        arrayList.setOpaque(false);
        for (int i = 0; i < arrays.length; i++) {
            arrays[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            arrayList.add(arrays[i]);
            if (i < arrays.length - 1) {
                arrayList.add(javax.swing.Box.createVerticalStrut(18));
            }
        }
        panel.add(arrayList, BorderLayout.CENTER);
        return panel;
    }

    private static JButton createButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 14));
        button.setBackground(new Color(119, 77, 195));
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    private static final class StepSnapshot {
        private final int phase;
        private final int currentPage;
        private final int animationIndex;
        private final int runningTotal;
        private final int[] frequencyProgress;
        private final int[] cumulativeProgress;
        private final int[] placementPositions;
        private final int[] output;
        private final boolean[] outputFilled;
        private final int highlightedInputIndex;
        private final int highlightedFrequencyIndex;
        private final int highlightedOutputIndex;

        StepSnapshot(Game game) {
            phase = game.phase;
            currentPage = game.currentPage;
            animationIndex = game.animationIndex;
            runningTotal = game.runningTotal;
            frequencyProgress = game.frequencyProgress.clone();
            cumulativeProgress = game.cumulativeProgress.clone();
            placementPositions = game.placementPositions == null
                ? null : game.placementPositions.clone();
            output = game.output.clone();
            outputFilled = game.outputFilled.clone();
            highlightedInputIndex = game.highlightedInputIndex;
            highlightedFrequencyIndex = game.highlightedFrequencyIndex;
            highlightedOutputIndex = game.highlightedOutputIndex;
        }
    }

    private static class RoundedPanel extends JPanel {
        private final Color fill;
        private final int radius;

        RoundedPanel(Color fill, int radius) {
            this.fill = fill;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g.setColor(new Color(119, 96, 156, 75));
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class ArrayStrip extends JPanel {
        private final boolean valuesAsLabels;
        private final JPanel cells = new JPanel(new GridLayout(0, 8, 8, 8));
        private int arrayLength;

        ArrayStrip(String title) {
            this(title, false);
        }

        ArrayStrip(String title, boolean valuesAsLabels) {
            this.valuesAsLabels = valuesAsLabels;
            setOpaque(false);
            setLayout(new BorderLayout(0, 8));

            JLabel heading = new JLabel(title);
            heading.setFont(new Font("SansSerif", Font.BOLD, 12));
            heading.setForeground(MUTED);
            add(heading, BorderLayout.NORTH);

            cells.setOpaque(false);
            add(cells, BorderLayout.CENTER);
        }

        void setArray(int[] data, int firstLabel, boolean[] visible, int highlightedIndex) {
            cells.removeAll();
            arrayLength = data == null ? 0 : data.length;
            if (data == null || data.length == 0) {
                JLabel empty = new JLabel("Visual array will appear here");
                empty.setFont(new Font("SansSerif", Font.ITALIC, 13));
                empty.setForeground(MUTED);
                cells.setLayout(new BorderLayout());
                cells.add(empty, BorderLayout.CENTER);
            } else {
                int columns = calculateColumns(arrayLength);
                cells.setLayout(new GridLayout(0, columns, 6, 6));
                for (int i = 0; i < data.length; i++) {
                    boolean isVisible = visible == null || visible[i];
                    String label = valuesAsLabels
                        ? Integer.toString(firstLabel + i) : Integer.toString(i);
                    String value = isVisible ? Integer.toString(data[i]) : "·";
                    Color cellColor = i == highlightedIndex
                        ? new Color(71, 48, 105) : new Color(26, 27, 48);
                    Color borderColor = i == highlightedIndex ? ACCENT : new Color(55, 53, 78);

                    RoundedPanel cell = new RoundedPanel(cellColor, 12);
                    cell.setLayout(new BorderLayout(0, 4));
                    cell.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(borderColor),
                        BorderFactory.createEmptyBorder(3, 4, 3, 4)));
                    JLabel indexLabel = new JLabel(label, SwingConstants.CENTER);
                    indexLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
                    indexLabel.setForeground(CYAN);
                    JLabel valueLabel = new JLabel(value, SwingConstants.CENTER);
                    valueLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
                    valueLabel.setForeground(isVisible ? TEXT : MUTED);
                    cell.add(indexLabel, BorderLayout.NORTH);
                    cell.add(valueLabel, BorderLayout.CENTER);
                    cell.setPreferredSize(new Dimension(52, 38));
                    cells.add(cell);
                }
            }
            cells.revalidate();
            cells.repaint();
        }

        @Override
        public void doLayout() {
            super.doLayout();
            if (arrayLength > 0) {
                int columns = calculateColumns(arrayLength);
                GridLayout grid = (GridLayout) cells.getLayout();
                if (grid.getColumns() != columns) {
                    cells.setLayout(new GridLayout(0, columns, 6, 6));
                    cells.revalidate();
                }
            }
        }

        private int calculateColumns(int itemCount) {
            int width = getWidth() > 0 ? getWidth() : 640;
            return Math.max(1, Math.min(itemCount, Math.max(8, width / 56)));
        }
    }

    private static final class AnimatedPagePanel extends JPanel {
        private final CardLayout layout = new CardLayout();
        private final Map<String, Component> pages = new HashMap<>();
        private final Timer transitionTimer = new Timer(16, event -> advanceTransition());
        private Component activePage;
        private BufferedImage previousPageImage;
        private float transitionProgress = 1.0f;

        AnimatedPagePanel() {
            setLayout(layout);
            setOpaque(false);
        }

        void addPage(Component page, String name) {
            pages.put(name, page);
            add(page, name);
        }

        void showPage(String name) {
            Component nextPage = pages.get(name);
            if (nextPage == null) {
                throw new IllegalArgumentException("Unknown visualization page: " + name);
            }
            if (activePage == nextPage) {
                return;
            }

            transitionTimer.stop();
            previousPageImage = snapshotActivePage();
            layout.show(this, name);
            activePage = nextPage;
            if (previousPageImage == null) {
                transitionProgress = 1.0f;
                previousPageImage = null;
            } else {
                transitionProgress = 0.0f;
                transitionTimer.restart();
            }
            revalidate();
            repaint();
        }

        private BufferedImage snapshotActivePage() {
            if (activePage == null || getWidth() <= 0 || getHeight() <= 0) {
                return null;
            }
            activePage.setSize(getSize());
            activePage.doLayout();
            BufferedImage image = new BufferedImage(
                getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = image.createGraphics();
            activePage.printAll(graphics);
            graphics.dispose();
            return image;
        }

        private void advanceTransition() {
            transitionProgress = Math.min(1.0f, transitionProgress + 0.08f);
            if (transitionProgress >= 1.0f) {
                transitionTimer.stop();
                previousPageImage = null;
            }
            repaint();
        }

        @Override
        protected void paintChildren(Graphics graphics) {
            super.paintChildren(graphics);
            if (previousPageImage == null || transitionProgress >= 1.0f) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            float opacity = 1.0f - transitionProgress;
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacity));
            int offset = (int) (-36 * transitionProgress);
            g.drawImage(previousPageImage, offset, 0, getWidth(), getHeight(), null);
            g.dispose();
        }
    }

    private static final class GlowPanel extends JPanel {
        GlowPanel() {
            setOpaque(true);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, new Color(17, 13, 35),
                getWidth(), getHeight(), BACKGROUND));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(new Color(155, 77, 255, 18));
            g.fillOval(getWidth() - 300, -170, 400, 400);
            g.setColor(new Color(35, 205, 230, 12));
            g.fillOval(-180, getHeight() - 250, 380, 380);
            g.setColor(new Color(177, 115, 226, 22));
            g.drawLine(0, 20, getWidth(), 20);
            g.dispose();
        }
    }

    public static void main(String[] args) {
        MainMenu.main(args);
    }
}
