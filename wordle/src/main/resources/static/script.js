// Состояние игры
let gameId = null;
let currentRow = 0;
let currentTile = 0;
let isGameOver = false;
let currentGuess = '';

// Русская раскладка клавиатуры
const KEYBOARD_ROWS = [
    ['Й', 'Ц', 'У', 'К', 'Е', 'Н', 'Г', 'Ш', 'Щ', 'З', 'Х', 'Ъ'],
    ['Ф', 'Ы', 'В', 'А', 'П', 'Р', 'О', 'Л', 'Д', 'Ж', 'Э'],
    ['ВВОД', 'Я', 'Ч', 'С', 'М', 'И', 'Т', 'Ь', 'Б', 'Ю', '⌫']
];

// Инициализация
document.addEventListener('DOMContentLoaded', () => {
    createBoard();
    createKeyboard();
    startNewGame();
    
    document.getElementById('newGame').addEventListener('click', startNewGame);
    document.addEventListener('keydown', handleKeyDown);
});

// Создание игрового поля
function createBoard() {
    const board = document.getElementById('board');
    board.innerHTML = '';
    
    for (let i = 0; i < 6; i++) {
        const row = document.createElement('div');
        row.className = 'row';
        row.id = `row-${i}`;
        
        for (let j = 0; j < 5; j++) {
            const tile = document.createElement('div');
            tile.className = 'tile';
            tile.id = `tile-${i}-${j}`;
            row.appendChild(tile);
        }
        
        board.appendChild(row);
    }
}

// Создание клавиатуры
function createKeyboard() {
    const keyboard = document.getElementById('keyboard');
    keyboard.innerHTML = '';
    
    KEYBOARD_ROWS.forEach(row => {
        const rowDiv = document.createElement('div');
        rowDiv.className = 'keyboard-row';
        
        row.forEach(key => {
            const button = document.createElement('button');
            button.className = 'key';
            button.textContent = key;
            button.dataset.key = key;
            
            if (key === 'ВВОД' || key === '⌫') {
                button.classList.add('wide');
            }
            
            button.addEventListener('click', () => handleKeyClick(key));
            rowDiv.appendChild(button);
        });
        
        keyboard.appendChild(rowDiv);
    });
}

// Начать новую игру
async function startNewGame() {
    try {
        const response = await fetch('/api/game/start', { method: 'POST' });
        const data = await response.json();
        
        gameId = data.id;
        currentRow = 0;
        currentTile = 0;
        currentGuess = '';
        isGameOver = false;
        
        // Сброс поля
        createBoard();
        resetKeyboard();
        showMessage('');
        
    } catch (error) {
        showMessage('Ошибка подключения к серверу', 'error');
    }
}

// Обработка нажатия клавиши
function handleKeyDown(e) {
    if (isGameOver) return;
    
    const key = e.key.toUpperCase();
    
    if (key === 'ENTER') {
        submitGuess();
    } else if (key === 'BACKSPACE') {
        deleteLetter();
    } else if (/^[А-ЯЁ]$/.test(key)) {
        addLetter(key);
    }
}

// Обработка клика по клавиатуре
function handleKeyClick(key) {
    if (isGameOver) return;
    
    if (key === 'ВВОД') {
        submitGuess();
    } else if (key === '⌫') {
        deleteLetter();
    } else {
        addLetter(key);
    }
}

// Добавить букву
function addLetter(letter) {
    if (currentTile >= 5) return;
    
    const tile = document.getElementById(`tile-${currentRow}-${currentTile}`);
    tile.textContent = letter;
    tile.classList.add('filled');
    
    currentGuess += letter;
    currentTile++;
}

// Удалить букву
function deleteLetter() {
    if (currentTile <= 0) return;
    
    currentTile--;
    const tile = document.getElementById(`tile-${currentRow}-${currentTile}`);
    tile.textContent = '';
    tile.classList.remove('filled');
    
    currentGuess = currentGuess.slice(0, -1);
}

// Отправить попытку
async function submitGuess() {
    if (currentGuess.length !== 5) {
        shakeRow();
        showMessage('Введите 5 букв', 'error');
        return;
    }
    
    try {
        const response = await fetch(`/api/game/${gameId}/guess`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ word: currentGuess })
        });
        
        const data = await response.json();
        
        if (data.error) {
            shakeRow();
            showMessage(data.error, 'error');
            return;
        }
        
        // Анимация результата
        revealResult(data.result.letters);
        
        // Проверка статуса игры
        if (data.game.status === 'WON') {
            setTimeout(() => {
                showMessage('Поздравляем! Вы угадали!', 'success');
                isGameOver = true;
            }, 1500);
        } else if (data.game.status === 'LOST') {
            setTimeout(() => {
                showMessage(`Слово было: ${data.game.targetWord}`, 'info');
                isGameOver = true;
            }, 1500);
        } else {
            currentRow++;
            currentTile = 0;
            currentGuess = '';
        }
        
    } catch (error) {
        showMessage('Ошибка подключения', 'error');
    }
}

// Показать результат с анимацией
function revealResult(letters) {
    letters.forEach((letterResult, index) => {
        setTimeout(() => {
            const tile = document.getElementById(`tile-${currentRow}-${index}`);
            const status = letterResult.status.toLowerCase();
            tile.classList.add(status);
            
            // Обновляем клавиатуру
            updateKeyboard(letterResult.letter, status);
        }, index * 300);
    });
}

// Обновить цвет клавиши
function updateKeyboard(letter, status) {
    const key = document.querySelector(`[data-key="${letter}"]`);
    if (!key) return;
    
    // Не понижаем статус (correct > present > absent)
    if (key.classList.contains('correct')) return;
    if (key.classList.contains('present') && status === 'absent') return;
    
    key.classList.remove('correct', 'present', 'absent');
    key.classList.add(status);
}

// Сбросить клавиатуру
function resetKeyboard() {
    document.querySelectorAll('.key').forEach(key => {
        key.classList.remove('correct', 'present', 'absent');
    });
}

// Анимация тряски ряда
function shakeRow() {
    const row = document.getElementById(`row-${currentRow}`);
    row.classList.add('shake');
    setTimeout(() => row.classList.remove('shake'), 400);
}

// Показать сообщение
function showMessage(text, type = '') {
    const message = document.getElementById('message');
    message.textContent = text;
    message.className = 'message';
    if (type) {
        message.classList.add(type);
    }
}
