import { mountBloopCanvas } from './bloop';

interface LetterState {
  id: string;
  cx: number;
  width: number;
  level: number;
  targetLevel: number;
  lift: number;
  targetLift: number;
  scaleY: number;
  velScaleY: number;
  rippleX: number;
  rippleAmp: number;
  bubbles: { x: number; y: number; r: number; vy: number }[];
  droplets: { x: number; y: number; vx: number; vy: number; life: number }[];
}

// Geometric Barlow-Semi-Condensed ExtraBold-inspired paths in 800x220 viewBox
const LETTER_PATHS: { id: string; char: string; d: string; cx: number; w: number }[] = [
  {
    id: 't',
    char: 'T',
    cx: 120,
    w: 150,
    d: 'M48 20 H192 V56 H142 V204 H98 V56 H48 Z'
  },
  {
    id: 'i',
    char: 'I',
    cx: 266,
    w: 70,
    d: 'M242 20 H290 V204 H242 Z'
  },
  {
    id: 'k1',
    char: 'K',
    cx: 430,
    w: 165,
    d: 'M348 20 H394 V96 L456 20 H510 L440 104 L514 204 H458 L394 118 V204 H348 Z'
  },
  {
    id: 'k2',
    char: 'K',
    cx: 625,
    w: 165,
    d: 'M544 20 H590 V96 L652 20 H706 L636 104 L710 204 H654 L590 118 V204 H544 Z'
  }
];

