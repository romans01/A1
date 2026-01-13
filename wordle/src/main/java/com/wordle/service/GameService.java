package com.wordle.service;

import com.wordle.concurrency.StripedLocks;
import com.wordle.engine.WordCodec;
import com.wordle.engine.WordEngine;
import com.wordle.model.Game;
import com.wordle.model.GuessResult;
import com.wordle.model.PlayerStats;
import com.wordle.store.GameState;
import com.wordle.store.GameStore;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Сервис игровой логики Wordle.
 * Оптимизирован для хранения до 1М+ активных игр.
 * 
 * Использует:
 * - GameStore для компактного хранения состояний
 * - WordEngine для работы со словами без лишних аллокаций
 * - StripedLocks для потокобезопасности
 */
@Service
public class GameService {
    
    private final GameStore gameStore;
    private final WordEngine wordEngine;
    private final StatsService statsService;
    private final StripedLocks locks;
    
    // Статистика игроков (по playerId) - можно вынести в отдельный store с TTL
    private final Map<Long, PlayerStats> playerStats = new ConcurrentHashMap<>();
    
    public GameService(GameStore gameStore, WordEngine wordEngine, 
                       StatsService statsService, StripedLocks locks) {
        this.gameStore = gameStore;
        this.wordEngine = wordEngine;
        this.statsService = statsService;
        this.locks = locks;
    }
    
    @PostConstruct
    public void init() {
        // Подписываемся на eviction события
        gameStore.setEvictionListener(state -> {
            statsService.onGameEvicted(state);
        });
    }
    
    /**
     * Создаёт новую игру.
     * @param playerIdStr строковый ID игрока (из фронта)
     */
    public GameInfo createGame(String playerIdStr) {
        long playerId = parsePlayerId(playerIdStr);
        int wordIndex = wordEngine.getRandomWordIndex();
        
        GameState state = gameStore.create(playerId, wordIndex);
        
        // Создаём статистику игрока если нет
        playerStats.computeIfAbsent(playerId, k -> new PlayerStats());
        
        statsService.onGameStarted();
        
        return toGameInfo(state, false);
    }
    
    /**
     * Создаёт новую игру с случайным playerId.
     */
    public GameInfo createGame() {
        return createGame(String.valueOf(ThreadLocalRandom.current().nextLong()));
    }
    
    /**
     * Получает информацию об игре.
     */
    public GameInfo getGame(String gameIdStr) {
        long gameId = parseGameId(gameIdStr);
        if (gameId < 0) return null;
        
        GameState state = gameStore.get(gameId);
        if (state == null) return null;
        
        return toGameInfo(state, !state.isInProgress());
    }
    
    /**
     * Получает статистику игрока.
     */
    public PlayerStats getPlayerStats(String playerIdStr) {
        long playerId = parsePlayerId(playerIdStr);
        return playerStats.get(playerId);
    }
    
    /**
     * Обрабатывает попытку угадать слово.
     */
    public GuessInfo makeGuess(String gameIdStr, String guess) {
        long gameId = parseGameId(gameIdStr);
        if (gameId < 0) {
            throw new IllegalArgumentException("Игра не найдена");
        }
        
        // Нормализуем и валидируем входные данные ДО захвата lock
        String normalizedGuess = guess.toUpperCase();
        if (normalizedGuess.length() != 5) {
            throw new IllegalArgumentException("Слово должно содержать 5 букв");
        }
        
        int packedGuess = WordCodec.pack(normalizedGuess);
        if (packedGuess < 0 || !wordEngine.isValidWord(packedGuess)) {
            throw new IllegalArgumentException("Слово не найдено в словаре");
        }
        
        // Выполняем под lock для атомарности
        return locks.withLock(gameId, () -> {
            GameState state = gameStore.get(gameId);
            if (state == null) {
                throw new IllegalArgumentException("Игра не найдена");
            }
            if (!state.isInProgress()) {
                throw new IllegalStateException("Игра уже завершена");
            }
            
            statsService.onGuessAttempt();
            
            // Оцениваем попытку
            int targetPacked = wordEngine.getPackedWord(state.getTargetWordIndex());
            byte[] statuses = wordEngine.evaluate(targetPacked, packedGuess);
            boolean isCorrect = (packedGuess == targetPacked);
            
            // Добавляем попытку
            state.addAttempt(packedGuess);
            
            // Обновляем статус игры
            if (isCorrect) {
                state.setWon();
                statsService.onGameFinished(state);
                updatePlayerStats(state.getPlayerId(), true, state.getAttemptsCount());
            } else if (state.getRemainingAttempts() == 0) {
                state.setLost();
                statsService.onGameFinished(state);
                updatePlayerStats(state.getPlayerId(), false, 0);
            }
            
            // Создаём результат
            GuessResult result = wordEngine.createGuessResult(packedGuess, statuses, isCorrect);
            GameInfo gameInfo = toGameInfo(state, !state.isInProgress());
            
            return new GuessInfo(result, gameInfo);
        });
    }
    
    private void updatePlayerStats(long playerId, boolean won, int attempts) {
        PlayerStats stats = playerStats.get(playerId);
        if (stats != null) {
            if (won) {
                stats.recordWin(attempts);
            } else {
                stats.recordLoss();
            }
        }
    }
    
    /**
     * Конвертирует GameState в GameInfo DTO.
     */
    private GameInfo toGameInfo(GameState state, boolean showTarget) {
        List<GuessResult> attempts = new ArrayList<>();
        int targetPacked = wordEngine.getPackedWord(state.getTargetWordIndex());
        
        for (int i = 0; i < state.getAttemptsCount(); i++) {
            int guessPacked = state.getPackedGuess(i);
            byte[] statuses = wordEngine.evaluate(targetPacked, guessPacked);
            boolean isCorrect = (guessPacked == targetPacked);
            attempts.add(wordEngine.createGuessResult(guessPacked, statuses, isCorrect));
        }
        
        String status = state.isWon() ? "WON" : state.isLost() ? "LOST" : "IN_PROGRESS";
        String targetWord = showTarget ? wordEngine.getWord(state.getTargetWordIndex()) : null;
        Integer score = null;
        
        if (state.isWon()) {
            score = statsService.calculateScore(state.getAttemptsCount());
        } else if (state.isLost()) {
            score = 0;
        }
        
        return new GameInfo(
            String.valueOf(state.getGameId()),
            String.valueOf(state.getPlayerId()),
            status,
            state.getRemainingAttempts(),
            attempts,
            targetWord,
            score
        );
    }
    
    /**
     * Парсит gameId из строки. Возвращает -1 при ошибке.
     */
    private long parseGameId(String gameIdStr) {
        try {
            return Long.parseLong(gameIdStr);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
    
    /**
     * Парсит playerId из строки.
     */
    private long parsePlayerId(String playerIdStr) {
        try {
            return Long.parseLong(playerIdStr);
        } catch (NumberFormatException e) {
            // Для совместимости с UUID из фронта - хешируем
            return playerIdStr.hashCode() & 0x7FFFFFFFL;
        }
    }
    
    /**
     * DTO для информации об игре.
     */
    public record GameInfo(
        String id,
        String playerId,
        String status,
        int remainingAttempts,
        List<GuessResult> attempts,
        String targetWord,
        Integer score
    ) {}
    
    /**
     * DTO для результата попытки.
     */
    public record GuessInfo(
        GuessResult result,
        GameInfo game
    ) {}
}
