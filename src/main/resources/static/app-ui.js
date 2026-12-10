function renderStats(stats) {
    document.getElementById('load-status').innerText = stats.status;
    document.getElementById('load-numbers').innerText = `${stats.totalLoad} / ${stats.maxLoad} ед. (${stats.totalMinutes} мин)`;
    const pct = Math.min(100, Math.round((stats.totalLoad / stats.maxLoad) * 100));
    const bar = document.getElementById('load-bar');
    bar.style.width = `${pct}%`;
    bar.style.backgroundColor = stats.totalLoad > 15 ? 'var(--danger)' : 'var(--accent)';
}

function createTaskCard(task, showMoveToday = false) {
    const folderBadge = task.folder
        ? `<span class="folder-pill" style="background:${task.folder.color}">${task.folder.name}</span>`
        : '';
    const timeInfo = task.reminderTime ? ` · Напомнить в ${task.reminderTime.slice(0, 5)}` : '';
    const moveBtn = showMoveToday && task.scheduledDate !== todayStr
        ? `<button class="btn-outline" onclick="moveToToday(${task.id})">На сегодня</button>`
        : '';
    const splitBtn = !task.completed && task.estimatedMinutes >= 60
        ? `<button class="btn-outline" onclick="splitTask(${task.id})">Разбить</button>`
        : '';

    return `
        <div class="task-item ${task.completed ? 'done' : ''}">
            <div class="task-left">
                <input type="checkbox" ${task.completed ? 'checked' : ''} onchange="toggleTask(${task.id})">
                <div>
                    <div style="display:flex; align-items:center; gap:8px; margin-bottom:4px;">
                        ${folderBadge}
                        <strong>${task.title}</strong>
                    </div>
                    <div class="muted" style="font-size:0.8rem;">
                        ${task.estimatedMinutes} мин · Сложность ${task.cognitiveLoad}/5${timeInfo}
                    </div>
                </div>
            </div>
            <div class="header-actions">
                ${moveBtn}
                ${splitBtn}
                <button class="btn-outline" onclick="startTaskTimer('${task.title}', ${task.estimatedMinutes})">Фокус</button>
                <button class="btn-ghost" onclick="deleteTask(${task.id})">✕</button>
            </div>
        </div>
    `;
}

function renderTodayTasks() {
    const container = document.getElementById('today-tasks-list');
    const todayTasks = allTasks.filter(t => t.scheduledDate === todayStr);
    if (!todayTasks.length) {
        container.innerHTML = `<div class="card muted">На сегодня задач нет. Отдыхайте или добавьте новую.</div>`;
        return;
    }
    container.innerHTML = todayTasks.map(t => createTaskCard(t, false)).join('');
}

function renderUpcomingTasks() {
    const container = document.getElementById('upcoming-tasks-list');
    if (!allTasks.length) {
        container.innerHTML = `<div class="card muted">Список будущих задач пуст.</div>`;
        return;
    }
    const grouped = allTasks.reduce((acc, t) => {
        acc[t.scheduledDate] = acc[t.scheduledDate] || [];
        acc[t.scheduledDate].push(t);
        return acc;
    }, {});

    container.innerHTML = Object.entries(grouped).map(([date, tasks]) => `
        <div>
            <div class="date-group-title">${date === todayStr ? 'Сегодня (' + date + ')' : date}</div>
            <div class="task-list">${tasks.map(t => createTaskCard(t, true)).join('')}</div>
        </div>
    `).join('');
}

function renderFolders() {
    const grid = document.getElementById('folders-grid');
    if (!allFolders.length) {
        grid.innerHTML = `<div class="muted">Создайте первую папку для учебного предмета выше.</div>`;
        return;
    }
    grid.innerHTML = allFolders.map(f => {
        const count = allTasks.filter(t => t.folder && t.folder.id === f.id && !t.completed).length;
        return `
            <div class="card folder-card" style="border-left-color: ${f.color}">
                <div>
                    <strong>${f.name}</strong>
                    <div class="muted" style="font-size:0.8rem;">Активных задач: ${count}</div>
                </div>
                <button class="btn-ghost" onclick="deleteFolder(${f.id})">Удалить</button>
            </div>
        `;
    }).join('');
}

