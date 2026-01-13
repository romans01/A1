package com.wordle.engine;

import com.wordle.model.GuessResult;
import com.wordle.model.LetterResult;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Движок для работы со словами.
 * Хранит словарь в компактном виде (int[]) и выполняет оценку попыток.
 * Оптимизирован для минимальных аллокаций.
 */
@Component
public class WordEngine {
    
    // Словарь в упакованном виде
    private int[] packedWords;
    private int wordCount;
    
    // Для быстрой проверки валидности слова (packed -> index, -1 если нет)
    // Используем простой hash set на примитивах
    private int[] hashTable;
    private static final int HASH_SIZE = 65536; // степень двойки для быстрого mod
    
    @PostConstruct
    public void init() throws IOException {
        List<Integer> words = new ArrayList<>();
        hashTable = new int[HASH_SIZE];
        java.util.Arrays.fill(hashTable, -1);
        
        ClassPathResource resource = new ClassPathResource("words.txt");
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String word = line.trim().toUpperCase();
                if (word.length() == 5) {
                    int packed = WordCodec.pack(word);
                    if (packed >= 0) {
                        int index = words.size();
                        words.add(packed);
                        
                        // Добавляем в hash table (linear probing)
                        int hash = (packed & 0x7FFFFFFF) % HASH_SIZE;
                        while (hashTable[hash] >= 0) {
                            hash = (hash + 1) % HASH_SIZE;
                        }
                        hashTable[hash] = index;
                    }
                }
            }
        }
        
        packedWords = new int[words.size()];
        for (int i = 0; i < words.size(); i++) {
            packedWords[i] = words.get(i);
        }
        wordCount = packedWords.length;
        
        System.out.println("WordEngine: загружено " + wordCount + " слов");
    }
    
    /**
     * Возвращает случайный индекс слова.
     */
    public int getRandomWordIndex() {
        return ThreadLocalRandom.current().nextInt(wordCount);
    }
    
    /**
     * Возвращает упакованное слово по индексу.
     */
    public int getPackedWord(int index) {
        return packedWords[index];
    }
    
    /**
     * Возвращает слово по индексу как String.
     */
    public String getWord(int index) {
        return WordCodec.unpack(packedWords[index]);
    }
    
    /**
     * Проверяет, существует ли слово в словаре.
     */
    public boolean isValidWord(int packed) {
        if (packed < 0) return false;
        
        int hash = (packed & 0x7FFFFFFF) % HASH_SIZE;
        int startHash = hash;
        
        while (hashTable[hash] >= 0) {
            if (packedWords[hashTable[hash]] == packed) {
                return true;
            }
            hash = (hash + 1) % HASH_SIZE;
            if (hash == startHash) break; // полный круг
        }
        return false;
    }
    
    /**
     * Проверяет валидность слова (String версия).
     */
    public boolean isValidWord(String word) {
        int packed = WordCodec.pack(word);
        return isValidWord(packed);
    }
    
    /**
     * Оценивает попытку и возвращает результат.
     * @param targetPacked упакованное загаданное слово
     * @param guessPacked упакованное угаданное слово
     * @return массив статусов [5] для каждой буквы
     */
    public byte[] evaluate(int targetPacked, int guessPacked) {
        byte[] result = new byte[5];
        boolean[] targetUsed = new boolean[5];
        boolean[] guessMatched = new boolean[5];
        
        // Первый проход: точные совпадения
        for (int i = 0; i < 5; i++) {
            char targetChar = WordCodec.getChar(targetPacked, i);
            char guessChar = WordCodec.getChar(guessPacked, i);
            
            if (guessChar == targetChar) {
                result[i] = (byte) LetterResult.Status.CORRECT.ordinal();
                targetUsed[i] = true;
                guessMatched[i] = true;
            }
        }
        
        // Второй проход: буквы в неправильной позиции
        for (int i = 0; i < 5; i++) {
            if (guessMatched[i]) continue; // уже CORRECT
            
            char guessChar = WordCodec.getChar(guessPacked, i);
            boolean found = false;
            
            for (int j = 0; j < 5; j++) {
                if (!targetUsed[j]) {
                    char targetChar = WordCodec.getChar(targetPacked, j);
                    if (targetChar == guessChar) {
                        result[i] = (byte) LetterResult.Status.PRESENT.ordinal();
                        targetUsed[j] = true;
                        found = true;
                        break;
                    }
                }
            }
            
            if (!found) {
                result[i] = (byte) LetterResult.Status.ABSENT.ordinal();
            }
        }
        
        return result;
    }
    
    /**
     * Создаёт GuessResult DTO из упакованных данных.
     * Используется для API ответов.
     */
    public GuessResult createGuessResult(int guessPacked, byte[] statuses, boolean isCorrect) {
        String word = WordCodec.unpack(guessPacked);
        List<LetterResult> letters = new ArrayList<>(5);
        
        for (int i = 0; i < 5; i++) {
            char c = WordCodec.getChar(guessPacked, i);
            LetterResult.Status status = LetterResult.Status.values()[statuses[i]];
            letters.add(new LetterResult(c, status));
        }
        
        return new GuessResult(word, letters, isCorrect);
    }
    
    public int getWordCount() {
        return wordCount;
    }
}
