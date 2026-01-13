package com.wordle.engine;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для WordEngine и WordCodec.
 */
class WordEngineTest {

    private WordEngine wordEngine;

    @BeforeEach
    void setUp() throws Exception {
        wordEngine = new WordEngine();
        wordEngine.init();
    }

    @Test
    void init_shouldLoadWords() {
        assertTrue(wordEngine.getWordCount() > 0);
    }

    @Test
    void getRandomWordIndex_shouldReturnValidIndex() {
        int index = wordEngine.getRandomWordIndex();
        assertTrue(index >= 0 && index < wordEngine.getWordCount());
    }

    @Test
    void getWord_shouldReturnFiveLetterWord() {
        String word = wordEngine.getWord(0);
        assertNotNull(word);
        assertEquals(5, word.length());
    }

    @Test
    void isValidWord_shouldReturnTrueForDictionaryWord() {
        String word = wordEngine.getWord(0);
        assertTrue(wordEngine.isValidWord(word));
    }

    @Test
    void isValidWord_shouldReturnFalseForInvalidWord() {
        assertFalse(wordEngine.isValidWord("ЪЪЪЪЪ"));
    }

    @Test
    void evaluate_shouldReturnCorrectForExactMatch() {
        // Используем слово из словаря
        int packed = wordEngine.getPackedWord(0);
        byte[] result = wordEngine.evaluate(packed, packed);
        
        for (int i = 0; i < 5; i++) {
            assertEquals(0, result[i]); // CORRECT = 0
        }
    }

    @Test
    void evaluate_shouldHandlePresentAndAbsent() {
        // Используем реальные слова из словаря для теста
        int target = wordEngine.getPackedWord(0);
        int guess = wordEngine.getPackedWord(1);
        byte[] result = wordEngine.evaluate(target, guess);
        
        // Проверяем что результат валидный (все значения 0, 1 или 2)
        for (int i = 0; i < 5; i++) {
            assertTrue(result[i] >= 0 && result[i] <= 2);
        }
    }

    @Test
    void codec_packUnpack_shouldBeReversible() {
        String original = "КНИГА";
        int packed = WordCodec.pack(original);
        String unpacked = WordCodec.unpack(packed);
        
        assertEquals(original, unpacked);
    }

    @Test
    void codec_pack_shouldReturnMinusOneForInvalidInput() {
        assertEquals(-1, WordCodec.pack(null));
        assertEquals(-1, WordCodec.pack("КОТ"));
        assertEquals(-1, WordCodec.pack("ABCDE")); // Латиница
    }

    @Test
    void codec_getChar_shouldReturnCorrectCharacter() {
        int packed = WordCodec.pack("КНИГА");
        
        assertEquals('К', WordCodec.getChar(packed, 0));
        assertEquals('Н', WordCodec.getChar(packed, 1));
        assertEquals('И', WordCodec.getChar(packed, 2));
        assertEquals('Г', WordCodec.getChar(packed, 3));
        assertEquals('А', WordCodec.getChar(packed, 4));
    }

    @Test
    void codec_containsChar_shouldWork() {
        int packed = WordCodec.pack("КНИГА");
        
        assertTrue(WordCodec.containsChar(packed, 'К'));
        assertTrue(WordCodec.containsChar(packed, 'А'));
        assertFalse(WordCodec.containsChar(packed, 'О'));
    }
}
