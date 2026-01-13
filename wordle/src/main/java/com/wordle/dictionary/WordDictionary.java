package com.wordle.dictionary;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Словарь русских слов для игры Wordle.
 * Загружает слова из файла при старте приложения и предоставляет
 * методы для получения случайного слова и проверки существования слова.
 */
@Component
public class WordDictionary {
    
    private static final int WORD_LENGTH = 5;
    
    private List<String> words = new ArrayList<>();
    private Set<String> wordSet = new HashSet<>();
    private Random random = new Random();
    
    @PostConstruct
    public void init() throws IOException {
        ClassPathResource resource = new ClassPathResource("words.txt");
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String word = line.trim().toUpperCase();
                if (word.length() == WORD_LENGTH && !word.isEmpty()) {
                    words.add(word);
                    wordSet.add(word);
                }
            }
        }
    }
    
    /**
     * Возвращает случайное слово из словаря.
     */
    public String getRandomWord() {
        return words.get(random.nextInt(words.size()));
    }
    
    /**
     * Проверяет, существует ли слово в словаре.
     */
    public boolean isValidWord(String word) {
        return wordSet.contains(word.toUpperCase());
    }
    
    public int getWordCount() {
        return words.size();
    }
}
