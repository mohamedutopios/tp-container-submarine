'use strict';

// ── Polling config ────────────────────────────────────────────
const POLL_INTERVAL_MS = 1000;

// ── Horloge ───────────────────────────────────────────────────
function updateClock() {
    const el = document.getElementById('clock');
    if (!el) return;
    const now = new Date();
    el.textContent = now.toTimeString().slice(0, 8);
}
setInterval(updateClock, 1000);
updateClock();

// ── Helpers ───────────────────────────────────────────────────
function set(id, val) {
    const el = document.getElementById(id);
    if (el) el.textContent = val ?? '--';
}

function setWidth(id, pct) {
    const el = document.getElementById(id);
    if (el) el.style.width = Math.min(100, Math.max(0, pct)) + '%';
}

function setClass(id, classes) {
    const el = document.getElementById(id);
    if (el) el.className = classes;
}

function colorClass(val, warnThreshold, critThreshold, invert = false) {
    if (!invert) {
        if (val >= critThreshold) return 'crit';
        if (val >= warnThreshold) return 'warn';
        return 'ok';
    } else {
        if (val <= critThreshold) return 'crit';
        if (val <= warnThreshold) return 'warn';
        return 'ok';
    }
}

function gaugeClass(val, warnThreshold, critThreshold, invert = false) {
    if (!invert) {
        if (val >= critThreshold) return 'gauge-fill crit';
        if (val >= warnThreshold) return 'gauge-fill warn';
        return 'gauge-fill ok';
    } else {
        if (val <= critThreshold) return 'gauge-fill crit';
        if (val <= warnThreshold) return 'gauge-fill warn';
        return 'gauge-fill ok';
    }
}

// ── Mise à jour principale ────────────────────────────────────
function update(s) {

    // Header
    set('mission-name', s.missionName);
    const badge = document.getElementById('status-badge');
    if (badge) {
        badge.textContent = s.globalStatus;
        badge.className = 'status-badge ' + s.globalStatus;
    }

    // ── Navigation ─────────────────────────────────────────────
    set('depth-value', s.depth.toFixed(1));
    set('speed-value', s.speed.toFixed(1));
    set('heading-value', s.heading.toFixed(0) + '°');
    set('nav-mode', s.navigationMode);

    // Jauge profondeur
    const depthPct = Math.min(100, (s.depth / s.maxDepth) * 100);
    setWidth('depth-bar', depthPct);
    set('depth-pct-label', depthPct.toFixed(0) + '% max');

    // Classe couleur profondeur
    const depthVal = document.getElementById('depth-number');
    if (depthVal) {
        depthVal.className = 'depth-number ' + colorClass(s.depth, 350, 430);
    }

    // Boussole
    const needle = document.getElementById('compass-needle');
    if (needle) needle.style.transform = `rotate(${s.heading}deg)`;
    set('compass-heading', Math.round(s.heading) + '°');

    // Coordonnées
    set('lat-value', s.latitude.toFixed(4) + '° N');
    set('lon-value', s.longitude.toFixed(4) + '° E');

    // ── Réacteur / Propulsion ───────────────────────────────────
    set('reactor-power', s.reactorPower);
    set('reactor-status', s.reactorStatus);
    set('turbine-rpm', s.turbineRpm.toLocaleString());
    set('coolant-temp', s.coolantTemp.toFixed(1) + ' °C');

    // Anneau SVG réacteur
    const circle = document.getElementById('reactor-circle');
    if (circle) {
        const circumference = 2 * Math.PI * 30;
        const dasharray = (s.reactorPower / 100) * circumference;
        circle.style.strokeDasharray = `${dasharray} ${circumference}`;
        circle.style.stroke = s.reactorPower > 90 ? 'var(--red)' :
                              s.reactorPower > 70 ? 'var(--yellow)' : 'var(--teal)';
    }

    // Jauges propulsion
    setWidth('reactor-bar', s.reactorPower);
    setClass('reactor-bar', gaugeClass(s.reactorPower, 80, 92));

    // ── Systèmes vitaux ─────────────────────────────────────────
    const o2Pct = Math.min(100, (s.oxygenLevel / 21.0) * 100);
    setWidth('o2-bar', o2Pct);
    setClass('o2-bar', gaugeClass(s.oxygenLevel, 19.8, 19.0, true));
    set('o2-val', s.oxygenLevel.toFixed(2) + ' %');

    const co2Pct = Math.min(100, (s.co2Level / 1.5) * 100);
    setWidth('co2-bar', co2Pct);
    setClass('co2-bar', gaugeClass(s.co2Level, 0.7, 1.0));
    set('co2-val', s.co2Level.toFixed(3) + ' %');

    setWidth('hull-bar', Math.min(100, (s.hullPressure / 50) * 100));
    set('hull-val', s.hullPressure.toFixed(2) + ' bar');

    setWidth('temp-bar', Math.min(100, ((s.internalTemp - 15) / 20) * 100));
    set('temp-val', s.internalTemp.toFixed(1) + ' °C');

    setWidth('humidity-bar', s.humidity);
    set('humidity-val', s.humidity.toFixed(1) + ' %');

    // ── Énergie ─────────────────────────────────────────────────
    setWidth('battery-bar', s.batteryLevel);
    setClass('battery-bar', gaugeClass(s.batteryLevel, 30, 15, true));
    set('battery-val', s.batteryLevel + ' %');
    set('power-source', s.powerSource);
    set('power-cons', s.powerConsumption.toFixed(1) + ' kW');
    set('power-gen', s.powerGeneration.toFixed(1) + ' kW');

    // ── Communications ──────────────────────────────────────────
    const commDot = document.getElementById('comm-dot');
    if (commDot) commDot.className = 'comm-dot ' + s.commStatus;
    set('comm-status', s.commStatus);
    set('last-contact', s.lastContact);
    setWidth('signal-bar', s.signalStrength);
    set('signal-val', s.signalStrength + ' %');

    // ── Sonar ───────────────────────────────────────────────────
    set('sonar-range', s.sonarRange + ' m');
    set('sonar-status', s.sonarActive ? 'ACTIF' : 'INACTIF');

    const sweepLine = document.getElementById('sonar-sweep-line');
    if (sweepLine) {
        sweepLine.style.animationPlayState = s.sonarActive ? 'running' : 'paused';
    }

    // Table contacts sonar
    const tbody = document.getElementById('sonar-contacts-body');
    if (tbody && s.sonarContacts) {
        tbody.innerHTML = s.sonarContacts.map(c => `
            <tr>
                <td>${c.id}</td>
                <td>${c.type}</td>
                <td>${c.bearing.toFixed(0)}°</td>
                <td>${(c.distance / 1000).toFixed(1)} km</td>
                <td class="threat-${c.threat}">${c.threat}</td>
            </tr>
        `).join('');

        // Points sur le sonar
        updateSonarDots(s);
    }

    // ── Alertes ─────────────────────────────────────────────────
    const alertList = document.getElementById('alert-list');
    if (alertList) {
        if (!s.activeAlerts || s.activeAlerts.length === 0) {
            alertList.innerHTML = '<div class="no-alerts">✔ AUCUNE ALERTE ACTIVE</div>';
        } else {
            alertList.innerHTML = s.activeAlerts.map(a => `
                <div class="alert-item ${a.severity}">
                    <div class="alert-dot"></div>
                    <div class="alert-content">
                        <div class="alert-code">[${a.code}] — ${a.system}</div>
                        <div class="alert-msg">${a.message}</div>
                    </div>
                    <div class="alert-time">${a.time}</div>
                </div>
            `).join('');
        }
    }

    // Compteur alertes dans le header
    const alertCount = document.getElementById('alert-count');
    if (alertCount && s.activeAlerts) {
        const n = s.activeAlerts.length;
        alertCount.textContent = n > 0 ? `⚠ ${n}` : '';
        alertCount.style.color = s.activeAlerts.some(a => a.severity === 'CRITICAL') ?
            'var(--red)' : 'var(--yellow)';
    }

    // ── Armement ────────────────────────────────────────────────
    set('torpedoes', `${s.torpedoesLoaded} / ${s.torpedoesTotal}`);
    set('weapons-armed', s.weaponSystemsArmed ? '⚠ ARMÉ' : 'SÉCURISÉ');
    const armedEl = document.getElementById('weapons-armed');
    if (armedEl) armedEl.style.color = s.weaponSystemsArmed ? 'var(--red)' : 'var(--green)';
}

