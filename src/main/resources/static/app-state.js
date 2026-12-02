let allTasks = [];
let allFolders = [];
let timerSeconds = 25 * 60;
let timerInterval = null;
const todayStr = new Date().toISOString().slice(0, 10);
document.getElementById('today-date-label').innerText = new Date().toLocaleDateString('ru-RU', {
    weekday: 'long', day: 'numeric', month: 'long'
});

function initTheme() {
    const saved = localStorage.getItem('cogniflow-theme') || 'light';
    document.documentElement.setAttribute('data-theme', saved);
    document.getElementById('theme-btn').innerText = saved === 'light' ? 'Ночная тема' : 'Дневная тема';
}

function toggleTheme() {
    const current = document.documentElement.getAttribute('data-theme');
    const next = current === 'light' ? 'dark' : 'light';
    document.documentElement.setAttribute('data-theme', next);
    localStorage.setItem('cogniflow-theme', next);
    document.getElementById('theme-btn').innerText = next === 'light' ? 'Ночная тема' : 'Дневная тема';
}

function switchTab(tabName) {
    document.querySelectorAll('.nav-item').forEach(btn => {
        btn.classList.toggle('active', btn.dataset.tab === tabName);
    });
    document.querySelectorAll('.tab-view').forEach(view => {
        view.classList.toggle('active', view.id === `tab-${tabName}`);
    });
    if (tabName === 'telegram') loadTelegramSettings();
}

async function refreshAll() {
    const [foldersRes, tasksRes, statsRes] = await Promise.all([
        fetch('/api/folders'),
        fetch('/api/tasks'),
        fetch(`/api/stats?date=${todayStr}`)
    ]);
    allFolders = await foldersRes.json();
    allTasks = await tasksRes.json();
    const stats = await statsRes.json();

    renderStats(stats);
    renderTodayTasks();
    renderUpcomingTasks();
    renderFolders();
}

async function loadTelegramSettings() {
    const res = await fetch('/api/telegram');
    const data = await res.json();
    document.getElementById('tg-token').value = data.botToken || '';
    document.getElementById('tg-chat').value = data.chatId || '';
    document.getElementById('tg-enabled').checked = data.enabled;
}

async function saveTelegram(e) {
    e.preventDefault();
    await fetch('/api/telegram', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            botToken: document.getElementById('tg-token').value,
            chatId: document.getElementById('tg-chat').value,
            enabled: document.getElementById('tg-enabled').checked
        })
    });
    document.getElementById('tg-status-msg').innerText = 'Настройки сохранены.';
}

async function sendTestTelegram() {
    const res = await fetch('/api/telegram/test', { method: 'POST' });
    const data = await res.json();
    document.getElementById('tg-status-msg').innerText = data.success
        ? 'Сообщение отправлено! Проверьте Telegram.'
        : data.message;
}

