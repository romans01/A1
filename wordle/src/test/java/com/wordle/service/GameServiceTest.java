package com.wordle.service;

import com.wordle.concurrency.StripedLocks;
import com.wordle.engine.WordEngine;
import com.wordle.store.GameState;
import com.wordle.store.GameStore;
import com.wordle.store.InMemoryGameStore;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit-тесты для GameService с новой архитектурой.
 */
class GameServiceTest {

    private GameService gameService;
    private GameStore gameStore;
    private WordEngine wordEngine;
    private StatsService statsService;
    private StripedLocks locks;

    @BeforeEach
    void setUp() throws Exception {
        gameStore = new InMemoryGameStore(60, 1000000);
        wordEngine = new WordEngine();
        wordEngine.init();
        statsService = new StatsService(new SimpleMeterRegistry());
        locks = new StripedLocks();
        
        gameService = new GameService(gameStore, wordEngine, statsService, locks);
        gameService.init();
    }

    @Test
    void createGame_shouldReturnNewGame() {
        GameService.GameInfo game = gameService.createGame("player-1");
        
        assertNotNull(game.id());
        assertEquals("IN_PROGRESS", game.status());
        assertEquals(6, game.remainingAttempts());
        assertTrue(game.attempts().isEmpty());
    }

    @Test
    void getGame_shouldReturnGameById() {
        GameService.GameInfo created = gameService.createGame("player-1");
        
        GameService.GameInfo found = gameService.getGame(created.id());
        
        assertNotNull(found);
        assertEquals(created.id(), found.id());
    }

    @Test
    void getGame_shouldReturnNullForNonExistent() {
        GameService.GameInfo found = gameService.getGame("999999999");
        assertNull(found);
    }

    @Test
    void makeGuess_shouldValidateWordLength() {
        GameService.GameInfo game = gameService.createGame("player-1");
        
        assertThrows(IllegalArgumentException.class, () -> 
            gameService.makeGuess(game.id(), "КОТ"));
    }

    @Test
    void makeGuess_shouldValidateWordInDictionary() {
        GameService.GameInfo game = gameService.createGame("player-1");
        
        assertThrows(IllegalArgumentException.class, () -> 
            gameService.makeGuess(game.id(), "ЪЪЪЪЪ"));
    }

    @Test
    void makeGuess_shouldAcceptValidWord() {
        GameService.GameInfo game = gameService.createGame("player-1");
        
        // Получаем валидное слово из словаря
        String validWord = wordEngine.getWord(wordEngine.getRandomWordIndex());
        
        GameService.GuessInfo result = gameService.makeGuess(game.id(), validWord);
        
        assertNotNull(result);
        assertNotNull(result.result());
        assertEquals(5, result.result().getLetters().size());
        assertEquals(5, result.game().remainingAttempts());
    }

    @Test
    void makeGuess_shouldDecrementAttempts() {
        GameService.GameInfo game = gameService.createGame("player-1");
        String word = wordEngine.getWord(wordEngine.getRandomWordIndex());
        
        gameService.makeGuess(game.id(), word);
        GameService.GameInfo updated = gameService.getGame(game.id());
        
        assertEquals(5, updated.remainingAttempts());
        assertEquals(1, updated.attempts().size());
    }

    @Test
    void makeGuess_shouldNotAllowAfterGameFinished() {
        GameService.GameInfo game = gameService.createGame("player-1");
        
        // Делаем 6 неверных попыток
        for (int i = 0; i < 6; i++) {
            String word = wordEngine.getWord((i + 10) % wordEngine.getWordCount());
            try {
                gameService.makeGuess(game.id(), word);
            } catch (IllegalStateException e) {
                break; // Игра завершена
            }
        }
        
        // 7-я попытка должна выбросить исключение
        String anotherWord = wordEngine.getWord(0);
        assertThrows(IllegalStateException.class, () -> 
            gameService.makeGuess(game.id(), anotherWord));
    }

    @Test
    void makeGuess_shouldConvertToUpperCase() {
        GameService.GameInfo game = gameService.createGame("player-1");
        String word = wordEngine.getWord(wordEngine.getRandomWordIndex()).toLowerCase();
        
        GameService.GuessInfo result = gameService.makeGuess(game.id(), word);
        
        assertNotNull(result);
        assertEquals(word.toUpperCase(), result.result().getWord());
    }

    @Test
    void statsService_shouldTrackOnlineGames() {
        assertEquals(0, statsService.getOnlinePlayers());
        
        gameService.createGame("player-1");
        assertEquals(1, statsService.getOnlinePlayers());
        
        gameService.createGame("player-2");
        assertEquals(2, statsService.getOnlinePlayers());
    }
}
