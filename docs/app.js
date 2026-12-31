(() => {
  const REPO = 'Leandromeda/nfc-pulse';
  const LATEST_FALLBACK_APK = `https://github.com/${REPO}/releases/latest/download/NFC-Pulse-latest.apk`;

  const MODES = {
    chameleon: {
      title: 'Chameleon Ultra & Lite Integrado',
      desc: 'Controle os 8 slots HF/LF via BLE ou USB-C, clone tags 13.56 MHz e 125 kHz (EM410X, HID Prox, T5577), colete nonces MFKey32, faça sniffing e personalize LEDs e botões.',
      badge: 'HF + LF'
    },
    read: {
      title: 'Leitura & Inspeção Profunda',
      desc: 'Identifica fabricante (ISO 7816-6), modelo do chip (NTAG, MIFARE, DESFire, ISO-DEP, FeliCa), UID em 3 formatos, memória e registros NDEF.',
      badge: '13.56 MHz'
    },
    write: {
      title: 'Gravador NDEF Multi-Registro',
      desc: 'Transmite pacotes de Wi-Fi (WSC), vCard, PIX, Social, Bluetooth OOB e Smart Poster em modo simples ou gravação contínua em lote.',
      badge: 'NDEF Write'
    },
    clone: {
      title: 'Clonagem 1:1 e 1:N em Lote',
      desc: 'Captura os registros NDEF da tag origem para o buffer seguro do aparelho e replica em uma ou dezenas de tags destino.',
      badge: 'Clone 1:N'
    },
    hce: {
      title: 'Emulação de Cartão (HCE Type 4)',
      desc: 'Transforma o smartphone em uma tag NFC Forum Type 4 (AID D2760000850101) ou AID personalizado com monitor APDU ao vivo.',
      badge: 'Host APDU'
    },
    auto: {
      title: 'Motor de Automações por Toque',
      desc: 'Ao encostar uma tag vinculada, executa uma fila de ações: Lanterna, Volume, Voz TTS, Apps, Notificações e Webhooks HTTP.',
      badge: '12 Ações'
    },
    apdu: {
      title: 'Console APDU & Dump de Memória Hex',
      desc: 'Troca frames C-APDU / R-APDU com cartões ISO-DEP (EMV, DESFire) e lê setores MIFARE Classic ou páginas NTAG em Hex + ASCII.',
      badge: 'SW 9000'
    }
  };

  let currentMode = 'chameleon';
  const canvas = document.getElementById('nfcStageCanvas');
  const ctx = canvas.getContext('2d');

  // Interactive mode switching
  document.querySelectorAll('.stage-tab').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.stage-tab').forEach((b) => {
        b.classList.remove('active');
        b.setAttribute('aria-selected', 'false');
      });
      btn.classList.add('active');
      btn.setAttribute('aria-selected', 'true');
      currentMode = btn.dataset.mode;
      const meta = MODES[currentMode];
      document.getElementById('stageTitle').textContent = meta.title;
      document.getElementById('stageDesc').textContent = meta.desc;
      document.getElementById('stageBadge').textContent = meta.badge;
    });
  });

  function roundRect(x, y, w, h, r, fill, stroke, lineW = 2) {
    ctx.beginPath();
    ctx.roundRect(x, y, w, h, r);
    if (fill) { ctx.fillStyle = fill; ctx.fill(); }
    if (stroke) { ctx.strokeStyle = stroke; ctx.lineWidth = lineW; ctx.stroke(); }
  }

  function drawMorphBlob(cx, cy, r, wobble, color = '#d99bff', asCard = false, glasses = false) {
    const rx = r * (1 + wobble * 0.08);
    const ry = r * 0.85 * (1 - wobble * 0.07);
    if (asCard) {
      roundRect(cx - rx * 1.1, cy - ry * 0.85, rx * 2.2, ry * 1.7, 14, color, 'rgba(255,255,255,0.4)', 2);
      roundRect(cx - rx * 0.88, cy - ry * 0.55, rx * 0.36, ry * 0.36, 4, '#f59e0b');
    } else {
      ctx.beginPath();
      ctx.moveTo(cx - rx * 0.88, cy + ry * 0.62);
      ctx.bezierCurveTo(cx - rx * 1.2, cy + ry * 0.18, cx - rx * 1.08, cy - ry * 0.32, cx - rx * 0.68, cy - ry * 0.44);
      ctx.bezierCurveTo(cx - rx * 0.56, cy - ry * 1.08, cx - rx * 0.12, cy - ry * 1.06, cx, cy - ry * 0.86);
      ctx.bezierCurveTo(cx + rx * 0.16, cy - ry * 1.08, cx + rx * 0.60, cy - ry * 1.04, cx + rx * 0.68, cy - ry * 0.42);
      ctx.bezierCurveTo(cx + rx * 1.12, cy - ry * 0.30, cx + rx * 1.2, cy + ry * 0.22, cx + rx * 0.86, cy + ry * 0.64);
      ctx.bezierCurveTo(cx + rx * 0.44, cy + ry * 0.90, cx + rx * 0.16, cy + ry * 0.72, cx, cy + ry * 0.82);
      ctx.bezierCurveTo(cx - rx * 0.20, cy + ry * 0.92, cx - rx * 0.56, cy + ry * 0.88, cx - rx * 0.88, cy + ry * 0.62);
      ctx.closePath();
      ctx.fillStyle = color;
      ctx.fill();
      ctx.strokeStyle = 'rgba(255,255,255,0.28)';
      ctx.lineWidth = 2;
      ctx.stroke();
    }
    const ey = cy - ry * 0.08;
    const sp = rx * 0.34;
    const er = Math.max(2.6, r * 0.09);
    ctx.fillStyle = '#1a1026';
    ctx.beginPath(); ctx.arc(cx - sp, ey, er, 0, Math.PI * 2); ctx.fill();
    ctx.beginPath(); ctx.arc(cx + sp, ey, er, 0, Math.PI * 2); ctx.fill();
    if (glasses) {
      ctx.strokeStyle = '#00d4c4'; ctx.lineWidth = 2;
      ctx.beginPath(); ctx.arc(cx - sp, ey, er * 2.5, 0, Math.PI * 2); ctx.stroke();
      ctx.beginPath(); ctx.arc(cx + sp, ey, er * 2.5, 0, Math.PI * 2); ctx.stroke();
      ctx.beginPath(); ctx.moveTo(cx - sp + er * 2.5, ey); ctx.lineTo(cx + sp - er * 2.5, ey); ctx.stroke();
    }
    ctx.fillStyle = 'rgba(255,126,182,0.5)';
    ctx.beginPath(); ctx.arc(cx - sp - er * 1.5, ey + er * 1.6, er * 1.4, 0, Math.PI * 2); ctx.fill();
    ctx.beginPath(); ctx.arc(cx + sp + er * 1.5, ey + er * 1.6, er * 1.4, 0, Math.PI * 2); ctx.fill();
    ctx.beginPath();
    ctx.moveTo(cx - rx * 0.42, ey + ry * 0.24);
    ctx.quadraticCurveTo(cx, ey + ry * 0.48, cx + rx * 0.42, ey + ry * 0.24);
    ctx.strokeStyle = '#1a1026'; ctx.lineWidth = 2.4; ctx.lineCap = 'round'; ctx.stroke();
  }

  function drawFrame(now) {
    const t = (now / 1000) % 100;
    const w = canvas.width;
    const h = canvas.height;
    const cx = w / 2;
    const cy = h / 2;
    const wobble = Math.sin(t * 3.2);

    ctx.clearRect(0, 0, w, h);

    if (currentMode === 'chameleon') {
      const slotColors = ['#00d4c4', '#10b981', '#38bdf8', '#f59e0b', '#22c55e', '#06b6d4', '#f97316', '#14b8a6'];
      const activeSlot = Math.floor(t * 0.85) % 8;
      const skin = slotColors[activeSlot];
      const tongueReach = (Math.sin(t * 2.6) + 1) * 0.5;

      // 8 physical LED slot dots along the bottom
      for (let i = 0; i < 8; i++) {
        const lx = 112 + i * 42;
        const ly = h - 28;
        ctx.beginPath();
        ctx.arc(lx, ly, i === activeSlot ? 7.5 : 4.5, 0, Math.PI * 2);
        ctx.fillStyle = i === activeSlot ? slotColors[i] : 'rgba(155,177,194,0.22)';
        ctx.fill();
        ctx.fillStyle = '#9bb1c2';
        ctx.font = '600 10px JetBrains Mono, monospace';
        ctx.fillText(String(i + 1), lx - 3, ly + 18);
      }

      // RF ripples from curled spiral tail
      for (let i = 0; i < 2; i++) {
        const p = (t * 0.6 + i * 0.5) % 1;
        ctx.beginPath();
        ctx.arc(105, cy + 16, 18 + p * 46, 0, Math.PI * 2);
        ctx.strokeStyle = skin + Math.round((1 - p) * 110).toString(16).padStart(2, '0');
        ctx.lineWidth = 2.2;
        ctx.stroke();
      }

      // Curled spiral tail
      ctx.beginPath();
      ctx.moveTo(148, cy + 20);
      ctx.bezierCurveTo(88, cy + 32, 82, cy - 14, 118, cy - 14);
      ctx.bezierCurveTo(140, cy - 14, 138, cy + 10, 118, cy + 8);
      ctx.strokeStyle = skin;
      ctx.lineWidth = 9;
      ctx.lineCap = 'round';
      ctx.stroke();

      // Target HF/LF Card on the right
      const tagX = 392, tagY = cy - 34;
      roundRect(tagX, tagY, 92, 64, 12, '#132635', skin, 2.2);
      ctx.fillStyle = '#edf4f9';
      ctx.font = '600 11px JetBrains Mono, monospace';
      ctx.fillText(activeSlot % 2 === 0 ? 'HF 13.56M' : 'LF 125kHz', tagX + 12, cy - 4);
      ctx.fillStyle = skin;
      ctx.fillText('SLOT ' + (activeSlot + 1), tagX + 22, cy + 16);

      // Glowing electromagnetic chameleon tongue emerging cleanly from mouth
      const mouthX = 286, mouthY = cy + 9;
      const tx = mouthX + (tagX + 14 - mouthX) * tongueReach;
      const ty = mouthY - Math.sin(tongueReach * Math.PI) * 12;
      ctx.beginPath();
      ctx.moveTo(mouthX - 8, mouthY);
      ctx.lineTo(tx, ty);
      ctx.strokeStyle = '#ff6b9d';
      ctx.lineWidth = 4.5;
      ctx.lineCap = 'round';
      ctx.stroke();
      ctx.beginPath();
      ctx.arc(tx, ty, 6.5, 0, Math.PI * 2);
      ctx.fillStyle = '#ff6b9d';
      ctx.fill();

      // Stylized Chameleon body + casque crest drawn on top of mouth anchor
      ctx.beginPath();
      ctx.moveTo(142, cy + 20);
      ctx.bezierCurveTo(148, cy - 42, 224, cy - 48, 250, cy - 28);
      ctx.lineTo(265, cy - 46);
      ctx.bezierCurveTo(286, cy - 34, 298, cy - 10, 300, cy + 6);
      ctx.lineTo(282, cy + 16);
      ctx.bezierCurveTo(258, cy + 32, 190, cy + 34, 142, cy + 20);
      ctx.closePath();
      ctx.fillStyle = skin;
      ctx.fill();

      // Swiveling turret eye
      const ex = 266, ey = cy - 10;
      ctx.beginPath(); ctx.arc(ex, ey, 14, 0, Math.PI * 2); ctx.fillStyle = '#07121a'; ctx.fill();
      ctx.beginPath(); ctx.arc(ex, ey, 10, 0, Math.PI * 2); ctx.fillStyle = '#edf4f9'; ctx.fill();
      const ea = Math.sin(t * 2.1) * 0.6;
      ctx.beginPath(); ctx.arc(ex + Math.cos(ea) * 3.5, ey + Math.sin(ea) * 2.5, 4.5, 0, Math.PI * 2); ctx.fillStyle = '#07121a'; ctx.fill();
    } else if (currentMode === 'read') {
      for (let i = 0; i < 3; i++) {
        const p = (t * 0.55 + i * 0.33) % 1;
        ctx.beginPath();
        ctx.arc(cx, cy, 28 + p * 98, 0, Math.PI * 2);
        ctx.strokeStyle = `rgba(0, 212, 196, ${(1 - p) * 0.55})`;
        ctx.lineWidth = 2.5;
        ctx.stroke();
      }
      drawMorphBlob(cx - 82, cy - Math.abs(Math.sin(t * 2.4)) * 8, 46, wobble, '#d99bff');
      roundRect(cx + 36, cy - 34, 104, 68, 12, '#132635', '#00d4c4', 2.2);
      ctx.fillStyle = '#9bb1c2';
      ctx.font = '600 11px JetBrains Mono, monospace';
      ctx.fillText('UID 04:A2:F9', cx + 48, cy + 4);
    } else if (currentMode === 'write') {
      drawMorphBlob(112, cy, 44, wobble, '#d99bff');
      roundRect(w - 160, cy - 42, 102, 84, 12, '#132635', '#00d4c4', 2.2);
      const fillCycle = (t * 0.45) % 1;
      for (let i = 0; i < 3; i++) {
        const by = cy - 20 + i * 20;
        const frac = Math.max(0, Math.min(1, (fillCycle - i * 0.3) / 0.33));
        roundRect(w - 144, by, 70, 7, 4, 'rgba(255,255,255,0.1)');
        if (frac > 0) roundRect(w - 144, by, 70 * frac, 7, 4, frac >= 0.99 ? '#10b981' : '#00d4c4');
      }
      for (let i = 0; i < 3; i++) {
        const p = (t * 0.8 + i * 0.33) % 1;
        const px = 166 + (w - 340) * p;
        const py = cy - Math.sin(p * Math.PI) * 34;
        ctx.beginPath();
        ctx.arc(px, py, 6, 0, Math.PI * 2);
        ctx.fillStyle = i % 2 === 0 ? '#00d4c4' : '#38bdf8';
        ctx.fill();
      }
    } else if (currentMode === 'clone') {
      const phase2 = Math.floor(t / 2.2) % 2 === 1;
      const p = (t % 2.2) / 2.2;
      roundRect(42, cy - 36, 92, 72, 12, '#132635', phase2 ? '#10b981' : '#00d4c4', 2.2);
      drawMorphBlob(cx, cy, 44, wobble, phase2 ? '#00d4c4' : '#d99bff');
      roundRect(w - 134, cy - 36, 92, 72, 12, '#132635', phase2 ? '#38bdf8' : 'rgba(155,177,194,0.3)', 2.2);
      ctx.fillStyle = '#9bb1c2';
      ctx.font = '600 11px Inter, sans-serif';
      ctx.fillText('Tag Origem', 56, cy + 54);
      ctx.fillText('Tag Destino', w - 122, cy + 54);
      const sx = phase2 ? cx + 52 : 140;
      const ex = phase2 ? w - 140 : cx - 52;
      ctx.beginPath(); ctx.moveTo(sx, cy); ctx.lineTo(ex, cy);
      ctx.strokeStyle = phase2 ? 'rgba(56,189,248,0.35)' : 'rgba(0,212,196,0.35)';
      ctx.lineWidth = 3; ctx.stroke();
      ctx.beginPath(); ctx.arc(sx + (ex - sx) * p, cy, 6.5, 0, Math.PI * 2);
      ctx.fillStyle = phase2 ? '#38bdf8' : '#00d4c4'; ctx.fill();
    } else if (currentMode === 'hce') {
      for (let i = 0; i < 3; i++) {
        const p = (t * 0.65 + i * 0.33) % 1;
        ctx.beginPath();
        ctx.arc(cx - 24, cy, 38 + p * 105, -0.75, 0.75);
        ctx.strokeStyle = `rgba(0, 212, 196, ${(1 - p) * 0.75})`;
        ctx.lineWidth = 3.2; ctx.stroke();
      }
      drawMorphBlob(cx - 78, cy, 52, wobble * 0.4, '#00d4c4', true);
      roundRect(cx + 96, cy - 44, 74, 88, 12, '#11212e', '#38bdf8', 2);
      ctx.fillStyle = '#10b981';
      ctx.font = '600 11px JetBrains Mono, monospace';
      ctx.fillText('90 00', cx + 114, cy + 4);
    } else if (currentMode === 'auto') {
      const xs = [88, 200, 312, 424];
      const labels = ['Mascote', 'Lanterna', 'Voz TTS', 'Webhook'];
      const active = Math.floor(t * 1.4) % 4;
      for (let i = 0; i < 3; i++) {
        ctx.beginPath(); ctx.moveTo(xs[i], cy); ctx.lineTo(xs[i + 1], cy);
        ctx.strokeStyle = i < active ? '#00d4c4' : 'rgba(155,177,194,0.25)';
        ctx.lineWidth = 3.2; ctx.stroke();
      }
      drawMorphBlob(xs[0], cy, 30, wobble, '#d99bff');
      for (let idx = 1; idx < 4; idx++) {
        const x = xs[idx];
        const lit = idx <= active;
        if (idx === active) {
          ctx.beginPath(); ctx.arc(x, cy, 26, 0, Math.PI * 2);
          ctx.fillStyle = 'rgba(0, 212, 196, 0.22)'; ctx.fill();
        }
        ctx.beginPath(); ctx.arc(x, cy, 16, 0, Math.PI * 2);
        ctx.fillStyle = lit ? (idx === 3 ? '#10b981' : '#00d4c4') : '#1c2f3f'; ctx.fill();
      }
      xs.forEach((x, idx) => {
        ctx.fillStyle = '#9bb1c2'; ctx.font = '600 12px Inter, sans-serif'; ctx.textAlign = 'center';
        ctx.fillText(labels[idx], x, cy + 48);
      });
      ctx.textAlign = 'left';
    } else if (currentMode === 'apdu') {
      drawMorphBlob(96, cy, 42, wobble, '#d99bff', false, true);
      roundRect(w - 134, cy - 42, 78, 84, 12, '#132635', '#f59e0b', 2.2);
      const p = (t * 0.75) % 1;
      ctx.beginPath(); ctx.moveTo(150, cy - 18); ctx.lineTo(w - 142, cy - 18);
      ctx.strokeStyle = 'rgba(0,212,196,0.3)'; ctx.lineWidth = 2.5; ctx.stroke();
      ctx.beginPath(); ctx.arc(150 + (w - 292) * p, cy - 18, 6, 0, Math.PI * 2);
      ctx.fillStyle = '#00d4c4'; ctx.fill();
      ctx.beginPath(); ctx.moveTo(150, cy + 18); ctx.lineTo(w - 142, cy + 18);
      ctx.strokeStyle = 'rgba(245,158,11,0.3)'; ctx.lineWidth = 2.5; ctx.stroke();
      ctx.beginPath(); ctx.arc((w - 142) - (w - 292) * p, cy + 18, 6, 0, Math.PI * 2);
      ctx.fillStyle = '#f59e0b'; ctx.fill();
      ctx.fillStyle = '#9bb1c2'; ctx.font = '600 11px JetBrains Mono, monospace';
      ctx.fillText('TX: 00 A4 04 00 07 D2 76 ...', 158, cy - 32);
      ctx.fillStyle = '#f59e0b';
      ctx.fillText('RX: ... 90 00 (OK)', 196, cy + 40);
    }

    requestAnimationFrame(drawFrame);
  }
  requestAnimationFrame(drawFrame);

  // Fetch latest GitHub Release metadata for version, exact size, direct CDN link, and SHA-256
  function formatSize(bytes) {
    if (!bytes) return '—';
    return (bytes / (1024 * 1024)).toFixed(2) + ' MB';
  }

  async function hydrateRelease() {
    try {
      const res = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`, {
        headers: { Accept: 'application/vnd.github+json' }
      });
      if (!res.ok) throw new Error('Release não encontrada');
      const data = await res.json();
      const tag = data.tag_name || 'v1.0.0';
      const apkAsset = (data.assets || []).find((a) => a.name.endsWith('.apk') && !a.name.includes('latest'))
        || (data.assets || []).find((a) => a.name.endsWith('.apk'));

      document.getElementById('heroVersionLabel').textContent = tag;
      document.getElementById('dlVersionBadge').textContent = tag;
      if (data.html_url) {
        document.getElementById('releasePageLink').href = data.html_url;
      }

      if (apkAsset) {
        document.getElementById('heroApkSize').textContent = formatSize(apkAsset.size);
        // Use direct GitHub release download URL (clean Content-Length, no JS blob stalling)
        const dlUrl = apkAsset.browser_download_url || LATEST_FALLBACK_APK;
        document.getElementById('heroDownloadBtn').href = dlUrl;
        document.getElementById('headerDownloadBtn').href = dlUrl;
        document.getElementById('directApkLink').href = dlUrl;
      }

      const shaMatch = (data.body || '').match(/SHA-?256[:\s`]*([0-9a-fA-F]{64})/i);
      const shaEl = document.getElementById('apkSha256');
      if (shaMatch) {
        shaEl.textContent = shaMatch[1].toLowerCase();
      } else {
        shaEl.textContent = 'Disponível na página oficial da Release';
      }
    } catch {
      document.getElementById('heroApkSize').textContent = 'APK Assinado';
      document.getElementById('apkSha256').textContent = 'Verifique na página oficial de Releases no GitHub';
    }
  }

  document.getElementById('copyShaBtn').addEventListener('click', async () => {
    const val = document.getElementById('apkSha256').textContent.trim();
    if (!val || val.length < 32) return;
    try {
      await navigator.clipboard.writeText(val);
      const btn = document.getElementById('copyShaBtn');
      btn.textContent = 'Copiado!';
      setTimeout(() => { btn.textContent = 'Copiar'; }, 1800);
    } catch {
      // Clipboard API unavailable
    }
  });

  hydrateRelease();
})();
