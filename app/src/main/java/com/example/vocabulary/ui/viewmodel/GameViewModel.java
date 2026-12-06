package com.example.vocabulary.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.vocabulary.data.VocabularyRepository;
import com.example.vocabulary.data.model.VocabularyItem;
import com.example.vocabulary.ui.util.StreakManager;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class GameViewModel extends AndroidViewModel {

    private final VocabularyRepository repository;
    private final Random random = new Random();

    private final List<VocabularyItem> shuffledWords = new ArrayList<>();
    private List<String> currentValidAnswers = new ArrayList<>();
    private int currentIndex = 0;
    private int score = 0;
    private int streak = 0;
    private boolean reverseMode = false;

    private final MutableLiveData<VocabularyItem> currentWord = new MutableLiveData<>();
    private final MutableLiveData<String> promptText = new MutableLiveData<>("");
    private final MutableLiveData<Boolean> isReverseModeLiveData = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> currentWordNumber = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> totalWords = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> scoreLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> streakLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<Boolean> isAnswerChecked = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> isCorrect = new MutableLiveData<>(false);
    private final MutableLiveData<String> correctAnswer = new MutableLiveData<>("");
    private final MutableLiveData<Boolean> isGameFinished = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> dailyGoalCompletedStreak = new MutableLiveData<>(null);

    public GameViewModel(@NonNull Application application) {
        super(application);
        this.repository = new VocabularyRepository(application);
    }

    public void loadAndStartGame(long listId, boolean reverseMode) {
        this.reverseMode = reverseMode;
        this.isReverseModeLiveData.setValue(reverseMode);

        repository.getItemsForListSync(listId, words -> {
            shuffledWords.clear();
            if (words == null || words.isEmpty()) {
                isGameFinished.setValue(true);
                totalWords.setValue(0);
                return;
            }

            shuffledWords.addAll(words);
            // Embaralha as palavras da lista
            Collections.shuffle(shuffledWords);

            currentIndex = 0;
            score = 0;
            streak = 0;
            isGameFinished.setValue(false);
            totalWords.setValue(shuffledWords.size());

            showCurrentWord();
        });
    }

    private void showCurrentWord() {
        if (currentIndex < shuffledWords.size()) {
            VocabularyItem word = shuffledWords.get(currentIndex);
            currentWord.setValue(word);
            currentWordNumber.setValue(currentIndex + 1);
            scoreLiveData.setValue(score);
            streakLiveData.setValue(streak);
            isAnswerChecked.setValue(false);
            isCorrect.setValue(false);

            if (reverseMode) {
                // Modo invertido: exibe apenas 1 dos textos associados e espera o texto principal
                List<String> associations = word.buildAssociationsList();
                String chosenPrompt = associations.isEmpty()
                        ? word.getAssociationText()
                        : associations.get(random.nextInt(associations.size()));
                promptText.setValue(chosenPrompt);
                currentValidAnswers = Collections.singletonList(word.getPrimaryText());
                correctAnswer.setValue(word.getPrimaryText());
            } else {
                // Modo padrão: exibe o texto principal e aceita qualquer um dos associados cadastrados
                promptText.setValue(word.getPrimaryText());
                currentValidAnswers = word.buildAssociationsList();
                correctAnswer.setValue(word.formatAssociations(" / "));
            }
        } else {
            isGameFinished.setValue(true);
        }
    }

    public void checkAnswer(String userInput) {
        VocabularyItem word = currentWord.getValue();
        if (word == null || Boolean.TRUE.equals(isAnswerChecked.getValue())) {
            return;
        }

        String cleanedInput = userInput == null ? "" : userInput.trim().toLowerCase();
        String normInput = stripAccents(cleanedInput);

        boolean match = false;
        if (!cleanedInput.isEmpty()) {
            for (String candidate : currentValidAnswers) {
                if (candidate == null) continue;
                String cleanedTarget = candidate.trim().toLowerCase();
                if (cleanedInput.equals(cleanedTarget)) {
                    match = true;
                    break;
                }
                String normTarget = stripAccents(cleanedTarget);
                if (!normInput.isEmpty() && normInput.equals(normTarget)) {
                    match = true;
                    break;
                }
            }
        }

        if (match) {
            score++;
            streak++;
            StreakManager.StreakStatus status = StreakManager.recordCorrectWord(getApplication());
            if (status.goalJustCompleted) {
                dailyGoalCompletedStreak.setValue(status.streakDays);
            }
        } else {
            streak = 0;
        }

        scoreLiveData.setValue(score);
        streakLiveData.setValue(streak);
        isCorrect.setValue(match);
        isAnswerChecked.setValue(true);

        // Atualiza métrica no banco de dados em segundo plano
        repository.recordReviewResult(word.getId(), match);
    }

    public void consumeDailyGoalCompleted() {
        dailyGoalCompletedStreak.setValue(null);
    }

    private String stripAccents(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    public void nextWord() {
        currentIndex++;
        showCurrentWord();
    }

    public boolean isReverseMode() {
        return reverseMode;
    }

    // Getters para a Activity observar
    public LiveData<VocabularyItem> getCurrentWord() { return currentWord; }
    public LiveData<String> getPromptText() { return promptText; }
    public LiveData<Boolean> getIsReverseMode() { return isReverseModeLiveData; }
    public LiveData<Integer> getCurrentWordNumber() { return currentWordNumber; }
    public LiveData<Integer> getTotalWords() { return totalWords; }
    public LiveData<Integer> getScoreLiveData() { return scoreLiveData; }
    public LiveData<Integer> getStreakLiveData() { return streakLiveData; }
    public LiveData<Boolean> getIsAnswerChecked() { return isAnswerChecked; }
    public LiveData<Boolean> getIsCorrect() { return isCorrect; }
    public LiveData<String> getCorrectAnswer() { return correctAnswer; }
    public LiveData<Boolean> getIsGameFinished() { return isGameFinished; }
    public LiveData<Integer> getDailyGoalCompletedStreak() { return dailyGoalCompletedStreak; }
}
