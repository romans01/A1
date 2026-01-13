package com.wordle;

import com.wordle.engine.WordEngine;
import com.wordle.service.GameService;
import com.wordle.store.GameStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Нагрузочный тест для проверки масштабируемости до 1М игр.
 * Запускать с достаточным heap: -Xmx4g
 */
@SpringBootTest
class LoadTest {

    @Autowired
    private GameService gameService;
    
    @Autowired
    private GameStore gameStore;
    
    @Autowired
    private WordEngine wordEngine;

    /**
     * Тест создания 100К игр для быстрой проверки.
     */
    @Test
    void testCreate100KGames() throws Exception {
        int numGames = 100_000;
        int numThreads = 8;
        
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        AtomicLong created = new AtomicLong(0);
        List<String> gameIds = new CopyOnWriteArrayList<>();
        
        long startTime = System.currentTimeMillis();
        
        // Создаём игры параллельно
        List<Future<?>> futures = new ArrayList<>();
        for (int t = 0; t < numThreads; t++) {
            final int threadId = t;
            futures.add(executor.submit(() -> {
                int gamesPerThread = numGames / numThreads;
                for (int i = 0; i < gamesPerThread; i++) {
                    try {
                        String playerId = String.valueOf(threadId * 1000000L + i);
                        GameService.GameInfo game = gameService.createGame(playerId);
                        gameIds.add(game.id());
                        created.incrementAndGet();
                    } catch (Exception e) {
                        System.err.println("Error creating game: " + e.getMessage());
                    }
                }
            }));
        }
        
        // Ждём завершения
        for (Future<?> f : futures) {
            f.get(60, TimeUnit.SECONDS);
        }
        
        long elapsed = System.currentTimeMillis() - startTime;
        executor.shutdown();
        
        System.out.println("=== Load Test Results ===");
        System.out.println("Games created: " + created.get());
        System.out.println("Time: " + elapsed + " ms");
        System.out.println("Rate: " + (created.get() * 1000 / elapsed) + " games/sec");
        System.out.println("Store size: " + gameStore.size());
        
        // Проверяем
        assertEquals(numGames, created.get());
        assertTrue(gameStore.size() >= numGames * 0.99); // Допускаем небольшой eviction
        
        // Проверяем память
        Runtime runtime = Runtime.getRuntime();
        runtime.gc();
        Thread.sleep(100);
        long usedMem = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024;
        System.out.println("Used memory: " + usedMem + " MB");
        System.out.println("Est. bytes per game: " + (usedMem * 1024 * 1024 / numGames) + " bytes");
    }

    /**
     * Тест создания игр + попыток (guess).
     */
    @Test
    void testGamesWithGuesses() throws Exception {
        int numGames = 10_000;
        int guessesPerGame = 3;
        
        // Получаем валидные слова для попыток
        String[] testWords = new String[3];
        for (int i = 0; i < 3; i++) {
            testWords[i] = wordEngine.getWord(wordEngine.getRandomWordIndex());
        }
        
        AtomicLong gamesCreated = new AtomicLong(0);
        AtomicLong guessesCompleted = new AtomicLong(0);
        
        long startTime = System.currentTimeMillis();
        
        ExecutorService executor = Executors.newFixedThreadPool(4);
        List<Future<?>> futures = new ArrayList<>();
        
        for (int t = 0; t < 4; t++) {
            final int threadId = t;
            futures.add(executor.submit(() -> {
                for (int i = 0; i < numGames / 4; i++) {
                    try {
                        String playerId = String.valueOf(threadId * 1000000L + i);
                        GameService.GameInfo game = gameService.createGame(playerId);
                        gamesCreated.incrementAndGet();
                        
                        // Делаем попытки
                        for (int g = 0; g < guessesPerGame; g++) {
                            try {
                                gameService.makeGuess(game.id(), testWords[g]);
                                guessesCompleted.incrementAndGet();
                            } catch (IllegalStateException e) {
                                // Игра завершена - ок
                                break;
                            }
                        }
                    } catch (Exception e) {
                        System.err.println("Error: " + e.getMessage());
                    }
                }
            }));
        }
        
        for (Future<?> f : futures) {
            f.get(120, TimeUnit.SECONDS);
        }
        
        long elapsed = System.currentTimeMillis() - startTime;
        executor.shutdown();
        
        System.out.println("=== Games + Guesses Test ===");
        System.out.println("Games: " + gamesCreated.get());
        System.out.println("Guesses: " + guessesCompleted.get());
        System.out.println("Time: " + elapsed + " ms");
        System.out.println("Ops/sec: " + ((gamesCreated.get() + guessesCompleted.get()) * 1000 / elapsed));
        
        assertEquals(numGames, gamesCreated.get());
    }

    /**
     * Тест конкурентного доступа к одной игре.
     */
    @Test
    void testConcurrentAccessToSameGame() throws Exception {
        // Создаём одну игру
        GameService.GameInfo game = gameService.createGame("concurrent-test-player");
        String gameId = game.id();
        
        // Получаем валидные слова
        String word1 = wordEngine.getWord(wordEngine.getRandomWordIndex());
        String word2 = wordEngine.getWord(wordEngine.getRandomWordIndex());
        
        // Запускаем параллельные запросы к одной игре
        ExecutorService executor = Executors.newFixedThreadPool(10);
        AtomicLong successfulGuesses = new AtomicLong(0);
        AtomicLong errors = new AtomicLong(0);
        
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            final String word = (i % 2 == 0) ? word1 : word2;
            futures.add(executor.submit(() -> {
                try {
                    gameService.makeGuess(gameId, word);
                    successfulGuesses.incrementAndGet();
                } catch (IllegalStateException e) {
                    // Игра завершена - ок
                } catch (Exception e) {
                    errors.incrementAndGet();
                }
            }));
        }
        
        for (Future<?> f : futures) {
            f.get(10, TimeUnit.SECONDS);
        }
        executor.shutdown();
        
        System.out.println("=== Concurrent Access Test ===");
        System.out.println("Successful guesses: " + successfulGuesses.get());
        System.out.println("Errors: " + errors.get());
        
        // Проверяем что игра в консистентном состоянии
        GameService.GameInfo finalGame = gameService.getGame(gameId);
        assertNotNull(finalGame);
        assertTrue(finalGame.attempts().size() <= 6);
        assertEquals(0, errors.get(), "Не должно быть ошибок конкурентности");
    }
}
