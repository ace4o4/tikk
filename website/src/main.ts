import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import Lenis from 'lenis';
import { fetchLatestRelease, fetchAllReleases, FALLBACK_APK_URL } from './lib/github';
import { mountBloopCanvas, type BloopMood } from './lib/bloop';
import { mountFooterWordmark } from './lib/footerWordmark';

// Reveal page content once fonts/styles are ready (max wait 800ms)
const markReady = () => document.body.classList.add('ready');
if (document.fonts && document.fonts.ready) {
  Promise.race([
    document.fonts.ready,
    new Promise((res) => window.setTimeout(res, 800))
  ]).then(markReady);
} else {
  markReady();
}
window.setTimeout(markReady, 800);

gsap.registerPlugin(ScrollTrigger);
const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

// 0. Smooth inertial scroll (Lenis, disabled in reduced motion)
let lenis: Lenis | null = null;
let scrollVel = 0;
if (!reducedMotion) {
  lenis = new Lenis({ lerp: 0.11, smoothWheel: true });
  lenis.on('scroll', (e: { velocity?: number }) => {
    scrollVel = e.velocity || 0;
    ScrollTrigger.update();
  });
  gsap.ticker.add((time) => lenis?.raf(time * 1000));
  gsap.ticker.lagSmoothing(0);
}

// 1. App-style loading screen (liquid drop -> splash -> Bloop -> typed TIKK, <= 1.2s, tap to skip)
const introEl = document.getElementById('intro-overlay');
if (introEl && !reducedMotion) {
  const introCanvas = document.getElementById('intro-bloop') as HTMLCanvasElement | null;
  if (introCanvas) {
    mountBloopCanvas(introCanvas, { initialMood: 'Cheering' });
    window.setTimeout(() => { introCanvas.style.opacity = '1'; }, 240);
  }
  const letters = introEl.querySelectorAll('.intro-word span');
  letters.forEach((sp, i) => window.setTimeout(() => sp.classList.add('in'), 300 + i * 80));
  const finishIntro = () => introEl.classList.add('done');
  introEl.addEventListener('click', finishIntro, { once: true });
  window.setTimeout(finishIntro, 1180);
} else if (introEl) {
  introEl.classList.add('done');
}

