package com.wordle.store;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.RemovalCause;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * In-memory хранилище игр на базе Caffeine cache.
 * Поддерживает TTL по времени последнего доступа и лимит по количеству.
 * Оптимизировано для хранения до 1М+ игр.
 */
@Component
public class InMemoryGameStore implements GameStore {
    
    private final Cache<Long, GameState> cache;
    private final AtomicLong idGenerator = new AtomicLong(System.currentTimeMillis());
    private volatile Consumer<GameState> evictionListener;
    
    public InMemoryGameStore(
            @Value("${game.store.ttl-minutes:60}") int ttlMinutes,
            @Value("${game.store.max-size:2000000}") int maxSize) {
        
        this.cache = Caffeine.newBuilder()
                .expireAfterAccess(Duration.ofMinutes(ttlMinutes))
                .maximumSize(maxSize)
                .executor(Runnable::run) // Синхронное выполнение для предсказуемости
                .removalListener((Long key, GameState state, RemovalCause cause) -> {
                    if (state != null && evictionListener != null) {
                        evictionListener.accept(state);
                    }
                })
                .build();
    }
    
    @Override
    public GameState create(long playerId, int targetWordIndex) {
        long gameId = idGenerator.incrementAndGet();
        GameState state = new GameState(gameId, playerId, targetWordIndex);
        cache.put(gameId, state);
        return state;
    }
    
    @Override
    public GameState get(long gameId) {
        GameState state = cache.getIfPresent(gameId);
        if (state != null) {
            state.touch();
        }
        return state;
    }
    
    @Override
    public boolean remove(long gameId) {
        GameState state = cache.getIfPresent(gameId);
        if (state != null) {
            cache.invalidate(gameId);
            return true;
        }
        return false;
    }
    
    @Override
    public long size() {
        return cache.estimatedSize();
    }
    
    @Override
    public void setEvictionListener(Consumer<GameState> listener) {
        this.evictionListener = listener;
    }
    
    /**
     * Принудительная очистка expired записей.
     */
    public void cleanUp() {
        cache.cleanUp();
    }
}
