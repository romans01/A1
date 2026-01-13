package com.wordle.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Состояние одной игровой сессии.
 * Хранит загаданное слово, историю попыток и статус игры.
 */
public class Game {
    
    public enum GameStatus {
        IN_PROGRESS,
        WON,
        LOST
    }
    
    private static final int MAX_ATTEMPTS = 6;
    
    private String id;
    private String targetWord;
    private String playerId;
    private List<GuessResult> attempts;
    private GameStatus status;
    
    public Game(String id, String targetWord) {
        this.id = id;
        this.targetWord = targetWord.toUpperCase();
        this.attempts = new ArrayList<>();
        this.status = GameStatus.IN_PROGRESS;
    }
    
    public String getPlayerId() {
        return playerId;
    }
    
    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }
    
    public String getId() {
        return id;
    }
    
    public String getTargetWord() {
        return targetWord;
    }
    
    public List<GuessResult> getAttempts() {
        return attempts;
    }
    
    public GameStatus getStatus() {
        return status;
    }
    
    public int getRemainingAttempts() {
        return MAX_ATTEMPTS - attempts.size();
    }
    
    public void addAttempt(GuessResult result) {
        attempts.add(result);
        
        if (result.isCorrect()) {
            status = GameStatus.WON;
        } else if (attempts.size() >= MAX_ATTEMPTS) {
            status = GameStatus.LOST;
        }
    }
    
    public boolean isFinished() {
        return status != GameStatus.IN_PROGRESS;
    }
}