// Theme toggle
const THEME_KEY = 'tikk_theme';
const root = document.documentElement;
const applyTheme = (mode: 'light' | 'dark') => {
  root.setAttribute('data-theme', mode);
  const sun = document.getElementById('icon-sun');
  const moon = document.getElementById('icon-moon');
  if (sun && moon) {
    sun.style.display = mode === 'dark' ? 'block' : 'none';
    moon.style.display = mode === 'dark' ? 'none' : 'block';
  }
};
const savedTheme = localStorage.getItem(THEME_KEY) as 'light' | 'dark' | null;
applyTheme(savedTheme || (window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'));
document.getElementById('theme-toggle')?.addEventListener('click', () => {
  const next = root.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
  localStorage.setItem(THEME_KEY, next);
  applyTheme(next);
});

// 2. Animated navbar: shrink, hide on fast down, water scroll line, sliding lens, mobile sheet
const navWrap = document.getElementById('nav-wrap');
const navBar = document.getElementById('nav-bar');
const navWater = document.getElementById('nav-water-line');
const navLens = document.getElementById('nav-links')?.querySelector<HTMLElement>('#nav-lens');
const navLinks = Array.from(document.querySelectorAll<HTMLAnchorElement>('.nav-link'));

const moveLensTo = (el: HTMLElement | undefined) => {
  if (!el || !navLens) return;
  navLens.style.width = `${el.offsetWidth}px`;
  navLens.style.transform = `translateX(${el.offsetLeft}px)`;
};
moveLensTo(navLinks[0]);

navLinks.forEach((link) => {
  link.addEventListener('mouseenter', () => moveLensTo(link));
  link.addEventListener('mousemove', (e) => {
    if (reducedMotion) return;
    const r = link.getBoundingClientRect();
    const dx = ((e.clientX - (r.left + r.width / 2)) / r.width) * 4;
    const dy = ((e.clientY - (r.top + r.height / 2)) / r.height) * 4;
    link.style.transform = `translate(${dx}px, ${dy}px)`;
  });
  link.addEventListener('mouseleave', () => {
    link.style.transform = '';
    const active = navLinks.find((l) => l.classList.contains('active')) || navLinks[0];
    moveLensTo(active);
  });
});

let lastScrollY = window.scrollY;
window.addEventListener(
  'scroll',
  () => {
    const y = window.scrollY;
    const maxScroll = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
    if (navWater) navWater.style.width = `${Math.min(100, (y / maxScroll) * 100)}%`;
    navBar?.classList.toggle('scrolled', y > 80);
    if (y > 220 && y - lastScrollY > 14) navWrap?.classList.add('hidden');
    else if (lastScrollY - y > 8 || y < 120) navWrap?.classList.remove('hidden');
    lastScrollY = y;
  },
  { passive: true }
);

// Mobile glass menu
const mobileSheet = document.getElementById('mobile-sheet');
document.getElementById('menu-open')?.addEventListener('click', () => mobileSheet?.classList.add('open'));
document.getElementById('menu-close')?.addEventListener('click', () => mobileSheet?.classList.remove('open'));
mobileSheet?.querySelectorAll('a').forEach((a) =>
  a.addEventListener('click', () => mobileSheet.classList.remove('open'))
);

// ScrollTrigger active nav section
navLinks.forEach((link) => {
  const sec = document.getElementById(link.dataset.sec || '');
  if (!sec) return;
  ScrollTrigger.create({
    trigger: sec,
    start: 'top 45%',
    end: 'bottom 45%',
    onEnter: () => {
      navLinks.forEach((l) => l.classList.remove('active'));
      link.classList.add('active');
      moveLensTo(link);
    },
    onEnterBack: () => {
      navLinks.forEach((l) => l.classList.remove('active'));
      link.classList.add('active');
      moveLensTo(link);
    }
  });
});

// 3. GitHub Releases: Download button, badge, SHA-256, Social proof, Changelog
const MIN_DISPLAY_VERSION = '1.2.1';
function isAtLeastVersion(a: string, b: string): boolean {
  const pa = a.replace(/^v/i, '').split('.').map((n) => parseInt(n, 10) || 0);
  const pb = b.replace(/^v/i, '').split('.').map((n) => parseInt(n, 10) || 0);
  for (let i = 0; i < Math.max(pa.length, pb.length); i++) {
    const na = pa[i] || 0;
    const nb = pb[i] || 0;
    if (na !== nb) return na > nb;
  }
  return true;
}

(async () => {
  const latest = await fetchLatestRelease();
  const dlBtns = document.querySelectorAll<HTMLAnchorElement>('[data-download-apk]');
  const metaEl = document.getElementById('dl-meta');
  const shaEl = document.getElementById('dl-sha');
  const badgeEl = document.getElementById('hero-badge-text');

  // Always serve the APK directly from the website; GitHub Releases handles in-app updates.
  dlBtns.forEach((a) => {
    a.href = FALLBACK_APK_URL;
    a.setAttribute('download', 'Tikk.apk');
  });

  if (latest && isAtLeastVersion(latest.version, MIN_DISPLAY_VERSION)) {
    if (metaEl) metaEl.textContent = `Free · ${latest.sizeLabel} · Android 8.0+ · ${latest.tagName} (direct APK)`;
    if (shaEl) shaEl.textContent = latest.sha256 || 'Published in GitHub release notes.';
    if (badgeEl) badgeEl.textContent = `New · ${latest.tagName} — What's new →`;
  } else {
    if (metaEl) metaEl.textContent = 'Free · 2.6 MB · Android 8.0+ · v1.2.1 (direct APK)';
    if (badgeEl) badgeEl.textContent = "New · v1.2.1 — What's new →";
  }

  const releases = await fetchAllReleases(10);
  if (releases.length > 0) {
    const socialSec = document.getElementById('social-proof');
    const dlCountEl = document.getElementById('stat-downloads');
    const relCountEl = document.getElementById('stat-releases');
    const totalDls = releases.reduce((s, r) => s + r.downloadCount, 0);
    if (socialSec && dlCountEl && relCountEl) {
      socialSec.style.display = 'block';
      dlCountEl.textContent = String(totalDls);
      relCountEl.textContent = String(releases.length);
    }
    const clPreview = document.getElementById('changelog-preview');
    if (clPreview && releases.some((r) => isAtLeastVersion(r.version, MIN_DISPLAY_VERSION))) {
      clPreview.innerHTML = releases
        .slice(0, 3)
        .map(
          (r) => `
          <article class="glass feature-card">
            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
              <strong>${r.tagName}</strong>
              <span class="muted" style="font-size:13px;">${r.publishedAt}</span>
            </div>
            <p class="muted" style="margin:0;font-size:14px;white-space:pre-line;">${r.notes
              .replace(/SHA-256:\s*[0-9a-f]{64}/gi, '')
              .trim()
              .slice(0, 180)}</p>
          </article>`
        )
        .join('');
    }
  }
})();

// Mount Bloops + Cursor tracking + Cursor blob
const navBloop = (document.getElementById('nav-bloop') as HTMLCanvasElement | null)
  ? mountBloopCanvas(document.getElementById('nav-bloop') as HTMLCanvasElement, { initialMood: 'Focused' })
  : null;
const heroBloop = (document.getElementById('hero-bloop-canvas') as HTMLCanvasElement | null)
  ? mountBloopCanvas(document.getElementById('hero-bloop-canvas') as HTMLCanvasElement, {
      initialMood: 'Cheering',
      speechEl: document.getElementById('hero-bloop-speech')
    })
  : null;
const meetBloop = (document.getElementById('meet-bloop-canvas') as HTMLCanvasElement | null)
  ? mountBloopCanvas(document.getElementById('meet-bloop-canvas') as HTMLCanvasElement, {
      initialMood: 'Focused',
      speechEl: document.getElementById('meet-bloop-speech')
    })
  : null;

// Section Bloops with distinct moods & accessories
const storyBloopEl = document.getElementById('story-bloop') as HTMLCanvasElement | null;
const storyBloop = storyBloopEl ? mountBloopCanvas(storyBloopEl, { initialMood: 'Focused', accessory: 'pencil' }) : null;
const bentoCrownEl = document.getElementById('bento-crown-bloop') as HTMLCanvasElement | null;
if (bentoCrownEl) mountBloopCanvas(bentoCrownEl, { initialMood: 'Celebrating', accessory: 'crown' });
const bentoSleepEl = document.getElementById('bento-sleep-bloop') as HTMLCanvasElement | null;
if (bentoSleepEl) mountBloopCanvas(bentoSleepEl, { initialMood: 'Sleepy', accessory: 'nightcap' });
const weekBloopEl = document.getElementById('week-bloop') as HTMLCanvasElement | null;
if (weekBloopEl) mountBloopCanvas(weekBloopEl, { initialMood: 'Focused' });
const installBloopEl = document.getElementById('install-bloop') as HTMLCanvasElement | null;
const installBloop = installBloopEl ? mountBloopCanvas(installBloopEl, { initialMood: 'Cheering' }) : null;
const faqBloopEl = document.getElementById('faq-bloop') as HTMLCanvasElement | null;
const faqBloop = faqBloopEl ? mountBloopCanvas(faqBloopEl, { initialMood: 'Focused' }) : null;
const changelogBloopEl = document.getElementById('changelog-bloop') as HTMLCanvasElement | null;
const changelogBloop = changelogBloopEl ? mountBloopCanvas(changelogBloopEl, { initialMood: 'Cheering' }) : null;
storyBloopEl?.addEventListener('click', () => storyBloop?.pop());
installBloopEl?.addEventListener('click', () => installBloop?.pop());
faqBloopEl?.addEventListener('click', () => faqBloop?.pop());
changelogBloopEl?.addEventListener('click', () => changelogBloop?.pop());

document.querySelectorAll<HTMLButtonElement>('[data-mood]').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('[data-mood]').forEach((b) => b.classList.remove('active'));
    btn.classList.add('active');
    meetBloop?.setMood((btn.dataset.mood || 'Focused') as BloopMood);
  });
});