export function mountFooterWordmark(container: HTMLElement) {
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  container.innerHTML = `
    <div class="fw-stage">
      <div id="fw-spotlight" class="fw-spotlight" aria-hidden="true"></div>
      <canvas id="fw-bloop" class="fw-bloop" width="64" height="64" aria-hidden="true"></canvas>
      <svg id="fw-svg" class="fw-svg" viewBox="0 0 800 220" role="img" aria-label="Tikk">
        <defs>
          <linearGradient id="fwWaterGrad" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stop-color="#5B7CFF" stop-opacity="0.88"/>
            <stop offset="100%" stop-color="#B8A6FF" stop-opacity="0.84"/>
          </linearGradient>
          ${LETTER_PATHS.map(
            (l) => `<clipPath id="fw-clip-${l.id}"><path d="${l.d}"/></clipPath>`
          ).join('')}
        </defs>
        ${LETTER_PATHS.map(
          (l, idx) => `
          <g id="fw-g-${l.id}" class="fw-letter" data-idx="${idx}" style="transform-origin:${l.cx}px 180px;cursor:pointer;">
            <path d="${l.d}" class="fw-glass-fill"/>
            <g clip-path="url(#fw-clip-${l.id})">
              <path id="fw-water-${l.id}" fill="url(#fwWaterGrad)"/>
              <path id="fw-hl-${l.id}" fill="none" stroke="rgba(255,255,255,0.65)" stroke-width="1.5" stroke-linecap="round"/>
              <g id="fw-fx-${l.id}"></g>
            </g>
            <path d="${l.d}" class="fw-outline"/>
          </g>`
        ).join('')}
      </svg>
    </div>
  `;

  const svg = container.querySelector<SVGSVGElement>('#fw-svg')!;
  const spotlight = container.querySelector<HTMLElement>('#fw-spotlight')!;
  const bloopEl = container.querySelector<HTMLCanvasElement>('#fw-bloop')!;
  const bloopCtrl = mountBloopCanvas(bloopEl, { initialMood: 'Focused' });

  const states: LetterState[] = LETTER_PATHS.map((l) => ({
    id: l.id,
    cx: l.cx,
    width: l.w,
    level: reduced ? 0.55 : 0,
    targetLevel: reduced ? 0.55 : 0,
    lift: 0,
    targetLift: 0,
    scaleY: 1,
    velScaleY: 0,
    rippleX: l.cx,
    rippleAmp: 0,
    bubbles: Array.from({ length: 3 }, (_, b) => ({
      x: l.cx + (b - 1) * (l.w * 0.22),
      y: 160 + b * 24,
      r: 2.2 + b * 0.7,
      vy: 14 + b * 5
    })),
    droplets: []
  }));

  let inView = false;
  let rafId = 0;
  let phase = 0;
  let tiltDeg = 0;
  let hoveredIdx = -1;
  let bloopHideTimer = 0;
  let secretStep = 0;
  let easterEggUntil = 0;

  const setStaticWater = () => {
    states.forEach((st, idx) => {
      const topY = 204 - 184 * st.level;
      const x0 = st.cx - st.width * 0.65;
      const x1 = st.cx + st.width * 0.65;
      const waterEl = svg.querySelector(`#fw-water-${st.id}`);
      const hlEl = svg.querySelector(`#fw-hl-${st.id}`);
      waterEl?.setAttribute('d', `M${x0} 220 L${x0} ${topY} L${x1} ${topY} L${x1} 220 Z`);
      hlEl?.setAttribute('d', `M${x0} ${topY} L${x1} ${topY}`);
      if (idx === 0) {
        // no-op
      }
    });
  };

  if (reduced) {
    setStaticWater();
    return;
  }

  // Device tilt (max ±6°)
  window.addEventListener(
    'deviceorientation',
    (e) => {
      if (typeof e.gamma === 'number') {
        tiltDeg = Math.max(-6, Math.min(6, e.gamma * 0.2));
      }
    },
    { passive: true }
  );

  // Pointer / Dock / Spotlight / Ripples / Bloop hide
  const onPointerMove = (clientX: number, clientY: number) => {
    const rect = svg.getBoundingClientRect();
    if (rect.width <= 0) return;
    const relX = ((clientX - rect.left) / rect.width) * 800;
    const relY = ((clientY - rect.top) / rect.height) * 220;

    spotlight.style.opacity = '1';
    spotlight.style.transform = `translate(${clientX - rect.left - 80}px, ${clientY - rect.top - 80}px)`;

    let nearest = -1;
    let bestDist = Infinity;
    states.forEach((st, i) => {
      const d = Math.abs(relX - st.cx);
      if (d < st.width * 0.62 && d < bestDist) {
        bestDist = d;
        nearest = i;
      }
    });
    hoveredIdx = nearest;

    states.forEach((st, i) => {
      if (performance.now() < easterEggUntil) return;
      if (i === hoveredIdx) {
        st.targetLevel = 0.90;
        st.targetLift = -10;
        st.rippleX = relX;
        st.rippleAmp = 5.5;
      } else if (hoveredIdx !== -1 && Math.abs(i - hoveredIdx) === 1) {
        st.targetLevel = 0.70;
        st.targetLift = -4;
      } else {
        st.targetLevel = 0.55;
        st.targetLift = 0;
      }
    });

    // Hide Bloop behind last K when cursor gets close, peek back 2s later
    if (relX > 560 && relY > 40) {
      bloopEl.classList.add('hidden');
      window.clearTimeout(bloopHideTimer);
      bloopHideTimer = window.setTimeout(() => bloopEl.classList.remove('hidden'), 2000);
    }
  };

  svg.addEventListener('pointermove', (e) => onPointerMove(e.clientX, e.clientY));
  svg.addEventListener('pointerleave', () => {
    hoveredIdx = -1;
    spotlight.style.opacity = '0';
    if (performance.now() >= easterEggUntil) {
      states.forEach((st) => {
        st.targetLevel = 0.55;
        st.targetLift = 0;
      });
    }
  });

  // Click / Tap splash + Easter egg T -> I -> K -> K
  LETTER_PATHS.forEach((l, idx) => {
    const g = svg.querySelector(`#fw-g-${l.id}`);
    g?.addEventListener('click', () => {
      const st = states[idx];
      st.velScaleY = -2.2;
      const topY = 204 - 184 * st.level;
      for (let d = 0; d < 7; d++) {
        st.droplets.push({
          x: st.cx + (Math.random() - 0.5) * st.width * 0.55,
          y: topY,
          vx: (Math.random() - 0.5) * 90,
          vy: -120 - Math.random() * 80,
          life: 1
        });
      }

      if (idx === secretStep) {
        secretStep += 1;
        if (secretStep === 4) {
          secretStep = 0;
          easterEggUntil = performance.now() + 2600;
          states.forEach((s) => { s.targetLevel = 1.0; });
          bloopEl.classList.remove('hidden');
          bloopEl.classList.add('jump-i');
          bloopCtrl.setMood('Celebrating');
          bloopCtrl.pop();
          window.setTimeout(() => {
            bloopEl.classList.remove('jump-i');
            bloopCtrl.setMood('Focused');
            states.forEach((s) => { s.targetLevel = 0.55; });
          }, 2600);
        }
      } else {
        secretStep = idx === 0 ? 1 : 0;
      }
    });
  });

  // rAF loop paused when footer is out of view
  let lastT = performance.now();
  const tick = (now: number) => {
    if (!inView) {
      rafId = 0;
      return;
    }
    const dt = Math.min((now - lastT) / 1000, 0.05);
    lastT = now;
    phase += dt;

    states.forEach((st) => {
      st.level += (st.targetLevel - st.level) * Math.min(1, dt * 6);
      st.lift += (st.targetLift - st.lift) * Math.min(1, dt * 10);
      st.rippleAmp *= Math.max(0, 1 - dt * 3.5);

      // Squash-stretch spring
      const force = (1 - st.scaleY) * 140;
      st.velScaleY = (st.velScaleY + force * dt) * Math.max(0, 1 - dt * 10);
      st.scaleY += st.velScaleY * dt;

      const gEl = svg.querySelector<SVGGElement>(`#fw-g-${st.id}`);
      if (gEl) {
        const s = st.lift < -2 ? 1.04 : 1;
        gEl.style.transform = `translateY(${st.lift.toFixed(2)}px) scale(${s}, ${(s * st.scaleY).toFixed(3)})`;
      }

      const baseTop = 204 - 184 * st.level;
      const xStart = st.cx - st.width * 0.62;
      const xEnd = st.cx + st.width * 0.62;
      const steps = 16;
      let waterD = `M${xStart} 225 `;
      let hlD = '';

      for (let i = 0; i <= steps; i++) {
        const x = xStart + ((xEnd - xStart) * i) / steps;
        const tiltOff = ((x - st.cx) / 100) * Math.sin((tiltDeg * Math.PI) / 180) * 18;
        const w1 = Math.sin(x * 0.045 + phase * 3.2) * 3.4;
        const w2 = Math.sin(x * 0.08 - phase * 2.1) * 1.8;
        const distRipple = Math.abs(x - st.rippleX);
        const ripple = st.rippleAmp * Math.exp(-distRipple / 42) * Math.sin(distRipple * 0.14 - phase * 9);
        const y = baseTop + tiltOff + w1 + w2 + ripple;
        waterD += `L${x.toFixed(1)} ${y.toFixed(1)} `;
        hlD += (i === 0 ? 'M' : 'L') + `${x.toFixed(1)} ${y.toFixed(1)} `;
      }
      waterD += `L${xEnd} 225 Z`;

      svg.querySelector(`#fw-water-${st.id}`)?.setAttribute('d', waterD);
      svg.querySelector(`#fw-hl-${st.id}`)?.setAttribute('d', hlD);

      // Bubbles + splash droplets
      const fxEl = svg.querySelector(`#fw-fx-${st.id}`);
      if (fxEl) {
        let fxHtml = '';
        for (const b of st.bubbles) {
          b.y -= b.vy * dt;
          if (b.y < baseTop + 4) {
            b.y = 202;
          }
          if (b.y > baseTop && st.level > 0.1) {
            fxHtml += `<circle cx="${b.x.toFixed(1)}" cy="${b.y.toFixed(1)}" r="${b.r}" fill="rgba(255,255,255,0.45)"/>`;
          }
        }
        for (let i = st.droplets.length - 1; i >= 0; i--) {
          const dr = st.droplets[i];
          dr.vy += 380 * dt;
          dr.x += dr.vx * dt;
          dr.y += dr.vy * dt;
          dr.life -= dt * 1.4;
          if (dr.life <= 0) {
            st.droplets.splice(i, 1);
          } else {
            fxHtml += `<circle cx="${dr.x.toFixed(1)}" cy="${dr.y.toFixed(1)}" r="3.2" fill="#7C9CFF" opacity="${dr.life.toFixed(2)}"/>`;
          }
        }
        fxEl.innerHTML = fxHtml;
      }
    });

    rafId = requestAnimationFrame(tick);
  };

  const io = new IntersectionObserver(
    (entries) => {
      for (const e of entries) {
        inView = e.isIntersecting;
        if (inView) {
          // Staggered water rise 0% -> 55% (90ms apart)
          states.forEach((st, idx) => {
            if (st.targetLevel === 0) {
              window.setTimeout(() => { st.targetLevel = 0.55; }, idx * 90);
            }
          });
          if (!rafId) {
            lastT = performance.now();
            rafId = requestAnimationFrame(tick);
          }
        }
      }
    },
    { threshold: 0.05 }
  );
  io.observe(container);
}

