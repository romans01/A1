package com.wordle.store;

import java.util.function.Consumer;

/**
 * Интерфейс хранилища игр (SRP).
 * Абстрагирует способ хранения состояний игр.
 */
public interface GameStore {
    
    /**
     * Создаёт и сохраняет новую игру.
     */
    GameState create(long playerId, int targetWordIndex);
    
    /**
     * Получает игру по ID. Обновляет lastAccess.
     * @return null если игра не найдена или expired
     */
    GameState get(long gameId);
    
    /**
     * Удаляет игру из хранилища.
     * @return true если игра была удалена
     */
    boolean remove(long gameId);
    
    /**
     * Количество активных игр в хранилище.
     */
    long size();
    
    /**
     * Устанавливает listener для событий удаления/eviction.
     */
    void setEvictionListener(Consumer<GameState> listener);
}
