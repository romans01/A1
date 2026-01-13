package com.wordle.controller;

import com.wordle.model.Game;
import com.wordle.model.GuessResult;
import com.wordle.service.GameService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST контроллер для игры Wordle.
 * Предоставляет API для создания игр, отправки попыток и получения состояния.
 */
@RestController
@RequestMapping("/api/game")
public class GameController {
    
    private final GameService gameService;
    
    public GameController(GameService gameService) {
        this.gameService = gameService;
    }
    
    /**
     * Создаёт новую игру.
     * POST /api/game/start
     */
    @PostMapping("/start")
    public ResponseEntity<GameResponse> startGame() {
        Game game = gameService.createGame();
        return ResponseEntity.ok(new GameResponse(game, false));
    }
    
    /**
     * Получает состояние игры.
     * GET /api/game/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<GameResponse> getGame(@PathVariable String id) {
        Game game = gameService.getGame(id);
        if (game == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(new GameResponse(game, game.isFinished()));
    }
    
    /**
     * Отправляет попытку угадать слово.
     * POST /api/game/{id}/guess
     */
    @PostMapping("/{id}/guess")
    public ResponseEntity<?> makeGuess(@PathVariable String id, @RequestBody GuessRequest request) {
        try {
            GuessResult result = gameService.makeGuess(id, request.word());
            Game game = gameService.getGame(id);
            return ResponseEntity.ok(new GuessResponse(result, new GameResponse(game, game.isFinished())));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    // DTO классы
    
    public record GuessRequest(String word) {}
    
    public record GuessResponse(GuessResult result, GameResponse game) {}
    
    public record GameResponse(
            String id,
            String status,
            int remainingAttempts,
            java.util.List<GuessResult> attempts,
            String targetWord
    ) {
        public GameResponse(Game game, boolean showTarget) {
            this(
                game.getId(),
                game.getStatus().name(),
                game.getRemainingAttempts(),
                game.getAttempts(),
                showTarget ? game.getTargetWord() : null
            );
        }
    }
}
