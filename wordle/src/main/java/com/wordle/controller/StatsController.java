package com.wordle.controller;

import com.wordle.model.PlayerStats;
import com.wordle.service.GameService;
import com.wordle.service.StatsService;
import com.wordle.store.GameStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST контроллер для статистики игры.
 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {
    
    private final StatsService statsService;
    private final GameService gameService;
    private final GameStore gameStore;
    
    public StatsController(StatsService statsService, GameService gameService, GameStore gameStore) {
        this.statsService = statsService;
        this.gameService = gameService;
        this.gameStore = gameStore;
    }
    
    /**
     * Глобальная статистика сервера.
     */
    @GetMapping("/global")
    public ResponseEntity<GlobalStatsResponse> getGlobalStats() {
        return ResponseEntity.ok(new GlobalStatsResponse(
            statsService.getOnlinePlayers(),
            statsService.getTotalGames(),
            statsService.getTotalWins(),
            statsService.getWinRate(),
            statsService.getTotalScore(),
            statsService.getWinsByAttempts(),
            statsService.getEvictedGames(),
            gameStore.size()
        ));
    }
    
    /**
     * Статистика конкретного игрока.
     */
    @GetMapping("/player/{playerId}")
    public ResponseEntity<PlayerStatsResponse> getPlayerStats(@PathVariable String playerId) {
        PlayerStats stats = gameService.getPlayerStats(playerId);
        if (stats == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(new PlayerStatsResponse(stats));
    }
    
    public record GlobalStatsResponse(
        int onlinePlayers,
        long totalGames,
        long totalWins,
        double winRate,
        long totalScore,
        long[] winsByAttempts,
        long evictedGames,
        long gamesInStore
    ) {}
    
    public record PlayerStatsResponse(
        int gamesPlayed,
        int gamesWon,
        double winRate,
        int totalScore,
        int currentStreak,
        int bestStreak,
        int[] winsByAttempts
    ) {
        public PlayerStatsResponse(PlayerStats stats) {
            this(
                stats.getGamesPlayed(),
                stats.getGamesWon(),
                stats.getWinRate(),
                stats.getTotalScore(),
                stats.getCurrentStreak(),
                stats.getBestStreak(),
                stats.getWinsByAttempts()
            );
        }
    }
}