// ── Sonar graphique ───────────────────────────────────────────
function updateSonarDots(s) {
    const svg = document.getElementById('sonar-svg');
    if (!svg) return;

    // Supprimer anciens contacts
    svg.querySelectorAll('.sonar-contact-dot').forEach(el => el.remove());

    if (!s.sonarContacts) return;

    const cx = 100, cy = 100, maxR = 85;

    s.sonarContacts.forEach(c => {
        const rad  = (c.bearing - 90) * Math.PI / 180;
        const dist = Math.min(1, c.distance / s.sonarRange);
        const r    = dist * maxR;
        const x    = cx + r * Math.cos(rad);
        const y    = cy + r * Math.sin(rad);

        const color = c.threat === 'HIGH' ? '#ff1744' :
                      c.threat === 'MEDIUM' ? '#ffd740' : '#00d4d4';

        const dot = document.createElementNS('http://www.w3.org/2000/svg', 'circle');
        dot.setAttribute('cx', x.toFixed(1));
        dot.setAttribute('cy', y.toFixed(1));
        dot.setAttribute('r', c.threat === 'HIGH' ? 5 : 4);
        dot.setAttribute('fill', color);
        dot.setAttribute('class', 'sonar-contact-dot');
        dot.style.filter = `drop-shadow(0 0 4px ${color})`;
        svg.appendChild(dot);

        // Anneau pulsant pour menaces HIGH
        if (c.threat === 'HIGH' || c.threat === 'MEDIUM') {
            const ring = document.createElementNS('http://www.w3.org/2000/svg', 'circle');
            ring.setAttribute('cx', x.toFixed(1));
            ring.setAttribute('cy', y.toFixed(1));
            ring.setAttribute('r', 8);
            ring.setAttribute('fill', 'none');
            ring.setAttribute('stroke', color);
            ring.setAttribute('stroke-width', '1');
            ring.setAttribute('opacity', '0.4');
            ring.setAttribute('class', 'sonar-contact-dot');
            svg.appendChild(ring);
        }
    });
}

// ── Fetch & Poll ──────────────────────────────────────────────
async function fetchStatus() {
    try {
        const res = await fetch('/api/status');
        if (!res.ok) return;
        const data = await res.json();
        update(data);
    } catch (e) {
        console.warn('Fetch error:', e);
    }
}

// Premier fetch immédiat puis polling
fetchStatus();
setInterval(fetchStatus, POLL_INTERVAL_MS);