const cursorBlob = document.getElementById('cursor-blob');
const heroPhone = document.getElementById('hero-phone');
const heroChips = document.querySelectorAll<HTMLElement>('.parallax-chip');

if (!reducedMotion) {
  window.addEventListener('mousemove', (e) => {
    const nx = (e.clientX / window.innerWidth) * 2 - 1;
    const ny = (e.clientY / window.innerHeight) * 2 - 1;
    navBloop?.lookAt(nx, ny);
    heroBloop?.lookAt(nx, ny);
    if (heroPhone) {
      heroPhone.style.transform = `rotateY(${-12 + nx * 6}deg) rotateX(${6 - ny * 6}deg)`;
    }
    heroChips.forEach((c) => {
      const d = Number(c.dataset.depth || 16);
      c.style.transform = `translate3d(${nx * d}px, ${ny * d}px, 0)`;
    });
    if (cursorBlob) {
      cursorBlob.style.transform = `translate3d(${e.clientX - 11}px, ${e.clientY - 11}px, 0)`;
      const overInteractive = Boolean((e.target as HTMLElement)?.closest('a, button'));
      cursorBlob.classList.toggle('big', overInteractive);
    }
  });
  gsap.ticker.add(() => {
    if (Math.abs(scrollVel) > 0.5) meetBloop?.setVelocitySquish(scrollVel * 0.04);
  });
}

