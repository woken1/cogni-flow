let allTasks = [];
let allFolders = [];
let timerSeconds = 25 * 60;
let timerInterval = null;
let autoSaveTimer = null;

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
    const res = await fetch('/api/notifications/settings');
    const data = await res.json();
    document.getElementById('tg-token').value = data.tgToken || '';
    document.getElementById('tg-chat-id').value = data.tgChatId || '';
    document.getElementById('tg-enabled').checked = data.tgEnabled;
    document.getElementById('vk-token').value = data.vkToken || '';
    document.getElementById('vk-user-id').value = data.vkUserId || '';
    document.getElementById('vk-enabled').checked = data.vkEnabled;
}

function scheduleAutoSave() {
    document.getElementById('autosave-status').innerText = 'Сохранение...';
    clearTimeout(autoSaveTimer);
    autoSaveTimer = setTimeout(autoSaveNotifications, 400);
}

async function autoSaveNotifications() {
    await fetch('/api/notifications/settings', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            tgToken: document.getElementById('tg-token').value,
            tgChatId: document.getElementById('tg-chat-id').value,
            tgEnabled: document.getElementById('tg-enabled').checked,
            vkToken: document.getElementById('vk-token').value,
            vkUserId: document.getElementById('vk-user-id').value,
            vkEnabled: document.getElementById('vk-enabled').checked
        })
    });
    document.getElementById('autosave-status').innerText = 'Настройки сохранены автоматически';
}

async function testChannel(channel) {
    await autoSaveNotifications();
    const msgEl = document.getElementById(channel === 'TG' ? 'tg-status-msg' : 'vk-status-msg');
    msgEl.innerText = 'Отправка...';
    const res = await fetch(`/api/notifications/test?channel=${channel}`, { method: 'POST' });
    const data = await res.json();
    msgEl.innerText = data.message;
}
