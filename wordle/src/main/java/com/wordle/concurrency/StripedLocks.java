package com.wordle.concurrency;

import org.springframework.stereotype.Component;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Striped locks для конкурентного доступа к играм.
 * Вместо одного глобального lock или per-game lock используем
 * фиксированное количество locks, распределённых по gameId.
 * 
 * Это позволяет:
 * - Избежать создания Lock для каждой игры (экономия памяти)
 * - Обеспечить параллелизм для разных игр
 * - Гарантировать атомарность операций для одной игры
 */
@Component
public class StripedLocks {
    
    // Количество stripes (степень двойки для быстрого mod)
    private static final int STRIPE_COUNT = 4096;
    private static final int STRIPE_MASK = STRIPE_COUNT - 1;
    
    private final Lock[] locks;
    
    public StripedLocks() {
        locks = new ReentrantLock[STRIPE_COUNT];
        for (int i = 0; i < STRIPE_COUNT; i++) {
            locks[i] = new ReentrantLock();
        }
    }
    
    /**
     * Получает lock для указанного gameId.
     */
    public Lock getLock(long gameId) {
        int stripe = (int) (gameId & STRIPE_MASK);
        return locks[stripe];
    }
    
    /**
     * Выполняет action под lock для gameId.
     */
    public void withLock(long gameId, Runnable action) {
        Lock lock = getLock(gameId);
        lock.lock();
        try {
            action.run();
        } finally {
            lock.unlock();
        }
    }
    
    /**
     * Выполняет action под lock и возвращает результат.
     */
    public <T> T withLock(long gameId, java.util.function.Supplier<T> action) {
        Lock lock = getLock(gameId);
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }
}
