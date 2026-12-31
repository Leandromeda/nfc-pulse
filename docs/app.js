(() => {
  const REPO = 'Leandromeda/nfc-pulse';
  const LATEST_FALLBACK_APK = `https://github.com/${REPO}/releases/latest/download/NFC-Pulse-latest.apk`;

  const MODES = {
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

  let currentMode = 'read';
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

  function drawFrame(now) {
    const t = (now / 1000) % 100;
    const w = canvas.width;
    const h = canvas.height;
    const cx = w / 2;
    const cy = h / 2;

    ctx.clearRect(0, 0, w, h);

    if (currentMode === 'read') {
      // Expanding concentric RF field waves
      for (let i = 0; i < 3; i++) {
        const p = (t * 0.55 + i * 0.33) % 1;
        ctx.beginPath();
        ctx.arc(cx, cy, 28 + p * 98, 0, Math.PI * 2);
        ctx.strokeStyle = `rgba(0, 212, 196, ${(1 - p) * 0.55})`;
        ctx.lineWidth = 2.5;
        ctx.stroke();
      }
      const hover = Math.sin(t * 2.4) * 8;
      // Smartphone
      roundRect(cx - 108 + hover, cy - 62, 68, 124, 14, '#11212e', '#edf4f9', 2.4);
      ctx.beginPath();
      ctx.arc(cx - 74 + hover, cy - 28, 7, 0, Math.PI * 2);
      ctx.fillStyle = '#00d4c4';
      ctx.fill();
      // NFC Tag
      roundRect(cx + 26, cy - 34, 96, 68, 12, '#132635', '#00d4c4', 2.2);
      ctx.beginPath();
      ctx.arc(cx + 96, cy, 12, 0, Math.PI * 2);
      ctx.strokeStyle = '#38bdf8';
      ctx.lineWidth = 2;
      ctx.stroke();
      ctx.fillStyle = '#9bb1c2';
      ctx.font = '600 11px JetBrains Mono, monospace';
      ctx.fillText('UID 04:A2:F9', cx + 34, cy + 4);
    } else if (currentMode === 'write') {
      roundRect(68, cy - 60, 66, 120, 14, '#11212e', '#edf4f9', 2.2);
      roundRect(w - 160, cy - 42, 102, 84, 12, '#132635', '#00d4c4', 2.2);
      // Filling bars on tag
      const fillCycle = (t * 0.45) % 1;
      for (let i = 0; i < 3; i++) {
        const by = cy - 20 + i * 20;
        const frac = Math.max(0, Math.min(1, (fillCycle - i * 0.3) / 0.33));
        roundRect(w - 144, by, 70, 7, 4, 'rgba(255,255,255,0.1)');
        if (frac > 0) roundRect(w - 144, by, 70 * frac, 7, 4, frac >= 0.99 ? '#10b981' : '#00d4c4');
      }
      // Flying data packets
      for (let i = 0; i < 3; i++) {
        const p = (t * 0.8 + i * 0.33) % 1;
        const px = 148 + (w - 320) * p;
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
      roundRect(cx - 34, cy - 58, 68, 116, 14, '#11212e', '#edf4f9', 2.2);
      roundRect(w - 134, cy - 36, 92, 72, 12, '#132635', phase2 ? '#38bdf8' : 'rgba(155,177,194,0.3)', 2.2);
      ctx.fillStyle = '#9bb1c2';
      ctx.font = '600 11px Inter, sans-serif';
      ctx.fillText('Tag Origem', 56, cy + 54);
      ctx.fillText('Tag Destino', w - 122, cy + 54);
      const sx = phase2 ? cx + 40 : 140;
      const ex = phase2 ? w - 140 : cx - 40;
      ctx.beginPath();
      ctx.moveTo(sx, cy);
      ctx.lineTo(ex, cy);
      ctx.strokeStyle = phase2 ? 'rgba(56,189,248,0.35)' : 'rgba(0,212,196,0.35)';
      ctx.lineWidth = 3;
      ctx.stroke();
      ctx.beginPath();
      ctx.arc(sx + (ex - sx) * p, cy, 6.5, 0, Math.PI * 2);
      ctx.fillStyle = phase2 ? '#38bdf8' : '#00d4c4';
      ctx.fill();
    } else if (currentMode === 'hce') {
      // Broadcast waves from virtual card to right
      for (let i = 0; i < 3; i++) {
        const p = (t * 0.65 + i * 0.33) % 1;
        ctx.beginPath();
        ctx.arc(cx - 36, cy, 34 + p * 110, -0.75, 0.75);
        ctx.strokeStyle = `rgba(0, 212, 196, ${(1 - p) * 0.75})`;
        ctx.lineWidth = 3.2;
        ctx.stroke();
      }
      roundRect(cx - 140, cy - 48, 128, 96, 14, '#132635', '#00d4c4', 2.4);
      roundRect(cx - 122, cy - 12, 26, 20, 4, '#f59e0b');
      ctx.fillStyle = '#edf4f9';
      ctx.font = '600 11px JetBrains Mono, monospace';
      ctx.fillText('TYPE 4 HCE', cx - 122, cy + 32);
      // Terminal receiver
      roundRect(cx + 96, cy - 44, 74, 88, 12, '#11212e', '#38bdf8', 2);
      ctx.fillStyle = '#10b981';
      ctx.font = '600 11px JetBrains Mono, monospace';
      ctx.fillText('90 00', cx + 114, cy + 4);
    } else if (currentMode === 'auto') {
      const xs = [84, 198, 312, 426];
      const labels = ['Tag NFC', 'Lanterna', 'Voz TTS', 'Webhook'];
      const active = Math.floor(t * 1.4) % 4;
      for (let i = 0; i < 3; i++) {
        ctx.beginPath();
        ctx.moveTo(xs[i], cy);
        ctx.lineTo(xs[i + 1], cy);
        ctx.strokeStyle = i < active ? '#00d4c4' : 'rgba(155,177,194,0.25)';
        ctx.lineWidth = 3.2;
        ctx.stroke();
      }
      xs.forEach((x, idx) => {
        const lit = idx <= active;
        if (idx === active) {
          ctx.beginPath();
          ctx.arc(x, cy, 28, 0, Math.PI * 2);
          ctx.fillStyle = 'rgba(0, 212, 196, 0.22)';
          ctx.fill();
        }
        ctx.beginPath();
        ctx.arc(x, cy, 17, 0, Math.PI * 2);
        ctx.fillStyle = lit ? (idx === 3 ? '#10b981' : '#00d4c4') : '#1c2f3f';
        ctx.fill();
        ctx.fillStyle = '#9bb1c2';
        ctx.font = '600 12px Inter, sans-serif';
        ctx.textAlign = 'center';
        ctx.fillText(labels[idx], x, cy + 44);
      });
      ctx.textAlign = 'left';
    } else if (currentMode === 'apdu') {
      roundRect(56, cy - 54, 72, 108, 12, '#11212e', '#00d4c4', 2.2);
      roundRect(w - 134, cy - 42, 78, 84, 12, '#132635', '#f59e0b', 2.2);
      const p = (t * 0.75) % 1;
      // TX line
      ctx.beginPath(); ctx.moveTo(136, cy - 18); ctx.lineTo(w - 142, cy - 18);
      ctx.strokeStyle = 'rgba(0,212,196,0.3)'; ctx.lineWidth = 2.5; ctx.stroke();
      ctx.beginPath(); ctx.arc(136 + (w - 278) * p, cy - 18, 6, 0, Math.PI * 2);
      ctx.fillStyle = '#00d4c4'; ctx.fill();
      // RX line
      ctx.beginPath(); ctx.moveTo(136, cy + 18); ctx.lineTo(w - 142, cy + 18);
      ctx.strokeStyle = 'rgba(245,158,11,0.3)'; ctx.lineWidth = 2.5; ctx.stroke();
      ctx.beginPath(); ctx.arc((w - 142) - (w - 278) * p, cy + 18, 6, 0, Math.PI * 2);
      ctx.fillStyle = '#f59e0b'; ctx.fill();
      ctx.fillStyle = '#9bb1c2';
      ctx.font = '600 11px JetBrains Mono, monospace';
      ctx.fillText('TX: 00 A4 04 00 07 D2 76 ...', 152, cy - 32);
      ctx.fillStyle = '#f59e0b';
      ctx.fillText('RX: ... 90 00 (OK)', 190, cy + 40);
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
