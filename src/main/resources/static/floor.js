'use strict';

const byId = id => document.getElementById(id);
const h = React.createElement;
const labels = {free: 'Свободен', active: 'В игре', booked: 'Бронь', offline: 'Сервис'};
const time = new Intl.DateTimeFormat('ru-RU', {
    timeZone: 'Asia/Almaty', hour: '2-digit', minute: '2-digit'
});
const date = new Intl.DateTimeFormat('ru-RU', {
    timeZone: 'Asia/Almaty', day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit'
});
let offset = 0;
const serverNow = () => Date.now() + offset;
function countdown(ms) {
    const seconds = Math.max(0, Math.ceil(ms / 1000));
    return [Math.floor(seconds / 3600), Math.floor(seconds / 60) % 60, seconds % 60]
        .map(n => String(n).padStart(2, '0')).join(':');
}

function status(pc, now) {
    if (pc.maintenance) return 'offline';
    const slot = pc.slots.find(s => s.start <= now && s.end > now);
    return !slot ? 'free' : slot.active ? 'active' : 'booked';
}

function Station({pc, now}) {
    const state = status(pc, now);
    const next = pc.slots.find(s => s.end > now);
    let note = pc.rate + ' ₸/ч';
    if (state === 'active') note = countdown(next.end - now);
    else if (state === 'booked') note = 'До ' + time.format(next.end);
    else if (next && next.start - now < 86400000) note = 'Бронь ' + time.format(next.start);
    return h('button', {className: 'pc ' + state, onClick: () => openBooking(pc),
        disabled: pc.maintenance && !byId('equipment'), title: pc.hardware},
        h('span', {className:'row'}, h('strong', null, pc.code), h('i', {className:'monitor'})),
        h('span', {className:'status'}, labels[state]), h('span', {className:'note'}, note));
}

function Floor() {
    const [stations, setStations] = React.useState([]);
    const [now, setNow] = React.useState(serverNow);
    const [failed, setFailed] = React.useState(false);
    const [filter, setFilter] = React.useState('Все зоны');
    React.useEffect(() => {
        let loading = false;
        async function refresh() {
            if (loading || document.hidden) return;
            loading = true;
            try {
                const response = await fetch('/api/floor');
                if (response.redirected) return location.assign('/login');
                if (!response.ok) throw new Error();
                const data = await response.json();
                offset = data.now - Date.now();
                setStations(data.stations);
                setNow(data.now);
                setFailed(false);
            } catch {
                setFailed(true);
            } finally {
                loading = false;
            }
        }
        refresh();
        const poll = setInterval(refresh, 5000);
        const tick = setInterval(() => {
            const instant = serverNow();
            setNow(instant);
            document.querySelectorAll('.timer').forEach(timer => {
                timer.textContent = countdown(Number(timer.closest('article').dataset.deadline) - instant);
            });
        }, 1000);
        document.addEventListener('visibilitychange', refresh);
        return () => {
            clearInterval(poll);
            clearInterval(tick);
            document.removeEventListener('visibilitychange', refresh);
        };
    }, []);
    const zones = [...new Set(stations.map(s => s.zone))];
    const visible = filter === 'Все зоны' ? stations : stations.filter(pc => pc.zone === filter);
    return h(React.Fragment, null,
        h('div', {className:'filters'}, ['Все зоны', ...zones].map(zone =>
            h('button', {key:zone, className: zone === filter ? 'selected' : 'ghost',
                'aria-pressed':zone === filter, onClick:() => setFilter(zone)}, zone))),
        h('div', {className:'legend'}, Object.entries(labels).map(([key, name]) =>
            h('span', {key, className:'status ' + key}, name + ' · ' + visible.filter(p => status(p, now) === key).length))),
        failed && h('p', {className:'error', role:'alert'}, 'Нет связи с залом. Повторяем подключение…'),
        zones.filter(z => filter === 'Все зоны' || z === filter).map(zone => {
            const pcs = stations.filter(pc => pc.zone === zone);
            return h('section', {className:'zone', key:zone},
                h('div', {className:'zone-name'}, h('h2', null, zone), pcs[0].rate + ' ₸/час'),
                h('div', {className:'grid'}, pcs.map(pc => h(Station, {pc, now, key:pc.id}))));
        }));
}

const dialog = byId('reservation');
const form = byId('booking');
let selected;
function updateQuote() {
    const later = byId('when').value === 'later';
    byId('start-label').hidden = !later;
    form.elements.start.disabled = !later;
    const minutes = Number(form.elements.minutes.value);
    byId('cost').textContent = Math.ceil(selected.rate * minutes / 60) + ' ₸';
    const start = later ? Date.parse(form.elements.start.value + '+05:00') : serverNow();
    const conflict = selected.slots.some(s => s.start < start + minutes * 60000 && s.end > start);
    const submit = byId('submit-booking');
    submit.disabled = conflict;
    submit.textContent = conflict ? 'Интервал занят' : later ? 'Забронировать' : 'Начать игру';
}
function openBooking(pc) {
    selected = pc;
    form.reset();
    form.hidden = pc.maintenance;
    byId('station').textContent = pc.code + ' · ' + pc.zone;
    byId('spec').textContent = pc.hardware + ' · ' + pc.rate + ' ₸/ч';
    form.elements.computerId.value = pc.id;
    const busy = status(pc, serverNow()) !== 'free';
    byId('when').value = busy ? 'later' : 'now';
    const schedule = byId('schedule');
    schedule.hidden = !pc.slots.length;
    schedule.open = busy;
    schedule.querySelector('div').replaceChildren(...pc.slots.map(slot => {
        const line = document.createElement('p');
        line.textContent = date.format(slot.start) + ' – ' + date.format(slot.end);
        return line;
    }));
    updateQuote();
    dialog.showModal();
}
function equipment(pc) {
    dialog.close();
    const editor = byId('equipment');
    const fields = editor.querySelector('form').elements;
    fields.id.value = pc?.id ?? '';
    fields.code.value = pc?.code ?? '';
    fields.hardware.value = pc?.hardware ?? '';
    fields.zoneId.selectedIndex = 0;
    if (pc) fields.zoneId.value = pc.zoneId;
    fields.maintenance.checked = !!pc?.maintenance;
    editor.showModal();
}
form.addEventListener('input', updateQuote);
byId('edit-pc')?.addEventListener('click', () => equipment(selected));
byId('add-pc')?.addEventListener('click', () => equipment(null));
document.querySelectorAll('.close').forEach(button =>
    button.addEventListener('click', () => button.closest('dialog').close()));

// Refresh server-rendered sections without losing an amount being entered.
async function refreshActivity() {
    if (document.hidden || document.querySelector('dialog[open]')) return;
    try {
        const response = await fetch(location.pathname + location.search);
        if (response.redirected) return location.assign('/login');
        if (!response.ok) return;
        const page = new DOMParser().parseFromString(await response.text(), 'text/html');
        for (const id of ['games', 'money', 'history']) {
            const old = byId(id);
            if (old.matches(':focus-within') || old.querySelector('input[name="amount"]')?.value) continue;
            if (page.getElementById(id)) old.replaceWith(page.getElementById(id));
        }
        const wallet = document.querySelector('.wallet-link');
        if (wallet) wallet.replaceWith(page.querySelector('.wallet-link'));
    } catch {
        // The floor reports connection errors and both requests retry independently.
    }
}
setInterval(refreshActivity, 10000);
ReactDOM.createRoot(byId('floor')).render(h(Floor));