async function createFolder(e) {
    e.preventDefault();
    await fetch('/api/folders', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            name: document.getElementById('folder-name').value,
            color: document.getElementById('folder-color').value
        })
    });
    document.getElementById('folder-name').value = '';
    refreshAll();
}

async function deleteFolder(id) {
    await fetch(`/api/folders/${id}`, { method: 'DELETE' });
    refreshAll();
}

function openTaskModal() {
    const select = document.getElementById('m-folder');
    select.innerHTML = `<option value="">Без предмета</option>` +
        allFolders.map(f => `<option value="${f.id}">${f.name}</option>`).join('');
    document.getElementById('m-date').value = todayStr;
    document.getElementById('task-modal').classList.remove('hidden');
}

function closeTaskModal() {
    document.getElementById('task-modal').classList.add('hidden');
}

async function submitNewTask(e) {
    e.preventDefault();
    const folderId = document.getElementById('m-folder').value;
    const reminderTime = document.getElementById('m-time').value;
    const payload = {
        title: document.getElementById('m-title').value,
        description: document.getElementById('m-desc').value,
        cognitiveLoad: Number(document.getElementById('m-load').value),
        scheduledDate: document.getElementById('m-date').value,
        estimatedMinutes: Number(document.getElementById('m-minutes').value),
        reminderTime: reminderTime ? reminderTime + ':00' : null
    };
    const url = folderId ? `/api/tasks?folderId=${folderId}` : '/api/tasks';
    await fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    });
    closeTaskModal();
    refreshAll();
}

async function toggleTask(id) {
    await fetch(`/api/tasks/${id}/toggle`, { method: 'PATCH' });
    refreshAll();
}

async function moveToToday(id) {
    await fetch(`/api/tasks/${id}/move-today`, { method: 'PATCH' });
    refreshAll();
}

async function splitTask(id) {
    await fetch(`/api/tasks/${id}/split`, { method: 'POST' });
    refreshAll();
}

async function deleteTask(id) {
    await fetch(`/api/tasks/${id}`, { method: 'DELETE' });
    refreshAll();
}

async function postponeToday() {
    await fetch('/api/tasks/postpone-today', { method: 'POST' });
    refreshAll();
}

async function loadDemoWorkspace() {
    await fetch('/api/demo', { method: 'POST' });
    refreshAll();
}

function startTaskTimer(title, minutes) {
    resetTimer();
    timerSeconds = minutes * 60;
    updateTimerText();
    document.getElementById('timer-active-task').innerText = title;
}

function toggleTimer() {
    const btn = document.getElementById('timer-toggle-btn');
    if (timerInterval) {
        clearInterval(timerInterval);
        timerInterval = null;
        btn.innerText = 'Продолжить';
    } else {
        btn.innerText = 'Пауза';
        timerInterval = setInterval(() => {
            if (timerSeconds > 0) {
                timerSeconds--;
                updateTimerText();
            } else {
                clearInterval(timerInterval);
                alert('Сессия завершена!');
            }
        }, 1000);
    }
}

function resetTimer() {
    clearInterval(timerInterval);
    timerInterval = null;
    timerSeconds = 25 * 60;
    document.getElementById('timer-toggle-btn').innerText = 'Старт';
    updateTimerText();
}

function updateTimerText() {
    const m = String(Math.floor(timerSeconds / 60)).padStart(2, '0');
    const s = String(timerSeconds % 60).padStart(2, '0');
    document.getElementById('timer-display').innerText = `${m}:${s}`;
}

initTheme();
refreshAll();
