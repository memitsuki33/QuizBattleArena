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
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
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

    private final JTextField inputField =
        new JTextField("4, -2, 2, 8, -2, 3, 3, 1", 24);
    private final AnimatedPagePanel pageCards = new AnimatedPagePanel();
    private final JLabel pageIndicator = new JLabel("01  /  04     INPUT ARRAY");
    private final JPanel inputCard = new RoundedPanel(PANEL, 18);
    private final ArrayStrip inputPreview = new ArrayStrip("Original array");
    private final ArrayStrip inputCountStrip = new ArrayStrip("Input array");
    private final ArrayStrip frequencyStrip = new ArrayStrip("Frequency array  |  slot = value", true);
    private final ArrayStrip frequencyPrefixStrip =
        new ArrayStrip("Frequency array  |  slot = value", true);
    private final ArrayStrip cumulativeStrip =
        new ArrayStrip("Cumulative count array  |  slot = value", true);
    private final ArrayStrip inputPlacementStrip = new ArrayStrip("Input array  |  scanned right to left");
    private final ArrayStrip outputStrip = new ArrayStrip("Output array  |  index = sorted position");
    private final JLabel statusLabel = new JLabel(
        "Enter integers, then select Visualize sort.", SwingConstants.CENTER);
    private final JButton nextButton = createButton("Next step");
    private final JButton runButton = createButton("Play animation");
    private final JButton resetButton = createButton("Reset");
    private final JButton addElementsButton = createButton("Add new elements");
    private final Timer animationTimer = new Timer(650, event -> advanceStep());

    private int[] values;
    private int[] frequencies;
    private int[] cumulativeCounts;
    private int[] output;
    private boolean[] outputFilled;
    private int minValue;
    private int countIndex;
    private int prefixIndex;
    private int outputIndex;
    private int phase;
    private int highlightedOutputIndex = -1;
    private int highlightedCountIndex = -1;
    private int highlightedPrefixIndex = -1;
    private int highlightedInputIndex = -1;
    private int currentPage;

    public Game() {
        super("Counting Sort Visualizer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(820, 650));
        setSize(980, 740);
        setLocationRelativeTo(null);

        JPanel content = new GlowPanel();
        content.setLayout(new BorderLayout(18, 18));
        content.setBorder(BorderFactory.createEmptyBorder(24, 30, 24, 30));
        setContentPane(content);

        JLabel title = new JLabel("Counting Sort");
        title.setFont(new Font("SansSerif", Font.BOLD, 34));
        title.setForeground(TEXT);
        JPanel heroCopy = new JPanel(new GridLayout(1, 1));
        heroCopy.setOpaque(false);
        heroCopy.add(title);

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
        JButton visualizeButton = createButton("Visualize sort");
        visualizeButton.addActionListener(event -> startVisualization());
        inputField.addActionListener(event -> startVisualization());
        inputControls.add(inputLabel);
        inputControls.add(inputField);
        inputControls.add(visualizeButton);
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
            "Scan the input from right to left and place each value at its sorted position.",
            inputPlacementStrip, outputStrip), "output");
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
        nextButton.setEnabled(false);
        runButton.setEnabled(false);
        nextButton.setText("Start counting");
        nextButton.addActionListener(event -> stepOnce());
        runButton.addActionListener(event -> toggleAnimation());
        resetButton.addActionListener(event -> resetVisualization());
        addElementsButton.setVisible(false);
        addElementsButton.addActionListener(event -> resetVisualization());
        stepControls.add(nextButton);
        stepControls.add(runButton);
        stepControls.add(resetButton);
        stepControls.add(addElementsButton);
        footer.add(stepControls, BorderLayout.SOUTH);
        content.add(footer, BorderLayout.SOUTH);

        showInitialPanels();
    }

    private void startVisualization() {
        animationTimer.stop();
        runButton.setText("Play animation");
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
        minValue = smallest;
        frequencies = new int[(int) range];
        cumulativeCounts = new int[(int) range];
        output = new int[values.length];
        outputFilled = new boolean[values.length];
        countIndex = 0;
        prefixIndex = 1;
        outputIndex = values.length - 1;
        highlightedOutputIndex = -1;
        highlightedCountIndex = -1;
        highlightedPrefixIndex = -1;
        highlightedInputIndex = -1;
        phase = 0;
        currentPage = 0;

        inputCard.setVisible(false);
        showPlacementContext(true);
        addElementsButton.setVisible(false);
        nextButton.setVisible(true);
        runButton.setVisible(true);
        resetButton.setVisible(true);
        showInitialPanels();
        updatePanels();
        showPage(0, "input");
        statusLabel.setText("Input ready. Start counting to build the frequency array.");
        nextButton.setEnabled(true);
        nextButton.setText("Start counting");
        runButton.setEnabled(true);
    }

    private void advanceStep() {
        if (values == null || phase >= 3) {
            return;
        }

        if (phase == 0) {
            if (countIndex < values.length) {
                if (currentPage == 0) {
                    showPage(1, "frequency");
                }
                int value = values[countIndex];
                highlightedCountIndex = value - minValue;
                frequencies[value - minValue]++;
                countIndex++;
                updatePanels();
                nextButton.setText("Next count");
                if (countIndex == values.length) {
                    statusLabel.setText("All frequencies counted. Next, build cumulative counts.");
                } else {
                    statusLabel.setText("Counted " + value + ": frequency[" + value + "] is now "
                        + frequencies[value - minValue] + ".");
                }
                return;
            }
            cumulativeCounts = frequencies.clone();
            phase = 1;
            prefixIndex = 1;
            showPage(2, "cumulative");
            updatePanels();
            nextButton.setText("Build cumulative");
            statusLabel.setText("Step 2: Add each count to the total of all smaller values.");
            return;
        }

        if (phase == 1) {
            if (prefixIndex < cumulativeCounts.length) {
                highlightedPrefixIndex = prefixIndex;
                cumulativeCounts[prefixIndex] += cumulativeCounts[prefixIndex - 1];
                int value = minValue + prefixIndex;
                prefixIndex++;
                updatePanels();
                nextButton.setText("Next cumulative");
                if (prefixIndex == cumulativeCounts.length) {
                    statusLabel.setText("Cumulative counts are ready. Next, place values from right to left.");
                } else {
                    statusLabel.setText("Cumulative count for " + value + " is "
                        + cumulativeCounts[value - minValue] + ".");
                }
                return;
            }
            phase = 2;
            outputIndex = values.length - 1;
            showPage(3, "output");
            nextButton.setText("Place next value");
            updatePanels();
            statusLabel.setText("Step 3: Place each input value into its sorted position, right to left.");
            return;
        }

        int value = values[outputIndex];
        int countIndexForValue = value - minValue;
        int position = cumulativeCounts[countIndexForValue] - 1;
        output[position] = value;
        outputFilled[position] = true;
        cumulativeCounts[countIndexForValue]--;
        highlightedInputIndex = outputIndex;
        outputIndex--;
        highlightedOutputIndex = position;
        updatePanels();

        if (outputIndex < 0) {
            phase = 3;
            animationTimer.stop();
            nextButton.setEnabled(false);
            runButton.setEnabled(false);
            nextButton.setText("Sorting complete");
            runButton.setText("Play animation");
            showPlacementContext(false);
            nextButton.setVisible(false);
            runButton.setVisible(false);
            resetButton.setVisible(false);
            addElementsButton.setVisible(true);
            statusLabel.setText("Done! The output array is sorted. Counting Sort takes O(n + k) time.");
        } else {
            nextButton.setText("Place next value");
            statusLabel.setText("Placed " + value + " at output index " + position
                + "; its remaining count is " + cumulativeCounts[countIndexForValue] + ".");
        }
    }

    private void stepOnce() {
        if (animationTimer.isRunning()) {
            animationTimer.stop();
            runButton.setText("Resume animation");
        }
        advanceStep();
    }

    private void toggleAnimation() {
        if (animationTimer.isRunning()) {
            animationTimer.stop();
            runButton.setText("Resume animation");
            statusLabel.setText("Animation paused. Select Next step or resume when ready.");
        } else if (values != null && phase < 3) {
            animationTimer.start();
            runButton.setText("Pause animation");
            statusLabel.setText("Animation running. Select Pause animation to stop.");
        }
    }

    private void resetVisualization() {
        animationTimer.stop();
        values = null;
        frequencies = null;
        cumulativeCounts = null;
        output = null;
        outputFilled = null;
        phase = 0;
        highlightedOutputIndex = -1;
        highlightedCountIndex = -1;
        highlightedPrefixIndex = -1;
        highlightedInputIndex = -1;
        currentPage = 0;
        inputCard.setVisible(true);
        showPlacementContext(true);
        nextButton.setVisible(true);
        runButton.setVisible(true);
        resetButton.setVisible(true);
        addElementsButton.setVisible(false);
        showInitialPanels();
        showPage(0, "input");
        statusLabel.setText("Enter integers, then select Visualize sort.");
        nextButton.setEnabled(false);
        nextButton.setText("Start counting");
        runButton.setEnabled(false);
        runButton.setText("Play animation");
    }

    private void updatePanels() {
        inputPreview.setArray(values, 0, null, -1);
        inputCountStrip.setArray(values, 0, null, countIndex > 0 ? countIndex - 1 : -1);
        frequencyStrip.setArray(frequencies, minValue, null, highlightedCountIndex);
        frequencyPrefixStrip.setArray(frequencies, minValue, null, -1);
        cumulativeStrip.setArray(cumulativeCounts, minValue, null, highlightedPrefixIndex);
        inputPlacementStrip.setArray(values, 0, null, highlightedInputIndex);
        outputStrip.setArray(output, 0, outputFilled, highlightedOutputIndex);
    }

    private void showInitialPanels() {
        inputPreview.setArray(null, 0, null, -1);
        inputCountStrip.setArray(null, 0, null, -1);
        frequencyStrip.setArray(null, 0, null, -1);
        frequencyPrefixStrip.setArray(null, 0, null, -1);
        cumulativeStrip.setArray(null, 0, null, -1);
        inputPlacementStrip.setArray(null, 0, null, -1);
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
                    indexLabel.setFont(new Font("SansSerif", Font.PLAIN, 9));
                    indexLabel.setForeground(CYAN);
                    JLabel valueLabel = new JLabel(value, SwingConstants.CENTER);
                    valueLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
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
        SwingUtilities.invokeLater(() -> new Game().setVisible(true));
    }
}
