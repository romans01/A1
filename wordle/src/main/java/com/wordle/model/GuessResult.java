package com.wordle.model;

import java.util.List;

/**
 * Результат одной попытки угадать слово.
 * Содержит список результатов для каждой буквы.
 */
public class GuessResult {
    
    private String word;
    private List<LetterResult> letters;
    private boolean correct;
    
    public GuessResult(String word, List<LetterResult> letters, boolean correct) {
        this.word = word;
        this.letters = letters;
        this.correct = correct;
    }
    
    public String getWord() {
        return word;
    }
    
    public List<LetterResult> getLetters() {
        return letters;
    }
    
    public boolean isCorrect() {
        return correct;
    }
}
