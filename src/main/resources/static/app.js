let timerSeconds = 25 * 60;
let timerInterval = null;

document.getElementById('t-deadline').valueAsDate = new Date(Date.now() + 4 * 86400000);

async function fetchSchedule() {
    const res = await fetch('/api/schedule');
    const slots = await res.json();
    renderSchedule(slots);
}

async function loadDemo() {
    const res = await fetch('/api/demo', { method: 'POST' });
    renderSchedule(await res.json());
}

async function triggerEmergency() {
    const res = await fetch('/api/emergency/lost-days?days=2', { method: 'POST' });
    renderSchedule(await res.json());
}

async function resetEmergency() {
    const res = await fetch('/api/emergency/reset', { method: 'POST' });
    updateEnergyUI(4);
    renderSchedule(await res.json());
}

async function setEnergy(level) {
    const res = await fetch(`/api/energy?level=${level}`, { method: 'POST' });
    const data = await res.json();
    updateEnergyUI(data.energyLevel);
    renderSchedule(data.schedule);
}

function updateEnergyUI(level) {
    document.querySelectorAll('.energy-btn').forEach(btn => {
        btn.classList.toggle('active', Number(btn.dataset.level) === level);
    });
    const descriptions = {
        1: 'Уровень 1/5: режим восстановления. Максимум 1 час легких задач в день.',
        2: 'Уровень 2/5: пониженный ресурс. Максимум 2 часа работы без перегруза.',
        3: 'Уровень 3/5: умеренный темп. До 3 часов фокуса.',
        4: 'Уровень 4/5: рабочий поток. До 4 часов фокуса в день с перерывами.',
        5: 'Уровень 5/5: пик продуктивности! Максимум 5 часов глубокой работы.'
    };
    document.getElementById('energy-desc').innerText = descriptions[level];
}

async function addTask(e) {
    e.preventDefault();
    const payload = {
        title: document.getElementById('t-title').value,
        totalMinutes: Number(document.getElementById('t-minutes').value),
        cognitiveLoad: Number(document.getElementById('t-load').value),
        deadline: document.getElementById('t-deadline').value
    };
    await fetch('/api/tasks', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    });
    document.getElementById('t-title').value = '';
    fetchSchedule();
}

function renderSchedule(slots) {
    const container = document.getElementById('schedule-container');
    document.getElementById('slots-count').innerText = `${slots.length} фокус-сессий`;

    if (!slots.length) {
        container.innerHTML = `<div class="empty-box">Нет запланированных задач.</div>`;
        return;
    }

    const grouped = slots.reduce((acc, slot) => {
        acc[slot.date] = acc[slot.date] || [];
        acc[slot.date].push(slot);
        return acc;
    }, {});

    container.innerHTML = Object.entries(grouped).map(([date, daySlots]) => {
        const totalDayLoad = daySlots.reduce((sum, s) => sum + s.task.cognitiveLoad, 0);
        const cards = daySlots.map(slot => {
            const isDanger = slot.energyAdvice.includes('Риск');
            return `
                <div class="slot-card ${isDanger ? 'danger' : ''}">
                    <div>
                        <div class="badges">
                            <span class="badge-time">${slot.startTime.slice(0, 5)} (${slot.durationMinutes} мин)</span>
                            <span class="badge-load">Нагрузка: ${slot.task.cognitiveLoad}/5</span>
                        </div>
                        <div class="slot-title">${slot.task.title}</div>
                        <div class="slot-advice">${slot.energyAdvice}</div>
                    </div>
                    <button onclick="selectForTimer('${slot.task.title}', ${slot.durationMinutes})" class="btn-secondary">
                        В таймер
                    </button>
                </div>
            `;
        }).join('');

        return `
            <div class="day-block">
                <div class="day-title">
                    <span>Дата: ${date}</span>
                    <span style="font-size: 0.8rem; color: #94a3b8;">Нагрузка дня: ${totalDayLoad} ед.</span>
                </div>
                ${cards}
            </div>
        `;
    }).join('');
}

function selectForTimer(title, minutes) {
    resetTimer();
    timerSeconds = minutes * 60;
    updateTimerDisplay();
    document.getElementById('timer-task').innerText = `Активно: ${title}`;
}

function toggleTimer() {
    const btn = document.getElementById('timer-btn');
    if (timerInterval) {
        clearInterval(timerInterval);
        timerInterval = null;
        btn.innerText = 'Продолжить';
    } else {
        btn.innerText = 'Пауза';
        timerInterval = setInterval(() => {
            if (timerSeconds > 0) {
                timerSeconds--;
                updateTimerDisplay();
            } else {
                clearInterval(timerInterval);
                alert('Сессия фокуса завершена! Сделайте 10 минут перерыва.');
            }
        }, 1000);
    }
}

function resetTimer() {
    clearInterval(timerInterval);
    timerInterval = null;
    timerSeconds = 25 * 60;
    document.getElementById('timer-btn').innerText = 'Старт';
    updateTimerDisplay();
}

function updateTimerDisplay() {
    const m = String(Math.floor(timerSeconds / 60)).padStart(2, '0');
    const s = String(timerSeconds % 60).padStart(2, '0');
    document.getElementById('timer-display').innerText = `${m}:${s}`;
}

fetchSchedule();