// Bento cursor spotlight & subtle 3D tilt
document.querySelectorAll<HTMLElement>('.bento-card').forEach((card) => {
  card.addEventListener('mousemove', (e) => {
    if (reducedMotion) return;
    const r = card.getBoundingClientRect();
    const x = e.clientX - r.left;
    const y = e.clientY - r.top;
    card.style.setProperty('--mx', `${x}px`);
    card.style.setProperty('--my', `${y}px`);
    const rx = ((y / r.height) - 0.5) * -6;
    const ry = ((x / r.width) - 0.5) * 6;
    card.style.transform = `perspective(700px) rotateX(${rx}deg) rotateY(${ry}deg)`;
  });
  card.addEventListener('mouseleave', () => {
    card.style.transform = '';
  });
});

// 4. Pinned Scroll Storytelling (desktop >= 1024px)
const storyCards = Array.from(document.querySelectorAll<HTMLElement>('.story-card'));
const storyDots = Array.from(document.querySelectorAll<HTMLElement>('.story-dot'));
const storyImg = document.getElementById('story-phone-img') as HTMLImageElement | null;
const setChapter = (idx: number) => {
  storyCards.forEach((c, i) => c.classList.toggle('active', i === idx));
  storyDots.forEach((d, i) => d.classList.toggle('active', i === idx));
  const nextSrc = storyCards[idx]?.dataset.img;
  if (storyImg && nextSrc && !storyImg.src.endsWith(nextSrc.replace('./', ''))) {
    storyImg.src = nextSrc;
    storyBloop?.pop();
  }
};
storyCards.forEach((c, idx) => c.addEventListener('click', () => setChapter(idx)));

if (!reducedMotion && document.getElementById('story')) {
  const isDesktop = window.innerWidth >= 1024;
  ScrollTrigger.create({
    trigger: '#story',
    start: isDesktop ? 'top 10%' : 'top 8%',
    end: isDesktop ? '+=1600' : '+=1200',
    pin: true,
    onUpdate: (self) => {
      const idx = Math.min(3, Math.floor(self.progress * 4));
      setChapter(idx);
    }
  });
}

