package com.wordle.model;

/**
 * Результат проверки одной буквы в попытке.
 * Содержит букву и её статус (правильная позиция, есть в слове, отсутствует).
 */
public class LetterResult {
    
    public enum Status {
        CORRECT,   // Зелёный - буква на правильной позиции
        PRESENT,   // Жёлтый - буква есть в слове, но не на этой позиции
        ABSENT     // Серый - буквы нет в слове
    }
    
    private char letter;
    private Status status;
    
    public LetterResult(char letter, Status status) {
        this.letter = letter;
        this.status = status;
    }
    
    public char getLetter() {
        return letter;
    }
    
    public Status getStatus() {
        return status;
    }
}
