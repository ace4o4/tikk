export type BloopMood = 'Sleepy' | 'Focused' | 'Cheering' | 'Celebrating';
export type BloopAccessory = 'none' | 'crown' | 'nightcap' | 'pencil';

export function mountBloopCanvas(
  canvas: HTMLCanvasElement,
  options: {
    initialMood?: BloopMood;
    accessory?: BloopAccessory;
    speechEl?: HTMLElement | null;
    onDizzy?: () => void;
  } = {}
) {
  const ctx = canvas.getContext('2d');
  if (!ctx) return { setMood: () => {}, lookAt: () => {}, setVelocitySquish: () => {}, pop: () => {} };

  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  let mood: BloopMood = options.initialMood || 'Focused';
  const accessory: BloopAccessory = options.accessory || 'none';
  let phase = 0;
  let blinkTimer = 3.0;
  let blinkOpen = 1;
  let dizzyUntil = 0;
  let bounce = 0;
  let lookX = 0;
  let lookY = 0;
  let targetLookX = 0;
  let targetLookY = 0;
  let velSquish = 0;
  const tapTimes: number[] = [];

  const showBubble = (msg: string) => {
    const el = options.speechEl;
    if (!el) return;
    el.textContent = msg;
    el.style.opacity = '1';
    window.setTimeout(() => { el.style.opacity = '0'; }, 2400);
  };

  canvas.addEventListener('click', () => {
    const now = performance.now();
    tapTimes.push(now);
    while (tapTimes.length && now - tapTimes[0] > 4000) tapTimes.shift();
    if (tapTimes.length >= 10) {
      tapTimes.length = 0;
      dizzyUntil = now + 2200;
      showBubble("Okay okay, I'm awake!");
      options.onDizzy?.();
    } else {
      bounce = 1;
    }
  });

  let last = performance.now();
  const draw = (now: number) => {
    const dt = Math.min((now - last) / 1000, 0.05);
    last = now;
    if (!reduced) {
      phase += dt;
      blinkTimer -= dt;
      if (blinkTimer <= 0) blinkTimer = 3 + Math.random() * 3;
      blinkOpen = blinkTimer < 0.14 ? 0.05 : 1;
      bounce = Math.max(0, bounce - dt * 3.2);
      lookX += (targetLookX - lookX) * Math.min(1, dt * 8);
      lookY += (targetLookY - lookY) * Math.min(1, dt * 8);
      velSquish *= Math.max(0, 1 - dt * 7);
    }

    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const w = canvas.clientWidth || 180;
    const h = canvas.clientHeight || 180;
    if (canvas.width !== Math.round(w * dpr) || canvas.height !== Math.round(h * dpr)) {
      canvas.width = Math.round(w * dpr);
      canvas.height = Math.round(h * dpr);
    }
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, w, h);

    const isDizzy = now < dizzyUntil;
    const H = Math.min(w, h) * 0.72;
    const bw = H * 0.90;
    const cx = w * 0.5;
    const hop = mood === 'Celebrating' || mood === 'Cheering' ? Math.abs(Math.sin(phase * 3.2)) * H * 0.06 : 0;
    const cy = h * 0.54 - hop;

    const breath = reduced ? 0 : Math.sin(phase * 2) * 0.025;
    const sx = 1 - breath * 0.6 + bounce * 0.12 + velSquish * 0.08;
    const sy = 1 + breath - bounce * 0.12 - velSquish * 0.08;
    const rot = isDizzy ? Math.sin(phase * 14) * 0.6 : mood === 'Focused' ? 0.08 : 0;

    ctx.fillStyle = 'rgba(0,0,0,0.12)';
    ctx.beginPath();
    ctx.ellipse(cx, h * 0.54 + H * 0.50, bw * 0.42, H * 0.045, 0, 0, Math.PI * 2);
    ctx.fill();

    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate(rot);
    ctx.scale(sx, sy);

    const armAngle = mood === 'Cheering' || mood === 'Celebrating' ? -0.8 : Math.sin(phase * 2.2) * 0.15;
    const drawArm = (x: number, y: number, ang: number) => {
      ctx.save();
      ctx.translate(x, y);
      ctx.rotate(ang);
      ctx.fillStyle = '#7FA4FC';
      ctx.beginPath();
      ctx.roundRect(-H * 0.12, -H * 0.075, H * 0.24, H * 0.15, H * 0.075);
      ctx.fill();
      ctx.restore();
    };
    drawArm(-bw * 0.44, H * 0.06, -0.3 + armAngle);

    const grad = ctx.createRadialGradient(-bw * 0.18, -H * 0.22, H * 0.06, 0, 0, H * 0.72);
    grad.addColorStop(0, '#B8CCFF');
    grad.addColorStop(0.55, '#8FB0FF');
    grad.addColorStop(1, '#6F8FF5');
    ctx.fillStyle = grad;
    ctx.beginPath();
    ctx.moveTo(0, -H * 0.48);
    ctx.bezierCurveTo(bw * 0.48, -H * 0.48, bw * 0.52, -H * 0.08, bw * 0.48, H * 0.26);
    ctx.bezierCurveTo(bw * 0.44, H * 0.48, bw * 0.18, H * 0.50, bw * 0.08, H * 0.42);
    ctx.quadraticCurveTo(0, H * 0.37, -bw * 0.08, H * 0.42);
    ctx.bezierCurveTo(-bw * 0.18, H * 0.50, -bw * 0.44, H * 0.48, -bw * 0.48, H * 0.26);
    ctx.bezierCurveTo(-bw * 0.52, -H * 0.08, -bw * 0.48, -H * 0.48, 0, -H * 0.48);
    ctx.closePath();
    ctx.fill();

    const eyeSpace = bw * 0.42;
    const eyeY = -H * 0.05 + lookY * H * 0.025;
    const lxOff = lookX * bw * 0.03;
    const ew = H * 0.105;
    const eh = H * 0.145 * (mood === 'Sleepy' ? 0.1 : blinkOpen);
    for (const exBase of [-eyeSpace * 0.5, eyeSpace * 0.5]) {
      const ex = exBase + lxOff;
      ctx.strokeStyle = '#1F2433';
      ctx.fillStyle = '#1F2433';
      if (isDizzy) {
        ctx.lineWidth = Math.max(1.5, ew * 0.2);
        ctx.beginPath();
        for (let i = 0; i <= 18; i++) {
          const t = i / 18;
          const a = t * Math.PI * 4 + phase * 6;
          const r = t * ew * 0.6;
          const px = ex + Math.cos(a) * r;
          const py = eyeY + Math.sin(a) * r;
          if (i === 0) ctx.moveTo(px, py); else ctx.lineTo(px, py);
        }
        ctx.stroke();
      } else if (mood === 'Cheering' || mood === 'Celebrating') {
        ctx.lineWidth = Math.max(1.8, ew * 0.24);
        ctx.lineCap = 'round';
        ctx.beginPath();
        ctx.moveTo(ex - ew * 0.6, eyeY + eh * 0.15);
        ctx.quadraticCurveTo(ex, eyeY - eh * 0.45, ex + ew * 0.6, eyeY + eh * 0.15);
        ctx.stroke();
      } else if (eh <= ew * 0.3) {
        ctx.lineWidth = Math.max(1.6, ew * 0.22);
        ctx.lineCap = 'round';
        ctx.beginPath();
        ctx.moveTo(ex - ew * 0.55, eyeY);
        ctx.quadraticCurveTo(ex, eyeY + H * 0.02, ex + ew * 0.55, eyeY);
        ctx.stroke();
      } else {
        ctx.beginPath();
        ctx.ellipse(ex, eyeY, ew * 0.5, eh * 0.5, 0, 0, Math.PI * 2);
        ctx.fill();
        ctx.fillStyle = '#FFFFFF';
        ctx.beginPath();
        ctx.arc(ex - ew * 0.16, eyeY - eh * 0.2, ew * 0.18, 0, Math.PI * 2);
        ctx.fill();
      }
    }

    ctx.strokeStyle = '#1F2433';
    ctx.lineWidth = Math.max(1.4, H * 0.018);
    ctx.lineCap = 'round';
    ctx.beginPath();
    ctx.moveTo(-H * 0.055 + lxOff * 0.5, eyeY + H * 0.065);
    ctx.quadraticCurveTo(lxOff * 0.5, eyeY + H * 0.105, H * 0.055 + lxOff * 0.5, eyeY + H * 0.065);
    ctx.stroke();

    drawArm(bw * 0.44, H * 0.06, 0.3 - armAngle);

    // Optional accessory (crown / nightcap / pencil)
    if (accessory === 'crown') {
      const cw = H * 0.28;
      const ch = H * 0.17;
      const baseY = -H * 0.45;
      ctx.fillStyle = '#C9B8FF';
      ctx.strokeStyle = '#9E8CFF';
      ctx.lineWidth = Math.max(1.2, H * 0.015);
      ctx.beginPath();
      ctx.moveTo(-cw * 0.5, baseY);
      ctx.lineTo(-cw * 0.55, baseY - ch * 0.85);
      ctx.lineTo(-cw * 0.22, baseY - ch * 0.45);
      ctx.lineTo(0, baseY - ch);
      ctx.lineTo(cw * 0.22, baseY - ch * 0.45);
      ctx.lineTo(cw * 0.55, baseY - ch * 0.85);
      ctx.lineTo(cw * 0.5, baseY);
      ctx.closePath();
      ctx.fill();
      ctx.stroke();
    } else if (accessory === 'nightcap') {
      ctx.fillStyle = '#5A74D8';
      ctx.beginPath();
      ctx.moveTo(-bw * 0.36, -H * 0.34);
      ctx.quadraticCurveTo(0, -H * 0.72, bw * 0.44, -H * 0.42);
      ctx.quadraticCurveTo(bw * 0.16, -H * 0.36, -bw * 0.36, -H * 0.34);
      ctx.fill();
      ctx.fillStyle = '#EAF2FF';
      ctx.beginPath();
      ctx.arc(bw * 0.46, -H * 0.42, H * 0.075, 0, Math.PI * 2);
      ctx.fill();
    } else if (accessory === 'pencil') {
      ctx.save();
      ctx.translate(bw * 0.52, H * 0.06);
      ctx.rotate(-0.55);
      ctx.fillStyle = '#FFD166';
      ctx.beginPath();
      ctx.roundRect(-H * 0.04, -H * 0.24, H * 0.08, H * 0.30, H * 0.02);
      ctx.fill();
      ctx.fillStyle = '#3A3D52';
      ctx.beginPath();
      ctx.moveTo(-H * 0.04, -H * 0.24);
      ctx.lineTo(0, -H * 0.32);
      ctx.lineTo(H * 0.04, -H * 0.24);
      ctx.closePath();
      ctx.fill();
      ctx.restore();
    }

    ctx.restore();
    requestAnimationFrame(draw);
  };

  requestAnimationFrame(draw);

  return {
    setMood(next: BloopMood) { mood = next; },
    lookAt(nx: number, ny: number) { targetLookX = Math.max(-1, Math.min(1, nx)); targetLookY = Math.max(-1, Math.min(1, ny)); },
    setVelocitySquish(v: number) { velSquish = Math.max(velSquish, Math.min(1, Math.abs(v))); },
    pop() { bounce = 1; }
  };
}
