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
    const res = await fetch('/api/notifications/settings');
    const data = await res.json();
    document.getElementById('notif-channel').value = data.channelType || 'TG';
    document.getElementById('notif-token').value = data.apiToken || '';
    document.getElementById('notif-recipient').value = data.recipientId || '';
    document.getElementById('notif-sound').checked = data.browserSoundEnabled;
    document.getElementById('notif-enabled').checked = data.enabled;
}

async function saveNotificationSettings(e) {
    e.preventDefault();
    if ("Notification" in window && Notification.permission === "default") {
        await Notification.requestPermission();
    }
    await fetch('/api/notifications/settings', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            channelType: document.getElementById('notif-channel').value,
            apiToken: document.getElementById('notif-token').value,
            recipientId: document.getElementById('notif-recipient').value,
            browserSoundEnabled: document.getElementById('notif-sound').checked,
            enabled: document.getElementById('notif-enabled').checked
        })
    });
    document.getElementById('notif-status-msg').innerText = 'Настройки сохранены.';
}

async function sendTestNotification() {
    const res = await fetch('/api/notifications/test', { method: 'POST' });
    const data = await res.json();
    document.getElementById('notif-status-msg').innerText = data.success
        ? 'Уведомление успешно отправлено!'
        : data.message;
    pollBrowserNotifications();
}

function playSoftBeep() {
    try {
        const ctx = new (window.AudioContext || window.webkitAudioContext)();
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(587.33, ctx.currentTime);
        gain.gain.setValueAtTime(0.15, ctx.currentTime);
        gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.5);
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start();
        osc.stop(ctx.currentTime + 0.5);
    } catch (e) {}
}

async function pollBrowserNotifications() {
    try {
        const res = await fetch('/api/notifications/poll');
        const alerts = await res.json();
        alerts.forEach(msg => {
            playSoftBeep();
            if ("Notification" in window && Notification.permission === "granted") {
                new Notification("CogniFlow", { body: msg });
            } else {
                alert(msg);
            }
        });
    } catch (e) {}
}

setInterval(pollBrowserNotifications, 5000);