// 5. Interactive "Try a tick" Demo + Reset
const initialDemo = [
  { id: 1, title: 'Morning pages', done: true },
  { id: 2, title: 'Read 15 pages', done: false },
  { id: 3, title: '20 min walk', done: false },
  { id: 4, title: 'Drink 2L water', done: false }
];
let demoTasks = initialDemo.map((t) => ({ ...t }));
const demoListEl = document.getElementById('demo-task-list');
const demoIslandEl = document.getElementById('demo-island');
const demoIslandTitle = document.getElementById('demo-island-title');
const demoIslandPct = document.getElementById('demo-island-pct');
const demoWaterCanvas = document.getElementById('demo-water-canvas') as HTMLCanvasElement | null;
const demoIslandBloopEl = document.getElementById('demo-island-bloop') as HTMLCanvasElement | null;
const demoIslandBloop = demoIslandBloopEl
  ? mountBloopCanvas(demoIslandBloopEl, { initialMood: 'Cheering' })
  : null;
const demoThinBar = document.getElementById('demo-thin-bar');
const demoCompleteEl = document.getElementById('demo-complete');
let waterLevel = 0.25;
let targetWaterLevel = 0.25;
let hideTimer = 0;

if (demoWaterCanvas) {
  const wCtx = demoWaterCanvas.getContext('2d');
  let wPhase = 0;
  let lastT = performance.now();
  const renderWater = (now: number) => {
    const dt = Math.min((now - lastT) / 1000, 0.05);
    lastT = now;
    wPhase += dt * 4.5;
    waterLevel += (targetWaterLevel - waterLevel) * Math.min(1, dt * 6);
    if (wCtx) {
      const w = demoWaterCanvas.clientWidth || 120;
      const h = demoWaterCanvas.clientHeight || 10;
      if (demoWaterCanvas.width !== w || demoWaterCanvas.height !== h) {
        demoWaterCanvas.width = w;
        demoWaterCanvas.height = h;
      }
      wCtx.clearRect(0, 0, w, h);
      const fill = Math.max(0, Math.min(1, waterLevel)) * w;
      if (fill > 1) {
        const g = wCtx.createLinearGradient(0, 0, w, 0);
        g.addColorStop(0, '#9CC3FF');
        g.addColorStop(0.5, '#7C9CFF');
        g.addColorStop(1, '#B8A6FF');
        wCtx.fillStyle = g;
        wCtx.beginPath();
        wCtx.moveTo(0, h);
        wCtx.lineTo(0, 0);
        wCtx.lineTo(fill, 0);
        for (let y = 0; y <= h; y++) wCtx.lineTo(fill + Math.sin(y * 0.9 + wPhase) * 2.2, y);
        wCtx.lineTo(0, h);
        wCtx.closePath();
        wCtx.fill();
      }
      if (demoIslandPct) demoIslandPct.textContent = `Today · ${Math.round(waterLevel * 100)}%`;
    }
    requestAnimationFrame(renderWater);
  };
  requestAnimationFrame(renderWater);
}

function renderDemoTasks() {
  if (!demoListEl) return;
  demoListEl.innerHTML = demoTasks
    .map(
      (t) => `
      <div class="task-item ${t.done ? 'done' : ''}" data-task-id="${t.id}" role="checkbox" aria-checked="${t.done}" tabindex="0">
        <span class="task-check">${t.done ? '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.5" stroke-linecap="round"><path d="M5 12l5 5L20 7"/></svg>' : ''}</span>
        <span class="task-title">${t.title}</span>
      </div>`
    )
    .join('');
  demoListEl.querySelectorAll<HTMLElement>('.task-item').forEach((row) => {
    const toggle = () => {
      const id = Number(row.dataset.taskId);
      const item = demoTasks.find((x) => x.id === id);
      if (!item) return;
      item.done = !item.done;
      const doneCount = demoTasks.filter((x) => x.done).length;
      targetWaterLevel = doneCount / demoTasks.length;
      if (demoThinBar) demoThinBar.style.width = `${Math.round(targetWaterLevel * 100)}%`;
      if (item.done) {
        demoIslandBloop?.setMood(doneCount === demoTasks.length ? 'Celebrating' : 'Cheering');
        demoIslandBloop?.pop();
      } else {
        demoIslandBloop?.setMood('Focused');
      }
      if (demoIslandTitle && demoIslandEl) {
        demoIslandTitle.textContent = item.done ? `Done: ${item.title}` : `Undone: ${item.title}`;
        demoIslandEl.classList.add('open');
        window.clearTimeout(hideTimer);
        hideTimer = window.setTimeout(() => demoIslandEl.classList.remove('open'), 2400);
      }
      if (demoCompleteEl) demoCompleteEl.style.display = doneCount === demoTasks.length ? 'block' : 'none';
      renderDemoTasks();
    };
    row.addEventListener('click', toggle);
    row.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); toggle(); }
    });
  });
}
renderDemoTasks();
document.getElementById('demo-reset')?.addEventListener('click', () => {
  demoTasks = initialDemo.map((t) => ({ ...t }));
  targetWaterLevel = 0.25;
  if (demoThinBar) demoThinBar.style.width = '25%';
  if (demoCompleteEl) demoCompleteEl.style.display = 'none';
  renderDemoTasks();
});

