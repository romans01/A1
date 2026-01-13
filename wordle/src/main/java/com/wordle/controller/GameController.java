package com.wordle.controller;

import com.wordle.service.GameService;
import com.wordle.service.StatsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST контроллер для игры Wordle.
 * API контракт сохранён для совместимости с фронтом.
 */
@RestController
@RequestMapping("/api/game")
public class GameController {
    
    private final GameService gameService;
    private final StatsService statsService;
    
    public GameController(GameService gameService, StatsService statsService) {
        this.gameService = gameService;
        this.statsService = statsService;
    }
    
    /**
     * Создаёт новую игру.
     * POST /api/game/start
     */
    @PostMapping("/start")
    public ResponseEntity<GameService.GameInfo> startGame(@RequestBody(required = false) StartRequest request) {
        String playerId = (request != null && request.playerId() != null) 
            ? request.playerId() 
            : String.valueOf(System.nanoTime());
        
        GameService.GameInfo game = gameService.createGame(playerId);
        return ResponseEntity.ok(game);
    }
    
    /**
     * Получает состояние игры.
     * GET /api/game/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<GameService.GameInfo> getGame(@PathVariable String id) {
        GameService.GameInfo game = gameService.getGame(id);
        if (game == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(game);
    }
    
    /**
     * Отправляет попытку угадать слово.
     * POST /api/game/{id}/guess
     */
    @PostMapping("/{id}/guess")
    public ResponseEntity<?> makeGuess(@PathVariable String id, @RequestBody GuessRequest request) {
        try {
            GameService.GuessInfo result = gameService.makeGuess(id, request.word());
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    // DTO классы для запросов
    
    public record StartRequest(String playerId) {}
    
    public record GuessRequest(String word) {}
}
