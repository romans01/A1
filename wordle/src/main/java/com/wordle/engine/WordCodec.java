package com.wordle.engine;

/**
 * Кодек для упаковки/распаковки русских слов в int.
 * Русский алфавит (33 буквы) помещается в 6 бит на букву.
 * 5 букв * 6 бит = 30 бит < 32 бит int.
 * 
 * Позволяет хранить слово без создания String объекта.
 */
public final class WordCodec {
    
    // Русский алфавит в верхнем регистре
    private static final String ALPHABET = "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ";
    private static final int ALPHABET_SIZE = ALPHABET.length(); // 33
    private static final int BITS_PER_LETTER = 6; // 2^6 = 64 > 33
    private static final int LETTER_MASK = (1 << BITS_PER_LETTER) - 1; // 0x3F
    
    // Быстрый lookup: char -> index (только для русских букв А-Я, Ё)
    private static final int[] CHAR_TO_INDEX = new int[1200]; // покрывает русские символы
    
    static {
        java.util.Arrays.fill(CHAR_TO_INDEX, -1);
        for (int i = 0; i < ALPHABET_SIZE; i++) {
            char c = ALPHABET.charAt(i);
            CHAR_TO_INDEX[c] = i;
        }
    }
    
    private WordCodec() {}
    
    /**
     * Упаковывает 5-буквенное слово в int.
     * @return упакованное значение или -1 если слово невалидно
     */
    public static int pack(String word) {
        if (word == null || word.length() != 5) {
            return -1;
        }
        
        int packed = 0;
        for (int i = 0; i < 5; i++) {
            char c = Character.toUpperCase(word.charAt(i));
            if (c >= CHAR_TO_INDEX.length) {
                return -1;
            }
            int index = CHAR_TO_INDEX[c];
            if (index < 0) {
                return -1;
            }
            packed |= (index << (i * BITS_PER_LETTER));
        }
        return packed;
    }
    
    /**
     * Упаковывает 5-буквенное слово из char[] (без создания String).
     */
    public static int pack(char[] chars, int offset) {
        int packed = 0;
        for (int i = 0; i < 5; i++) {
            char c = Character.toUpperCase(chars[offset + i]);
            if (c >= CHAR_TO_INDEX.length) {
                return -1;
            }
            int index = CHAR_TO_INDEX[c];
            if (index < 0) {
                return -1;
            }
            packed |= (index << (i * BITS_PER_LETTER));
        }
        return packed;
    }
    
    /**
     * Распаковывает int в String слово.
     */
    public static String unpack(int packed) {
        if (packed < 0) {
            return null;
        }
        char[] chars = new char[5];
        for (int i = 0; i < 5; i++) {
            int index = (packed >> (i * BITS_PER_LETTER)) & LETTER_MASK;
            if (index >= ALPHABET_SIZE) {
                return null;
            }
            chars[i] = ALPHABET.charAt(index);
        }
        return new String(chars);
    }
    
    /**
     * Распаковывает int в char[] (без создания String).
     */
    public static void unpack(int packed, char[] dest, int offset) {
        for (int i = 0; i < 5; i++) {
            int index = (packed >> (i * BITS_PER_LETTER)) & LETTER_MASK;
            dest[offset + i] = (index < ALPHABET_SIZE) ? ALPHABET.charAt(index) : '?';
        }
    }
    
    /**
     * Получает букву из упакованного слова по позиции.
     */
    public static char getChar(int packed, int position) {
        int index = (packed >> (position * BITS_PER_LETTER)) & LETTER_MASK;
        return (index < ALPHABET_SIZE) ? ALPHABET.charAt(index) : '?';
    }
    
    /**
     * Проверяет, содержит ли packed слово указанную букву.
     */
    public static boolean containsChar(int packed, char c) {
        char upper = Character.toUpperCase(c);
        if (upper >= CHAR_TO_INDEX.length) return false;
        int targetIndex = CHAR_TO_INDEX[upper];
        if (targetIndex < 0) return false;
        
        for (int i = 0; i < 5; i++) {
            int index = (packed >> (i * BITS_PER_LETTER)) & LETTER_MASK;
            if (index == targetIndex) {
                return true;
            }
        }
        return false;
    }
}