// Ease-in-bounce scroll reveals (GSAP back.out(1.6)) on all sections & cards
if (!reducedMotion) {
  gsap.from('.hero-left > *, .hero-right', {
    y: 26,
    scale: 0.96,
    opacity: 0,
    duration: 0.65,
    stagger: 0.07,
    ease: 'back.out(1.6)',
    delay: 0.9
  });
  gsap.utils
    .toArray<HTMLElement>(
      '.bento-card, .demo-phone, .days-stack, #bloop .glass, #social-proof .glass, .stepper > div, #faq .glass, #changelog-preview, footer .glass'
    )
    .forEach((el, i) => {
      gsap.from(el, {
        y: 28,
        scale: 0.95,
        opacity: 0,
        duration: 0.6,
        ease: 'back.out(1.6)',
        delay: (i % 4) * 0.05,
        scrollTrigger: {
          trigger: el,
          start: 'top 90%',
          once: true
        }
      });
    });
}

// FAQ Accordion (+ morphs to -)
document.querySelectorAll<HTMLButtonElement>('.faq-btn').forEach((btn) => {
  btn.addEventListener('click', () => {
    const item = btn.closest('.faq-item');
    item?.classList.toggle('open');
    const expanded = item?.classList.contains('open') ?? false;
    btn.setAttribute('aria-expanded', String(expanded));
    const sign = btn.querySelector('.faq-sign');
    if (sign) sign.textContent = expanded ? '−' : '+';
  });
});

// Footer Bloop writing Cyber Soulz signature on scroll-in
const footerWordmarkEl = document.getElementById('footer-wordmark');
if (footerWordmarkEl) mountFooterWordmark(footerWordmarkEl);

const sigEl = document.getElementById('footer-sig');
const footerBloopEl = document.getElementById('footer-bloop') as HTMLCanvasElement | null;
const footerBloop = footerBloopEl ? mountBloopCanvas(footerBloopEl, { initialMood: 'Focused' }) : null;

if (sigEl) {
  ScrollTrigger.create({
    trigger: sigEl,
    start: 'top 92%',
    once: true,
    onEnter: () => {
      const path = sigEl.querySelector('path');
      if (path && !reducedMotion) {
        const len = path.getTotalLength();
        path.style.strokeDasharray = `${len}`;
        path.style.strokeDashoffset = `${len}`;
        const start = performance.now();
        const dur = 1800;
        const step = (now: number) => {
          const t = Math.min(1, (now - start) / dur);
          const eased = 1 - Math.pow(1 - t, 3);
          path.style.strokeDashoffset = `${len * (1 - eased)}`;
          if (footerBloopEl) {
            const pt = path.getPointAtLength(len * eased);
            const xShift = (pt.x / 320) * 140;
            const yShift = (pt.y / 90 - 0.6) * 14;
            footerBloopEl.style.transform = `translate(${xShift}px, ${yShift}px)`;
          }
          if (t < 1) {
            requestAnimationFrame(step);
          } else {
            if (footerBloopEl) footerBloopEl.style.transform = 'translate(0px, 0px)';
            footerBloop?.setMood('Cheering');
            footerBloop?.pop();
          }
        };
        requestAnimationFrame(step);
      }
    }
  });
}
