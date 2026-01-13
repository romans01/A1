package com.wordle.model;

/**
 * Статистика отдельного игрока (сессии).
 */
public class PlayerStats {
    
    private int gamesPlayed;
    private int gamesWon;
    private int totalScore;
    private int currentStreak;  // Текущая серия побед
    private int bestStreak;     // Лучшая серия побед
    private int[] winsByAttempts = new int[6];  // Распределение побед
    
    public void recordWin(int attempts) {
        gamesPlayed++;
        gamesWon++;
        currentStreak++;
        if (currentStreak > bestStreak) {
            bestStreak = currentStreak;
        }
        if (attempts >= 1 && attempts <= 6) {
            winsByAttempts[attempts - 1]++;
            totalScore += calculateScore(attempts);
        }
    }
    
    public void recordLoss() {
        gamesPlayed++;
        currentStreak = 0;
    }
    
    private int calculateScore(int attempts) {
        return switch (attempts) {
            case 1 -> 1000;
            case 2 -> 750;
            case 3 -> 500;
            case 4 -> 300;
            case 5 -> 200;
            case 6 -> 100;
            default -> 0;
        };
    }
    
    public double getWinRate() {
        if (gamesPlayed == 0) return 0;
        return (double) gamesWon / gamesPlayed * 100;
    }
    
    // Getters
    public int getGamesPlayed() { return gamesPlayed; }
    public int getGamesWon() { return gamesWon; }
    public int getTotalScore() { return totalScore; }
    public int getCurrentStreak() { return currentStreak; }
    public int getBestStreak() { return bestStreak; }
    public int[] getWinsByAttempts() { return winsByAttempts; }
}
