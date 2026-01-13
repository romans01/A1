package com.wordle.service;

import com.wordle.dictionary.WordDictionary;
import com.wordle.model.Game;
import com.wordle.model.GuessResult;
import com.wordle.model.LetterResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Сервис игровой логики Wordle.
 * Управляет созданием игр, обработкой попыток и хранением состояний.
 * Использует ConcurrentHashMap для потокобезопасного хранения игр.
 */
@Service
public class GameService {
    
    private final WordDictionary dictionary;
    private final Map<String, Game> games = new ConcurrentHashMap<>();
    
    public GameService(WordDictionary dictionary) {
        this.dictionary = dictionary;
    }
    
    /**
     * Создаёт новую игру с случайным словом из словаря.
     */
    public Game createGame() {
        String id = UUID.randomUUID().toString();
        String word = dictionary.getRandomWord();
        Game game = new Game(id, word);
        games.put(id, game);
        return game;
    }
    
    /**
     * Возвращает игру по ID или null если не найдена.
     */
    public Game getGame(String id) {
        return games.get(id);
    }
    
    /**
     * Обрабатывает попытку угадать слово.
     * Возвращает результат с цветовой разметкой букв.
     */
    public GuessResult makeGuess(String gameId, String guess) {
        Game game = games.get(gameId);
        if (game == null) {
            throw new IllegalArgumentException("Игра не найдена");
        }
        if (game.isFinished()) {
            throw new IllegalStateException("Игра уже завершена");
        }
        
        String normalizedGuess = guess.toUpperCase();
        if (normalizedGuess.length() != 5) {
            throw new IllegalArgumentException("Слово должно содержать 5 букв");
        }
        
        if (!dictionary.isValidWord(normalizedGuess)) {
            throw new IllegalArgumentException("Слово не найдено в словаре");
        }
        
        GuessResult result = evaluateGuess(game.getTargetWord(), normalizedGuess);
        game.addAttempt(result);
        
        return result;
    }
    
    /**
     * Вычисляет результат попытки: сравнивает угаданное слово с загаданным.
     * Алгоритм корректно обрабатывает повторяющиеся буквы.
     */
    private GuessResult evaluateGuess(String target, String guess) {
        List<LetterResult> results = new ArrayList<>();
        boolean[] targetUsed = new boolean[5];
        LetterResult.Status[] statuses = new LetterResult.Status[5];
        
        // Первый проход: находим точные совпадения (зелёные)
        for (int i = 0; i < 5; i++) {
            if (guess.charAt(i) == target.charAt(i)) {
                statuses[i] = LetterResult.Status.CORRECT;
                targetUsed[i] = true;
            }
        }
        
        // Второй проход: находим буквы в неправильной позиции (жёлтые)
        for (int i = 0; i < 5; i++) {
            if (statuses[i] != null) continue;
            
            char guessChar = guess.charAt(i);
            boolean found = false;
            
            for (int j = 0; j < 5; j++) {
                if (!targetUsed[j] && target.charAt(j) == guessChar) {
                    statuses[i] = LetterResult.Status.PRESENT;
                    targetUsed[j] = true;
                    found = true;
                    break;
                }
            }
            
            if (!found) {
                statuses[i] = LetterResult.Status.ABSENT;
            }
        }
        
        // Формируем результат
        for (int i = 0; i < 5; i++) {
            results.add(new LetterResult(guess.charAt(i), statuses[i]));
        }
        
        boolean isCorrect = guess.equals(target);
        return new GuessResult(guess, results, isCorrect);
    }
}
