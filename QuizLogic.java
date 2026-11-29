import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class QuizLogic {
    public static final int CHOICE_COUNT = 4;

    private static final Question[] QUESTIONS = {
        new Question("Which planet is known as the Red Planet?",
            new String[] {"Venus", "Mars", "Jupiter", "Mercury"}, 1),
        new Question("What is the largest ocean on Earth?",
            new String[] {"Atlantic Ocean", "Indian Ocean", "Arctic Ocean", "Pacific Ocean"}, 3),
        new Question("How many sides does a hexagon have?",
            new String[] {"Five", "Six", "Seven", "Eight"}, 1),
        new Question("Which gas do plants absorb from the atmosphere?",
            new String[] {"Oxygen", "Nitrogen", "Carbon dioxide", "Hydrogen"}, 2),
        new Question("What is the closest star to Earth?",
            new String[] {"Sirius", "The Sun", "Polaris", "Proxima Centauri"}, 1)
    };

    private final List<Player> players = new ArrayList<>();

    public Player addPlayer(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter a player name.");
        }

        String cleanName = name.trim();
        for (Player player : players) {
            if (player.getName().equalsIgnoreCase(cleanName)) {
                throw new IllegalArgumentException("That player name is already in the game.");
            }
        }

        Player player = new Player(cleanName);
        players.add(player);
        return player;
    }

    public List<Player> getPlayers() {
        return Collections.unmodifiableList(players);
    }

    public static int getQuestionCount() {
        return QUESTIONS.length;
    }

    public Question getQuestion(int questionIndex) {
        if (questionIndex < 0 || questionIndex >= QUESTIONS.length) {
            throw new IndexOutOfBoundsException("Question index is out of range.");
        }
        return QUESTIONS[questionIndex];
    }

    public boolean submitAnswer(Player player, int questionIndex, int choiceIndex) {
        if (!players.contains(player)) {
            throw new IllegalArgumentException("Player is not part of this game.");
        }
        if (questionIndex < 0 || questionIndex >= QUESTIONS.length) {
            throw new IndexOutOfBoundsException("Question index is out of range.");
        }
        if (choiceIndex < 0 || choiceIndex >= CHOICE_COUNT) {
            throw new IndexOutOfBoundsException("Answer choice is out of range.");
        }
        if (player.answeredQuestions[questionIndex]) {
            throw new IllegalStateException("This player has already answered that question.");
        }

        player.answeredQuestions[questionIndex] = true;
        boolean correct = choiceIndex == QUESTIONS[questionIndex].correctChoiceIndex;
        if (correct) {
            player.score++;
        }
        return correct;
    }

    public Player[] getRankedPlayers() {
        return countingSortByScore(players.toArray(new Player[0]), QUESTIONS.length);
    }

    public void resetScores() {
        for (Player player : players) {
            player.score = 0;
            for (int i = 0; i < player.answeredQuestions.length; i++) {
                player.answeredQuestions[i] = false;
            }
        }
    }

    private static Player[] countingSortByScore(Player[] input, int maxScore) {
        int[] counts = new int[maxScore + 1];
        for (Player player : input) {
            if (player.score < 0 || player.score > maxScore) {
                throw new IllegalArgumentException("Player score is outside the supported range.");
            }
            counts[player.score]++;
        }

        int[] nextPosition = new int[counts.length];
        int position = 0;
        for (int score = maxScore; score >= 0; score--) {
            nextPosition[score] = position;
            position += counts[score];
        }

        Player[] sorted = new Player[input.length];
        for (Player player : input) {
            sorted[nextPosition[player.score]++] = player;
        }
        return sorted;
    }

    public static final class Player {
        private final String name;
        private final boolean[] answeredQuestions = new boolean[QUESTIONS.length];
        private int score;

        private Player(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public int getScore() {
            return score;
        }
    }

    public static final class Question {
        private final String prompt;
        private final String[] choices;
        private final int correctChoiceIndex;

        private Question(String prompt, String[] choices, int correctChoiceIndex) {
            this.prompt = prompt;
            this.choices = choices.clone();
            this.correctChoiceIndex = correctChoiceIndex;
        }

        public String getPrompt() {
            return prompt;
        }

        public String getChoice(int choiceIndex) {
            if (choiceIndex < 0 || choiceIndex >= choices.length) {
                throw new IndexOutOfBoundsException("Answer choice is out of range.");
            }
            return choices[choiceIndex];
        }

        public int getCorrectChoiceIndex() {
            return correctChoiceIndex;
        }
    }
}
