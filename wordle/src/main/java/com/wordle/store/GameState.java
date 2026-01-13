package com.wordle.store;

/**
 * Компактное состояние игры для хранения в памяти.
 * Оптимизировано для минимального потребления памяти (~56 байт на игру).
 * Позволяет держать 1М+ игр в 8-16GB RAM.
 */
public final class GameState {
    
    public static final byte STATUS_IN_PROGRESS = 0;
    public static final byte STATUS_WON = 1;
    public static final byte STATUS_LOST = 2;
    
    public static final int MAX_ATTEMPTS = 6;
    
    // 8 bytes - уникальный ID игры
    private final long gameId;
    
    // 8 bytes - ID игрока
    private long playerId;
    
    // 4 bytes - индекс слова в словаре (вместо String)
    private final int targetWordIndex;
    
    // 1 byte - статус игры
    private byte status;
    
    // 1 byte - количество попыток
    private byte attemptsCount;
    
    // 24 bytes - упакованные попытки (6 x int, каждый int = 5 букв по 6 бит)
    private final int[] packedGuesses;
    
    // 8 bytes - время последнего доступа (epoch seconds)
    private volatile long lastAccessEpochSec;
    
    public GameState(long gameId, long playerId, int targetWordIndex) {
        this.gameId = gameId;
        this.playerId = playerId;
        this.targetWordIndex = targetWordIndex;
        this.status = STATUS_IN_PROGRESS;
        this.attemptsCount = 0;
        this.packedGuesses = new int[MAX_ATTEMPTS];
        this.lastAccessEpochSec = System.currentTimeMillis() / 1000;
    }
    
    public long getGameId() {
        return gameId;
    }
    
    public long getPlayerId() {
        return playerId;
    }
    
    public void setPlayerId(long playerId) {
        this.playerId = playerId;
    }
    
    public int getTargetWordIndex() {
        return targetWordIndex;
    }
    
    public byte getStatus() {
        return status;
    }
    
    public boolean isInProgress() {
        return status == STATUS_IN_PROGRESS;
    }
    
    public boolean isWon() {
        return status == STATUS_WON;
    }
    
    public boolean isLost() {
        return status == STATUS_LOST;
    }
    
    public void setWon() {
        this.status = STATUS_WON;
    }
    
    public void setLost() {
        this.status = STATUS_LOST;
    }
    
    public int getAttemptsCount() {
        return attemptsCount;
    }
    
    public int getRemainingAttempts() {
        return MAX_ATTEMPTS - attemptsCount;
    }
    
    public int getPackedGuess(int index) {
        return packedGuesses[index];
    }
    
    /**
     * Добавляет попытку. Возвращает true если добавлено успешно.
     */
    public boolean addAttempt(int packedWord) {
        if (attemptsCount >= MAX_ATTEMPTS) {
            return false;
        }
        packedGuesses[attemptsCount++] = packedWord;
        touch();
        return true;
    }
    
    public long getLastAccessEpochSec() {
        return lastAccessEpochSec;
    }
    
    public void touch() {
        this.lastAccessEpochSec = System.currentTimeMillis() / 1000;
    }
    
    /**
     * Проверяет, истёк ли TTL.
     */
    public boolean isExpired(long ttlSeconds) {
        long now = System.currentTimeMillis() / 1000;
        return (now - lastAccessEpochSec) > ttlSeconds;
    }
}
