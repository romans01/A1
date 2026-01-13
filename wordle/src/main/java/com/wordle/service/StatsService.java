package com.wordle.service;

import com.wordle.store.GameState;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Сервис глобальной статистики игры.
 * Интегрирован с Micrometer для метрик.
 */
@Service
public class StatsService {

    private final AtomicInteger activeGames = new AtomicInteger(0);
    private final AtomicLong totalGames = new AtomicLong(0);
    private final AtomicLong totalWins = new AtomicLong(0);
    private final AtomicLong totalScore = new AtomicLong(0);
    private final AtomicLong evictedGames = new AtomicLong(0);
    
    // Распределение побед по количеству попыток (1-6)
    private final AtomicLong[] winsByAttempts = new AtomicLong[6];
    
    // Micrometer counters
    private final Counter gamesStartedCounter;
    private final Counter gamesFinishedCounter;
    private final Counter gamesEvictedCounter;
    private final Counter guessAttemptsCounter;
    
    public StatsService(MeterRegistry registry) {
        for (int i = 0; i < 6; i++) {
            winsByAttempts[i] = new AtomicLong(0);
        }
        
        // Регистрируем метрики
        Gauge.builder("wordle.games.active", activeGames, AtomicInteger::get)
                .description("Number of active games")
                .register(registry);
        
        Gauge.builder("wordle.games.total", totalGames, AtomicLong::get)
                .description("Total games started")
                .register(registry);
        
        Gauge.builder("wordle.games.evicted", evictedGames, AtomicLong::get)
                .description("Games evicted by TTL")
                .register(registry);
        
        gamesStartedCounter = Counter.builder("wordle.games.started")
                .description("Games started counter")
                .register(registry);
        
        gamesFinishedCounter = Counter.builder("wordle.games.finished")
                .description("Games finished counter")
                .register(registry);
        
        gamesEvictedCounter = Counter.builder("wordle.games.evicted.counter")
                .description("Games evicted counter")
                .register(registry);
        
        guessAttemptsCounter = Counter.builder("wordle.guesses")
                .description("Total guess attempts")
                .register(registry);
    }
    
    /**
     * Вызывается при создании новой игры.
     */
    public void onGameStarted() {
        activeGames.incrementAndGet();
        totalGames.incrementAndGet();
        gamesStartedCounter.increment();
    }
    
    /**
     * Вызывается при завершении игры (победа/поражение).
     */
    public void onGameFinished(GameState state) {
        activeGames.decrementAndGet();
        gamesFinishedCounter.increment();
        
        if (state.isWon()) {
            totalWins.incrementAndGet();
            int attempts = state.getAttemptsCount();
            if (attempts >= 1 && attempts <= 6) {
                winsByAttempts[attempts - 1].incrementAndGet();
            }
            totalScore.addAndGet(calculateScore(attempts));
        }
    }
    
    /**
     * Вызывается при eviction игры по TTL.
     */
    public void onGameEvicted(GameState state) {
        // Если игра была в процессе - уменьшаем счётчик активных
        if (state.isInProgress()) {
            activeGames.decrementAndGet();
        }
        evictedGames.incrementAndGet();
        gamesEvictedCounter.increment();
    }
    
    /**
     * Вызывается при каждой попытке угадать.
     */
    public void onGuessAttempt() {
        guessAttemptsCounter.increment();
    }
    
    /**
     * Расчёт очков за победу.
     */
    public int calculateScore(int attempts) {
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
    
    public int getOnlinePlayers() {
        return activeGames.get();
    }
    
    public long getTotalGames() {
        return totalGames.get();
    }
    
    public long getTotalWins() {
        return totalWins.get();
    }
    
    public long getEvictedGames() {
        return evictedGames.get();
    }
    
    public double getWinRate() {
        long total = totalGames.get();
        if (total == 0) return 0;
        return (double) totalWins.get() / total * 100;
    }
    
    public long getTotalScore() {
        return totalScore.get();
    }
    
    public long[] getWinsByAttempts() {
        long[] result = new long[6];
        for (int i = 0; i < 6; i++) {
            result[i] = winsByAttempts[i].get();
        }
        return result;
    }
}
