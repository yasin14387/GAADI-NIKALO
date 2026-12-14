/* ============================================================================
 * Nikalo Gaadi — High-DPI Canvas 2D Game Board, Skins & Physics (renderer.js)
 * 60fps requestAnimationFrame loop, 5 custom vehicle skins, obstacles,
 * animated pedestrian gates, exhaust puffs, confetti, and anti-overlap safety.
 * ============================================================================ */

(function () {
  const CFG = window.NG_CONFIG;
  const LEVELS = window.NG_LEVELS;

  function clamp(v, min, max) {
    return v < min ? min : v > max ? max : v;
  }

  function easeOutCubic(t) {
    return 1 - Math.pow(1 - t, 3);
  }

  function easeInOutQuad(t) {
    return t < 0.5 ? 2 * t * t : 1 - Math.pow(-2 * t + 2, 2) / 2;
  }

  function shadeHex(hex, amount) {
    const clean = hex.replace('#', '');
    const num = parseInt(clean, 16);
    const r = clamp(((num >> 16) & 255) + amount, 0, 255);
    const g = clamp(((num >> 8) & 255) + amount, 0, 255);
    const b = clamp((num & 255) + amount, 0, 255);
    return '#' + ((1 << 24) + (r << 16) + (g << 8) + b).toString(16).slice(1);
  }

  function roundRectPath(ctx, x, y, w, h, r) {
    const rad = Math.min(r, w * 0.5, h * 0.5);
    ctx.beginPath();
    ctx.moveTo(x + rad, y);
    ctx.lineTo(x + w - rad, y);
    ctx.quadraticCurveTo(x + w, y, x + w, y + rad);
    ctx.lineTo(x + w, y + h - rad);
    ctx.quadraticCurveTo(x + w, y + h, x + w - rad, y + h);
    ctx.lineTo(x + rad, y + h);
    ctx.quadraticCurveTo(x, y + h, x, y + h - rad);
    ctx.lineTo(x, y + rad);
    ctx.quadraticCurveTo(x, y, x + rad, y);
    ctx.closePath();
  }

  /**
   * Draws a single vehicle centered at (0, 0) pointing UP (-Y axis).
   * w = vehicle width (across lane), h = vehicle length (along lane).
   * Shared by the main game board AND the Skins Shop preview canvases.
   */
  function drawVehicleLocal(ctx, w, h, baseColor, isTruck, skinId, timeSec, opts) {
    const options = opts || {};
    const shadowOffset = options.lift ? 10 + options.lift * 16 : 4;
    const shadowAlpha = options.lift ? Math.max(0.1, 0.34 - options.lift * 0.2) : 0.34;
    const rad = skinId === 'autorickshaw' ? w * 0.34 : Math.min(w * 0.28, 12);

    // 1. Soft drop shadow
    ctx.save();
    ctx.fillStyle = 'rgba(8, 10, 22, ' + shadowAlpha + ')';
    roundRectPath(ctx, -w / 2 + shadowOffset * 0.4, -h / 2 + shadowOffset, w, h, rad);
    ctx.fill();
    ctx.restore();

    // Determine skin-adjusted body color
    let bodyColor = baseColor;
    let bodyDark = shadeHex(baseColor, -42);
    let bodyLight = shadeHex(baseColor, 34);
    let roofColor = shadeHex(baseColor, 18);

    if (skinId === 'taxi') {
      bodyColor = '#FFC928';
      bodyDark = '#C78E00';
      bodyLight = '#FFE27A';
      roofColor = '#FFD859';
    } else if (skinId === 'neon') {
      bodyColor = '#181C33';
      bodyDark = '#0D1021';
      bodyLight = '#262C4E';
      roofColor = '#1E2340';
    } else if (skinId === 'autorickshaw') {
      bodyColor = '#1E2438';
      bodyDark = '#111524';
      bodyLight = '#323A54';
      roofColor = baseColor;
    }

    // Neon outer glow aura
    if (skinId === 'neon') {
      ctx.save();
      ctx.shadowColor = baseColor;
      ctx.shadowBlur = 12 + Math.sin(timeSec * 5) * 3;
      ctx.strokeStyle = baseColor;
      ctx.lineWidth = 2.5;
      roundRectPath(ctx, -w / 2 + 1, -h / 2 + 1, w - 2, h - 2, rad);
      ctx.stroke();
      ctx.restore();
    }

    // 2. Subtle tires peeking on sides
    const wheelW = Math.max(2.5, w * 0.09);
    const wheelH = Math.max(6, h * 0.14);
    ctx.fillStyle = '#151824';
    const wy1 = -h * 0.32;
    const wy2 = h * 0.22;
    ctx.fillRect(-w / 2 - wheelW * 0.45, wy1, wheelW, wheelH);
    ctx.fillRect(w / 2 - wheelW * 0.55, wy1, wheelW, wheelH);
    ctx.fillRect(-w / 2 - wheelW * 0.45, wy2, wheelW, wheelH);
    ctx.fillRect(w / 2 - wheelW * 0.55, wy2, wheelW, wheelH);

    // 3. Main rounded body shell
    const bodyGrad = ctx.createLinearGradient(-w / 2, -h / 2, w / 2, h / 2);
    bodyGrad.addColorStop(0, bodyLight);
    bodyGrad.addColorStop(0.45, bodyColor);
    bodyGrad.addColorStop(1, bodyDark);

    if (skinId === 'autorickshaw') {
      // Tapered 3-wheeler nose
      ctx.beginPath();
      ctx.moveTo(0, -h / 2);
      ctx.quadraticCurveTo(w * 0.48, -h * 0.46, w / 2, -h * 0.15);
      ctx.lineTo(w / 2, h / 2 - rad * 0.6);
      ctx.quadraticCurveTo(w / 2, h / 2, w / 2 - rad * 0.6, h / 2);
      ctx.lineTo(-w / 2 + rad * 0.6, h / 2);
      ctx.quadraticCurveTo(-w / 2, h / 2, -w / 2, h / 2 - rad * 0.6);
      ctx.lineTo(-w / 2, -h * 0.15);
      ctx.quadraticCurveTo(-w * 0.48, -h * 0.46, 0, -h / 2);
      ctx.closePath();
      ctx.fillStyle = bodyGrad;
      ctx.fill();
    } else {
      roundRectPath(ctx, -w / 2, -h / 2, w, h, rad);
      ctx.fillStyle = bodyGrad;
      ctx.fill();
    }

    // Crisp rim highlight
    ctx.strokeStyle = skinId === 'neon' ? baseColor : 'rgba(255,255,255,0.22)';
    ctx.lineWidth = skinId === 'neon' ? 2 : 1.25;
    roundRectPath(ctx, -w / 2 + 1, -h / 2 + 1, w - 2, h - 2, Math.max(2, rad - 1));
    ctx.stroke();

    // 4. Side mirrors (except autorickshaw)
    if (skinId !== 'autorickshaw') {
      const mW = Math.max(3, w * 0.12);
      const mH = Math.max(3, h * 0.055);
      ctx.fillStyle = bodyDark;
      ctx.fillRect(-w / 2 - mW * 0.6, -h * 0.22, mW, mH);
      ctx.fillRect(w / 2 - mW * 0.4, -h * 0.22, mW, mH);
    }

    // 5. Front & Rear Windshields
    const glassW = w * 0.72;
    const frontGlassY = isTruck ? -h * 0.37 : -h * 0.30;
    const frontGlassH = isTruck ? h * 0.14 : h * 0.18;
    const glassColor = skinId === 'neon' ? '#0B0E1D' : '#1E253D';

    ctx.fillStyle = glassColor;
    roundRectPath(ctx, -glassW / 2, frontGlassY, glassW, frontGlassH, Math.min(6, w * 0.16));
    ctx.fill();

    // Windshield glossy diagonal reflection
    ctx.fillStyle = skinId === 'neon' ? baseColor + '44' : 'rgba(255,255,255,0.22)';
    ctx.beginPath();
    ctx.moveTo(-glassW * 0.36, frontGlassY + 2);
    ctx.lineTo(-glassW * 0.05, frontGlassY + 2);
    ctx.lineTo(-glassW * 0.24, frontGlassY + frontGlassH - 2);
    ctx.lineTo(-glassW * 0.42, frontGlassY + frontGlassH - 2);
    ctx.closePath();
    ctx.fill();

    // Rear glass for cars (trucks have cargo roof)
    if (!isTruck && skinId !== 'autorickshaw') {
      const rearH = h * 0.12;
      const rearY = h * 0.24;
      ctx.fillStyle = glassColor;
      roundRectPath(ctx, -glassW * 0.44, rearY, glassW * 0.88, rearH, Math.min(5, w * 0.14));
      ctx.fill();
    }

    // 6. Roof panel & Skin-Specific Art
    const roofW = w * 0.72;
    const roofY = frontGlassY + frontGlassH + h * 0.03;
    const roofH = isTruck ? h * 0.50 : h * 0.34;

    if (skinId === 'autorickshaw') {
      // Ribbed fabric canopy
      ctx.fillStyle = roofColor;
      roundRectPath(ctx, -w * 0.42, -h * 0.12, w * 0.84, h * 0.56, w * 0.18);
      ctx.fill();
      // Gold stripe across canopy
      ctx.fillStyle = '#FFC928';
      ctx.fillRect(-w * 0.42, h * 0.32, w * 0.84, Math.max(3, h * 0.05));
      ctx.strokeStyle = 'rgba(0,0,0,0.22)';
      ctx.lineWidth = 1.2;
      ctx.beginPath();
      ctx.moveTo(-w * 0.38, h * 0.04);
      ctx.lineTo(w * 0.38, h * 0.04);
      ctx.moveTo(-w * 0.38, h * 0.22);
      ctx.lineTo(w * 0.38, h * 0.22);
      ctx.stroke();
    } else {
      ctx.fillStyle = roofColor;
      roundRectPath(ctx, -roofW / 2, roofY, roofW, roofH, Math.min(7, w * 0.16));
      ctx.fill();
    }

    if (skinId === 'taxi') {
      // Checkered cab stripes along left and right edges
      const sq = Math.max(3, w * 0.11);
      const stripeCount = Math.floor((h * 0.62) / sq);
      const startY = -h * 0.26;
      for (let i = 0; i < stripeCount; i++) {
        ctx.fillStyle = i % 2 === 0 ? '#1B1F3B' : '#FFFFFF';
        ctx.fillRect(-w / 2 + 2, startY + i * sq, sq * 0.7, sq);
        ctx.fillRect(w / 2 - 2 - sq * 0.7, startY + i * sq, sq * 0.7, sq);
      }
      // Subtle color accent band so different taxis remain distinguishable
      ctx.fillStyle = baseColor;
      ctx.fillRect(-w * 0.36, -h / 2 + 2, w * 0.72, Math.max(3, h * 0.045));
      // Glowing roof beacon bar
      ctx.fillStyle = '#1B1F3B';
      roundRectPath(ctx, -w * 0.22, roofY - 1, w * 0.44, Math.max(4, h * 0.055), 3);
      ctx.fill();
      ctx.fillStyle = '#FFF5B8';
      roundRectPath(ctx, -w * 0.14, roofY, w * 0.28, Math.max(2.5, h * 0.035), 2);
      ctx.fill();
    } else if (skinId === 'truckart') {
      // Vibrant folk-art decorative border & geometric diamonds
      const borderColors = ['#FFC928', '#FF5A5F', '#2ECC71', '#3DA5FF'];
      ctx.strokeStyle = '#FFC928';
      ctx.lineWidth = 2;
      roundRectPath(ctx, -roofW / 2 + 2, roofY + 2, roofW - 4, roofH - 4, 5);
      ctx.stroke();
      // Decorative diamonds on hood & tail
      const dots = 4;
      for (let i = 0; i < dots; i++) {
        const dx = -w * 0.3 + (w * 0.6 * i) / (dots - 1);
        ctx.fillStyle = borderColors[i % borderColors.length];
        ctx.beginPath();
        ctx.arc(dx, -h * 0.42, Math.max(2, w * 0.055), 0, Math.PI * 2);
        ctx.fill();
        ctx.fillStyle = borderColors[(i + 2) % borderColors.length];
        ctx.beginPath();
        ctx.arc(dx, h * 0.42, Math.max(2, w * 0.055), 0, Math.PI * 2);
        ctx.fill();
      }
    } else if (skinId === 'neon') {
      // Laser racing stripes
      ctx.strokeStyle = baseColor;
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.moveTo(-w * 0.22, -h * 0.46);
      ctx.lineTo(-w * 0.22, h * 0.46);
      ctx.moveTo(w * 0.22, -h * 0.46);
      ctx.lineTo(w * 0.22, h * 0.46);
      ctx.stroke();
    }

    // 7. Headlights (front = -Y) & Taillights (rear = +Y)
    if (skinId === 'autorickshaw') {
      // Iconic single center round headlight
      ctx.fillStyle = '#FFF9C4';
      ctx.beginPath();
      ctx.arc(0, -h / 2 + Math.max(4, h * 0.06), Math.max(3, w * 0.11), 0, Math.PI * 2);
      ctx.fill();
    } else {
      const hlW = Math.max(4, w * 0.18);
      const hlH = Math.max(2.5, h * 0.045);
      ctx.fillStyle = skinId === 'neon' ? '#E0FFFF' : '#FFF7C2';
      roundRectPath(ctx, -w * 0.38, -h / 2 + 1.5, hlW, hlH, 2);
      ctx.fill();
      roundRectPath(ctx, w * 0.38 - hlW, -h / 2 + 1.5, hlW, hlH, 2);
      ctx.fill();
    }
    // Red brake lights
    const tlW = Math.max(4, w * 0.18);
    const tlH = Math.max(2.2, h * 0.038);
    ctx.fillStyle = '#FF3B4E';
    roundRectPath(ctx, -w * 0.38, h / 2 - tlH - 1.5, tlW, tlH, 1.5);
    ctx.fill();
    roundRectPath(ctx, w * 0.38 - tlW, h / 2 - tlH - 1.5, tlW, tlH, 1.5);
    ctx.fill();

    // 8. Crisp Directional Forward Arrow on Roof (Always clearly readable!)
    const arrowCenterY = skinId === 'autorickshaw' ? h * 0.12 : roofY + roofH * 0.5;
    const arrowSize = Math.min(w * 0.34, roofH * 0.42, 16);

    ctx.save();
    ctx.translate(0, arrowCenterY);
    // Subtle dark halo for contrast on bright yellow/green cars
    ctx.fillStyle = 'rgba(14, 17, 39, 0.32)';
    ctx.beginPath();
    ctx.moveTo(0, -arrowSize * 0.92 + 1.5);
    ctx.lineTo(arrowSize * 0.78, arrowSize * 0.12 + 1.5);
    ctx.lineTo(arrowSize * 0.32, arrowSize * 0.12 + 1.5);
    ctx.lineTo(arrowSize * 0.32, arrowSize * 0.88 + 1.5);
    ctx.lineTo(-arrowSize * 0.32, arrowSize * 0.88 + 1.5);
    ctx.lineTo(-arrowSize * 0.32, arrowSize * 0.12 + 1.5);
    ctx.lineTo(-arrowSize * 0.78, arrowSize * 0.12 + 1.5);
    ctx.closePath();
    ctx.fill();

    ctx.fillStyle = skinId === 'neon' ? baseColor : skinId === 'taxi' ? '#1B1F3B' : '#FFFFFF';
    ctx.beginPath();
    ctx.moveTo(0, -arrowSize * 0.92);
    ctx.lineTo(arrowSize * 0.78, arrowSize * 0.12);
    ctx.lineTo(arrowSize * 0.32, arrowSize * 0.12);
    ctx.lineTo(arrowSize * 0.32, arrowSize * 0.88);
    ctx.lineTo(-arrowSize * 0.32, arrowSize * 0.88);
    ctx.lineTo(-arrowSize * 0.32, arrowSize * 0.12);
    ctx.lineTo(-arrowSize * 0.78, arrowSize * 0.12);
    ctx.closePath();
    ctx.fill();
    ctx.restore();
  }

  function createGameBoard(canvas, callbacks) {
    const ctx = canvas.getContext('2d');
    let rafId = null;
    let lastTs = 0;
    let timeSec = 0;
    let paused = false;

    let cssW = 320;
    let cssH = 320;
    let dpr = 1;

    // Layout geometry
    let roadMargin = 34;
    let lotX = 34;
    let lotY = 34;
    let lotSize = 252;
    let cellSize = 42;

    // Live level state
    let levelData = null;
    let cars = [];
    let obstacles = [];
    let gates = [];
    let exitedCount = 0;
    let totalCars = 0;
    let finished = false;
    let hintCarId = null;
    let towMode = false;
    let tutorialActive = false;
    let tutorialCarId = null;

    // Particles & VFX
    let smokePuffs = [];
    let sparks = [];
    let confetti = [];
    let shockRings = [];

    // Pointer swipe tracking
    let pointerDownInfo = null;

    function getSkinId() {
      return (window.NG_STORAGE && window.NG_STORAGE.state.selectedSkin) || 'classic';
    }

    function computeLayout() {
      const parent = canvas.parentElement;
      if (!parent) return;
      const rect = parent.getBoundingClientRect();
      const side = Math.max(220, Math.floor(Math.min(rect.width, rect.height)));
      cssW = side;
      cssH = side;
      dpr = Math.min(window.devicePixelRatio || 1, 3);
      canvas.width = Math.round(cssW * dpr);
      canvas.height = Math.round(cssH * dpr);
      canvas.style.width = cssW + 'px';
      canvas.style.height = cssH + 'px';

      const N = levelData ? levelData.gridSize : 6;
      roadMargin = clamp(Math.round(side * 0.105), 26, 46);
      lotSize = side - roadMargin * 2;
      lotX = roadMargin;
      lotY = roadMargin;
      cellSize = lotSize / N;
    }

    function getCarRestCenter(car) {
      const vertical = car.dir === 0 || car.dir === 2;
      const cx = lotX + (car.c + (vertical ? 0.5 : car.len * 0.5)) * cellSize;
      const cy = lotY + (car.r + (vertical ? car.len * 0.5 : 0.5)) * cellSize;
      return { x: cx, y: cy };
    }

    function dirToAngle(dir) {
      // Local vehicle faces UP (-Y), which corresponds to angle 0
      if (dir === 0) return 0;
      if (dir === 1) return Math.PI * 0.5;
      if (dir === 2) return Math.PI;
      return -Math.PI * 0.5;
    }

    function loadLevel(data) {
      levelData = data;
      obstacles = (data.obstacles || []).map((o) => Object.assign({}, o));
      gates = (data.gates || []).map((g) => Object.assign({}, g, { openAnim: 0, wasOpen: false }));
      exitedCount = 0;
      finished = false;
      hintCarId = null;
      towMode = false;
      tutorialActive = Boolean(data.isTutorial);
      tutorialCarId = data.tutorialCarId || null;

      smokePuffs = [];
      sparks = [];
      confetti = [];
      shockRings = [];

      computeLayout();

      cars = data.cars.map((c) => {
        const rest = getCarRestCenter(c);
        return Object.assign({}, c, {
          state: 'parked', // 'parked' | 'exiting' | 'bumping' | 'towing' | 'gone'
          x: rest.x,
          y: rest.y,
          angle: dirToAngle(c.dir),
          shake: 0,
          wobble: 0,
          lift: 0,
          scale: 1,
          exitData: null,
          bumpData: null,
          towData: null
        });
      });

      totalCars = cars.length;
      if (callbacks && callbacks.onProgress) {
        callbacks.onProgress(totalCars, totalCars);
      }
    }

    function setTowMode(active) {
      towMode = Boolean(active);
      if (towMode) hintCarId = null;
    }

    function showHint() {
      if (!levelData || finished) return false;
      const movable = LEVELS.getMovableCarIds(cars, obstacles, gates, levelData.gridSize, exitedCount);
      if (movable.length === 0) return false;
      hintCarId = movable[0];
      return true;
    }

    function getParkedCount() {
      let n = 0;
      for (let i = 0; i < cars.length; i++) {
        if (cars[i].state === 'parked' || cars[i].state === 'bumping') n++;
      }
      return n;
    }

    function spawnSmoke(x, y, vx, vy) {
      smokePuffs.push({
        x,
        y,
        vx: vx + (Math.random() - 0.5) * 14,
        vy: vy + (Math.random() - 0.5) * 14,
        r: Math.max(3, cellSize * 0.12),
        life: 0,
        maxLife: 0.42
      });
    }

    function spawnSparks(x, y, color) {
      for (let i = 0; i < 10; i++) {
        const ang = (Math.PI * 2 * i) / 10 + Math.random() * 0.4;
        const spd = 60 + Math.random() * 110;
        sparks.push({
          x,
          y,
          vx: Math.cos(ang) * spd,
          vy: Math.sin(ang) * spd,
          color: color || '#FFC928',
          r: 2.5 + Math.random() * 2.5,
          life: 0,
          maxLife: 0.34
        });
      }
      shockRings.push({
        x,
        y,
        r: 6,
        maxR: Math.max(26, cellSize * 0.8),
        color: color || '#FF4D5E',
        life: 0,
        maxLife: 0.32
      });
    }

    function spawnConfetti() {
      const colors = CFG.COLORS.carPalette;
      for (let i = 0; i < 85; i++) {
        confetti.push({
          x: cssW * (0.15 + Math.random() * 0.7),
          y: cssH * (0.2 + Math.random() * 0.3),
          vx: (Math.random() - 0.5) * 260,
          vy: -140 - Math.random() * 220,
          w: 6 + Math.random() * 6,
          h: 4 + Math.random() * 4,
          rot: Math.random() * Math.PI * 2,
          vrot: (Math.random() - 0.5) * 10,
          color: colors[i % colors.length],
          life: 0,
          maxLife: 1.8 + Math.random() * 0.9
        });
      }
    }

    function checkPathForCar(car) {
      const N = levelData.gridSize;
      const ray = LEVELS.getForwardRay(car, N);

      // Build logical occupancy map of all non-departed cars (excluding self)
      const occCar = new Map();
      for (let i = 0; i < cars.length; i++) {
        const other = cars[i];
        if (other.id === car.id) continue;
        if (other.state === 'exiting' || other.state === 'towing' || other.state === 'gone') continue;
        const cells = LEVELS.getCarCells(other);
        for (let j = 0; j < cells.length; j++) {
          occCar.set(cells[j].r + ',' + cells[j].c, other);
        }
      }

      const obsMap = new Map();
      for (let i = 0; i < obstacles.length; i++) {
        obsMap.set(obstacles[i].r + ',' + obstacles[i].c, obstacles[i]);
      }

      for (let step = 0; step < ray.length; step++) {
        const key = ray[step].r + ',' + ray[step].c;
        if (obsMap.has(key)) {
          return {
            blocked: true,
            stepsBeforeHit: step,
            hitType: 'obstacle',
            hitCar: null
          };
        }
        if (occCar.has(key)) {
          return {
            blocked: true,
            stepsBeforeHit: step,
            hitType: 'car',
            hitCar: occCar.get(key)
          };
        }
      }

      // Check pedestrian gate at exit edge
      for (let g = 0; g < gates.length; g++) {
        if (LEVELS.isBlockedByGate(car, gates[g], exitedCount)) {
          return {
            blocked: true,
            stepsBeforeHit: ray.length,
            hitType: 'gate',
            hitCar: null
          };
        }
      }

      // Check if an actively exiting car is physically inside our forward ray right now
      // If so, add a tiny stagger delay so fast taps chain cleanly without visual overlap!
      let delaySec = 0;
      for (let i = 0; i < cars.length; i++) {
        const other = cars[i];
        if (other.id === car.id || other.state !== 'exiting') continue;
        const oCol = (other.x - lotX) / cellSize;
        const oRow = (other.y - lotY) / cellSize;
        for (let step = 0; step < ray.length; step++) {
          if (Math.hypot(oCol - (ray[step].c + 0.5), oRow - (ray[step].r + 0.5)) < 1.35) {
            delaySec = Math.max(delaySec, 0.14);
            break;
          }
        }
      }

      return { blocked: false, stepsToEdge: ray.length, delaySec };
    }

    function launchCarExit(car, delaySec) {
      const d = LEVELS.DIRS[car.dir];
      const rest = getCarRestCenter(car);
      const roadLaneOffset = roadMargin * 0.52;

      // Waypoint 1: car center reaches the perimeter road lane just outside the lot
      let roadX = rest.x;
      let roadY = rest.y;
      if (car.dir === 0) roadY = lotY - roadLaneOffset;
      else if (car.dir === 2) roadY = lotY + lotSize + roadLaneOffset;
      else if (car.dir === 3) roadX = lotX - roadLaneOffset;
      else if (car.dir === 1) roadX = lotX + lotSize + roadLaneOffset;

      // Turn 90 degrees clockwise onto outer perimeter road and drive off-screen
      const startAngle = dirToAngle(car.dir);
      const turnAngle = startAngle + Math.PI * 0.5;
      let offX = roadX;
      let offY = roadY;
      const extraOff = cellSize * 2.5 + roadMargin;
      if (car.dir === 0) offX = cssW + extraOff;       // UP -> turn RIGHT
      else if (car.dir === 1) offY = cssH + extraOff;  // RIGHT -> turn DOWN
      else if (car.dir === 2) offX = -extraOff;        // DOWN -> turn LEFT
      else if (car.dir === 3) offY = -extraOff;        // LEFT -> turn UP

      const dist1 = Math.hypot(roadX - rest.x, roadY - rest.y);
      const dist2 = Math.hypot(offX - roadX, offY - roadY);
      const dur1 = clamp(0.18 + (dist1 / Math.max(120, lotSize)) * 0.22, 0.18, 0.36);
      const dur2 = clamp(0.24 + (dist2 / Math.max(180, cssW)) * 0.18, 0.22, 0.36);

      car.state = 'exiting';
      car.exitData = {
        delay: delaySec || 0,
        elapsed: 0,
        dur1,
        dur2,
        startX: rest.x,
        startY: rest.y,
        roadX,
        roadY,
        offX,
        offY,
        startAngle,
        turnAngle,
        dirVec: d,
        smokeTimer: 0
      };

      if (hintCarId === car.id) hintCarId = null;
      if (tutorialActive) tutorialActive = false;

      exitedCount++;
      window.NG_AUDIO && window.NG_AUDIO.playCarStart();
      window.NG_STORAGE && window.NG_STORAGE.vibrate(14);

      // Check if any gate just unlocked!
      for (let g = 0; g < gates.length; g++) {
        if (!gates[g].wasOpen && exitedCount >= gates[g].openAfter) {
          gates[g].wasOpen = true;
          window.NG_AUDIO && window.NG_AUDIO.playGateOpen();
          const gx = gates[g].side === 'left' ? lotX : gates[g].side === 'right' ? lotX + lotSize : lotX + (gates[g].start + gates[g].span * 0.5) * cellSize;
          const gy = gates[g].side === 'top' ? lotY : gates[g].side === 'bottom' ? lotY + lotSize : lotY + (gates[g].start + gates[g].span * 0.5) * cellSize;
          spawnSparks(gx, gy, '#2ECC71');
          if (callbacks && callbacks.onGateOpen) callbacks.onGateOpen();
        }
      }

      if (callbacks && callbacks.onProgress) {
        callbacks.onProgress(Math.max(0, totalCars - exitedCount), totalCars);
      }

      // Trigger win once the final car has been cleared!
      if (exitedCount >= totalCars && !finished) {
        finished = true;
        spawnConfetti();
        window.NG_AUDIO && window.NG_AUDIO.playCarExit();
        window.setTimeout(() => {
          if (callbacks && callbacks.onWin) callbacks.onWin();
        }, 560);
      }
    }

    function launchCarBump(car, checkRes) {
      const d = LEVELS.DIRS[car.dir];
      const rest = getCarRestCenter(car);
      // Distance car travels before kissing the obstacle/car
      const travelCells = Math.max(0.18, checkRes.stepsBeforeHit - 0.12);
      const hitX = rest.x + d.dc * travelCells * cellSize;
      const hitY = rest.y + d.dr * travelCells * cellSize;

      // Impact point at the nose of the car
      const halfLen = (car.len * cellSize) * 0.45;
      const noseX = hitX + d.dc * halfLen;
      const noseY = hitY + d.dr * halfLen;

      car.state = 'bumping';
      car.bumpData = {
        elapsed: 0,
        goDur: clamp(0.11 + travelCells * 0.025, 0.11, 0.22),
        holdDur: 0.14,
        backDur: clamp(0.16 + travelCells * 0.025, 0.16, 0.26),
        startX: rest.x,
        startY: rest.y,
        hitX,
        hitY,
        noseX,
        noseY,
        hitCar: checkRes.hitCar,
        hitType: checkRes.hitType,
        impacted: false
      };
    }

    function launchCarTow(car) {
      const rest = getCarRestCenter(car);
      car.state = 'towing';
      car.towData = {
        elapsed: 0,
        dur: 0.58,
        startX: rest.x,
        startY: rest.y
      };
      towMode = false;
      if (hintCarId === car.id) hintCarId = null;
      if (tutorialActive) tutorialActive = false;

      exitedCount++;
      window.NG_AUDIO && window.NG_AUDIO.playTowLift();
      window.NG_STORAGE && window.NG_STORAGE.vibrate(20);
      spawnSparks(rest.x, rest.y, '#3DA5FF');

      for (let g = 0; g < gates.length; g++) {
        if (!gates[g].wasOpen && exitedCount >= gates[g].openAfter) {
          gates[g].wasOpen = true;
          window.NG_AUDIO && window.NG_AUDIO.playGateOpen();
          if (callbacks && callbacks.onGateOpen) callbacks.onGateOpen();
        }
      }

      if (callbacks && callbacks.onTowComplete) callbacks.onTowComplete();
      if (callbacks && callbacks.onProgress) {
        callbacks.onProgress(Math.max(0, totalCars - exitedCount), totalCars);
      }

      if (exitedCount >= totalCars && !finished) {
        finished = true;
        spawnConfetti();
        window.setTimeout(() => {
          if (callbacks && callbacks.onWin) callbacks.onWin();
        }, 560);
      }
    }

    function handleCarAction(car) {
      if (!car || car.state !== 'parked' || finished) return;
      if (towMode) {
        launchCarTow(car);
        return;
      }
      const res = checkPathForCar(car);
      if (!res.blocked) {
        launchCarExit(car, res.delaySec);
      } else {
        launchCarBump(car, res);
      }
    }

    function findCarAtPoint(px, py) {
      // Pass 1: exact padded bounding box hit-test
      for (let i = 0; i < cars.length; i++) {
        const car = cars[i];
        if (car.state !== 'parked') continue;
        const vertical = car.dir === 0 || car.dir === 2;
        const pad = Math.max(4, cellSize * 0.12);
        const x1 = lotX + car.c * cellSize - pad;
        const y1 = lotY + car.r * cellSize - pad;
        const x2 = lotX + (car.c + (vertical ? 1 : car.len)) * cellSize + pad;
        const y2 = lotY + (car.r + (vertical ? car.len : 1)) * cellSize + pad;
        if (px >= x1 && px <= x2 && py >= y1 && py <= y2) {
          return car;
        }
      }
      // Pass 2: forgiving proximity search for small cars on 10x10 / 320px phones
      let best = null;
      let bestDist = cellSize * 0.44;
      for (let i = 0; i < cars.length; i++) {
        const car = cars[i];
        if (car.state !== 'parked') continue;
        const vertical = car.dir === 0 || car.dir === 2;
        const x1 = lotX + car.c * cellSize;
        const y1 = lotY + car.r * cellSize;
        const x2 = lotX + (car.c + (vertical ? 1 : car.len)) * cellSize;
        const y2 = lotY + (car.r + (vertical ? car.len : 1)) * cellSize;
        const cx = clamp(px, x1, x2);
        const cy = clamp(py, y1, y2);
        const dist = Math.hypot(px - cx, py - cy);
        if (dist < bestDist) {
          bestDist = dist;
          best = car;
        }
      }
      return best;
    }

    function getCanvasPoint(evt) {
      const rect = canvas.getBoundingClientRect();
      return {
        x: evt.clientX - rect.left,
        y: evt.clientY - rect.top
      };
    }

    function onPointerDown(evt) {
      if (paused || finished || !levelData) return;
      evt.preventDefault();
      window.NG_AUDIO && window.NG_AUDIO.unlock();
      const pt = getCanvasPoint(evt);
      const car = findCarAtPoint(pt.x, pt.y);
      pointerDownInfo = {
        pointerId: evt.pointerId,
        startX: pt.x,
        startY: pt.y,
        car,
        triggered: false
      };
      if (canvas.setPointerCapture) {
        try { canvas.setPointerCapture(evt.pointerId); } catch (_e) {}
      }
    }

    function onPointerMove(evt) {
      if (!pointerDownInfo || pointerDownInfo.pointerId !== evt.pointerId || pointerDownInfo.triggered) return;
      if (!pointerDownInfo.car) return;
      const pt = getCanvasPoint(evt);
      const dx = pt.x - pointerDownInfo.startX;
      const dy = pt.y - pointerDownInfo.startY;
      const dist = Math.hypot(dx, dy);
      if (dist >= 16) {
        const d = LEVELS.DIRS[pointerDownInfo.car.dir];
        const dot = (dx * d.dc + dy * d.dr) / dist;
        if (dot > 0.45) {
          pointerDownInfo.triggered = true;
          handleCarAction(pointerDownInfo.car);
        }
      }
    }

    function onPointerUp(evt) {
      if (!pointerDownInfo || pointerDownInfo.pointerId !== evt.pointerId) return;
      if (!pointerDownInfo.triggered && pointerDownInfo.car) {
        handleCarAction(pointerDownInfo.car);
      }
      pointerDownInfo = null;
    }

    function onPointerCancel() {
      pointerDownInfo = null;
    }

    canvas.addEventListener('pointerdown', onPointerDown);
    canvas.addEventListener('pointermove', onPointerMove);
    canvas.addEventListener('pointerup', onPointerUp);
    canvas.addEventListener('pointercancel', onPointerCancel);

    function update(dt) {
      timeSec += dt;

      // Animate pedestrian gates opening
      for (let g = 0; g < gates.length; g++) {
        const target = exitedCount >= gates[g].openAfter ? 1 : 0;
        gates[g].openAnim += (target - gates[g].openAnim) * Math.min(1, dt * 8);
      }

      // Update cars
      for (let i = 0; i < cars.length; i++) {
        const car = cars[i];
        if (car.wobble > 0) {
          car.wobble = Math.max(0, car.wobble - dt * 5);
        }

        if (car.state === 'exiting' && car.exitData) {
          const ex = car.exitData;
          if (ex.delay > 0) {
            ex.delay -= dt;
            continue;
          }
          ex.elapsed += dt;
          ex.smokeTimer += dt;

          if (ex.elapsed <= ex.dur1) {
            const t = easeInOutQuad(ex.elapsed / ex.dur1);
            car.x = ex.startX + (ex.roadX - ex.startX) * t;
            car.y = ex.startY + (ex.roadY - ex.startY) * t;
            // Subtle squash impulse at launch
            car.scale = 1 + Math.sin(t * Math.PI) * 0.04;
            if (ex.smokeTimer > 0.055) {
              ex.smokeTimer = 0;
              const rearOffset = (car.len * cellSize) * 0.45;
              spawnSmoke(
                car.x - ex.dirVec.dc * rearOffset,
                car.y - ex.dirVec.dr * rearOffset,
                -ex.dirVec.dc * 26,
                -ex.dirVec.dr * 26
              );
            }
          } else {
            const t2 = clamp((ex.elapsed - ex.dur1) / ex.dur2, 0, 1);
            const turnT = clamp(t2 * 3.2, 0, 1);
            car.angle = ex.startAngle + (ex.turnAngle - ex.startAngle) * easeOutCubic(turnT);
            const moveT = t2 * t2; // smooth acceleration along perimeter road
            car.x = ex.roadX + (ex.offX - ex.roadX) * moveT;
            car.y = ex.roadY + (ex.offY - ex.roadY) * moveT;
            car.scale = 1;
            if (ex.smokeTimer > 0.06 && t2 < 0.7) {
              ex.smokeTimer = 0;
              spawnSmoke(car.x, car.y, 0, 0);
            }
            if (t2 >= 1) {
              car.state = 'gone';
              window.NG_AUDIO && window.NG_AUDIO.playCarExit();
            }
          }
        } else if (car.state === 'bumping' && car.bumpData) {
          const bp = car.bumpData;
          bp.elapsed += dt;
          if (bp.elapsed <= bp.goDur) {
            const t = easeOutCubic(bp.elapsed / bp.goDur);
            car.x = bp.startX + (bp.hitX - bp.startX) * t;
            car.y = bp.startY + (bp.hitY - bp.startY) * t;
          } else if (bp.elapsed <= bp.goDur + bp.holdDur) {
            if (!bp.impacted) {
              bp.impacted = true;
              car.shake = 1;
              if (bp.hitCar) bp.hitCar.wobble = 1;
              spawnSparks(bp.noseX, bp.noseY, '#FF4D5E');
              window.NG_AUDIO && window.NG_AUDIO.playBumpHonk();
              window.NG_STORAGE && window.NG_STORAGE.vibrate(28);
              if (callbacks && callbacks.onBump) {
                callbacks.onBump(bp.hitType);
              }
            }
            const tHold = (bp.elapsed - bp.goDur) / bp.holdDur;
            car.shake = 1 - tHold;
            car.x = bp.hitX;
            car.y = bp.hitY;
          } else {
            const tBack = clamp((bp.elapsed - bp.goDur - bp.holdDur) / bp.backDur, 0, 1);
            const e = easeInOutQuad(tBack);
            car.x = bp.hitX + (bp.startX - bp.hitX) * e;
            car.y = bp.hitY + (bp.startY - bp.hitY) * e;
            car.shake = 0;
            if (tBack >= 1) {
              car.x = bp.startX;
              car.y = bp.startY;
              car.state = 'parked';
              car.bumpData = null;
            }
          }
        } else if (car.state === 'towing' && car.towData) {
          const td = car.towData;
          td.elapsed += dt;
          const t = clamp(td.elapsed / td.dur, 0, 1);
          const e = easeInOutQuad(t);
          car.lift = e;
          car.scale = 1 + e * 0.25;
          car.y = td.startY - e * (cssH * 0.72);
          car.angle = dirToAngle(car.dir) + Math.sin(t * Math.PI * 3) * 0.12;
          if (t >= 1) {
            car.state = 'gone';
          }
        }
      }

      // Update exhaust smoke
      for (let i = smokePuffs.length - 1; i >= 0; i--) {
        const p = smokePuffs[i];
        p.life += dt;
        p.x += p.vx * dt;
        p.y += p.vy * dt;
        p.r += dt * 16;
        if (p.life >= p.maxLife) smokePuffs.splice(i, 1);
      }

      // Update sparks
      for (let i = sparks.length - 1; i >= 0; i--) {
        const s = sparks[i];
        s.life += dt;
        s.x += s.vx * dt;
        s.y += s.vy * dt;
        s.vx *= 0.92;
        s.vy *= 0.92;
        if (s.life >= s.maxLife) sparks.splice(i, 1);
      }

      // Update shock rings
      for (let i = shockRings.length - 1; i >= 0; i--) {
        const r = shockRings[i];
        r.life += dt;
        if (r.life >= r.maxLife) shockRings.splice(i, 1);
      }

      // Update confetti
      for (let i = confetti.length - 1; i >= 0; i--) {
        const c = confetti[i];
        c.life += dt;
        c.vy += 420 * dt;
        c.x += c.vx * dt;
        c.y += c.vy * dt;
        c.rot += c.vrot * dt;
        if (c.life >= c.maxLife) confetti.splice(i, 1);
      }
    }

    function drawRoadAndLot() {
      const N = levelData ? levelData.gridSize : 6;
      // Outer road backdrop
      ctx.fillStyle = '#252A3F';
      roundRectPath(ctx, 0, 0, cssW, cssH, 22);
      ctx.fill();

      // Dashed perimeter traffic loop centerline
      ctx.save();
      ctx.strokeStyle = 'rgba(255, 201, 40, 0.35)';
      ctx.lineWidth = 2;
      ctx.setLineDash([10, 10]);
      const midR = roadMargin * 0.5;
      roundRectPath(ctx, midR, midR, cssW - midR * 2, cssH - midR * 2, 16);
      ctx.stroke();
      ctx.restore();

      // Subtle directional road chevrons in corners
      ctx.fillStyle = 'rgba(244, 244, 248, 0.16)';
      const arrowPts = [
        { x: cssW * 0.5, y: roadMargin * 0.5, a: Math.PI * 0.5 },
        { x: cssW - roadMargin * 0.5, y: cssH * 0.5, a: Math.PI },
        { x: cssW * 0.5, y: cssH - roadMargin * 0.5, a: -Math.PI * 0.5 },
        { x: roadMargin * 0.5, y: cssH * 0.5, a: 0 }
      ];
      for (let i = 0; i < arrowPts.length; i++) {
        const ap = arrowPts[i];
        ctx.save();
        ctx.translate(ap.x, ap.y);
        ctx.rotate(ap.a);
        ctx.beginPath();
        ctx.moveTo(0, -5);
        ctx.lineTo(5, 4);
        ctx.lineTo(-5, 4);
        ctx.closePath();
        ctx.fill();
        ctx.restore();
      }

      // Inner Parking Lot Curb
      ctx.fillStyle = CFG.COLORS.curb;
      roundRectPath(ctx, lotX - 4, lotY - 4, lotSize + 8, lotSize + 8, 16);
      ctx.fill();

      // Parking Lot Asphalt (#3A3F55)
      ctx.fillStyle = CFG.COLORS.asphalt;
      roundRectPath(ctx, lotX, lotY, lotSize, lotSize, 13);
      ctx.fill();

      // Subtle asphalt grid / parking lane lines (#F4F4F8)
      ctx.save();
      ctx.strokeStyle = 'rgba(244, 244, 248, 0.13)';
      ctx.lineWidth = 1.25;
      for (let i = 1; i < N; i++) {
        const posX = lotX + i * cellSize;
        const posY = lotY + i * cellSize;
        ctx.beginPath();
        ctx.moveTo(posX, lotY + 5);
        ctx.lineTo(posX, lotY + lotSize - 5);
        ctx.stroke();

        ctx.beginPath();
        ctx.moveTo(lotX + 5, posY);
        ctx.lineTo(lotX + lotSize - 5, posY);
        ctx.stroke();
      }
      ctx.restore();

      // Crisp corner curb bollards
      const bollards = [
        [lotX - 2, lotY - 2],
        [lotX + lotSize + 2, lotY - 2],
        [lotX - 2, lotY + lotSize + 2],
        [lotX + lotSize + 2, lotY + lotSize + 2]
      ];
      for (let i = 0; i < bollards.length; i++) {
        ctx.fillStyle = '#FFC928';
        ctx.beginPath();
        ctx.arc(bollards[i][0], bollards[i][1], 4.5, 0, Math.PI * 2);
        ctx.fill();
        ctx.fillStyle = '#1B1F3B';
        ctx.beginPath();
        ctx.arc(bollards[i][0], bollards[i][1], 2, 0, Math.PI * 2);
        ctx.fill();
      }
    }

    function drawObstacles() {
      for (let i = 0; i < obstacles.length; i++) {
        const o = obstacles[i];
        const cx = lotX + (o.c + 0.5) * cellSize;
        const cy = lotY + (o.r + 0.5) * cellSize;

        if (o.type === 'cone') {
          const s = cellSize * 0.54;
          // Shadow
          ctx.fillStyle = 'rgba(10, 12, 24, 0.35)';
          roundRectPath(ctx, cx - s * 0.45 + 2, cy - s * 0.45 + 3, s * 0.9, s * 0.9, 5);
          ctx.fill();
          // Orange rubber base
          ctx.fillStyle = '#E85D1A';
          roundRectPath(ctx, cx - s * 0.44, cy - s * 0.44, s * 0.88, s * 0.88, 5);
          ctx.fill();
          // Bright cone outer ring
          ctx.fillStyle = '#FF7A29';
          ctx.beginPath();
          ctx.arc(cx, cy, s * 0.34, 0, Math.PI * 2);
          ctx.fill();
          // White reflective band
          ctx.fillStyle = '#FFFFFF';
          ctx.beginPath();
          ctx.arc(cx, cy, s * 0.21, 0, Math.PI * 2);
          ctx.fill();
          // Cone tip
          ctx.fillStyle = '#FF5A1F';
          ctx.beginPath();
          ctx.arc(cx, cy, s * 0.1, 0, Math.PI * 2);
          ctx.fill();
        } else {
          // Hazard concrete barrier wall
          const w = cellSize * 0.78;
          const h = cellSize * 0.54;
          ctx.save();
          ctx.translate(cx, cy);
          ctx.fillStyle = 'rgba(10, 12, 24, 0.38)';
          roundRectPath(ctx, -w / 2 + 2, -h / 2 + 3, w, h, 6);
          ctx.fill();

          ctx.fillStyle = '#FFC928';
          roundRectPath(ctx, -w / 2, -h / 2, w, h, 6);
          ctx.fill();

          // Diagonal dark hazard stripes clipped inside barrier
          ctx.save();
          roundRectPath(ctx, -w / 2, -h / 2, w, h, 6);
          ctx.clip();
          ctx.fillStyle = '#1B1F3B';
          for (let sx = -w; sx < w; sx += Math.max(8, w * 0.28)) {
            ctx.beginPath();
            ctx.moveTo(sx, -h / 2);
            ctx.lineTo(sx + w * 0.14, -h / 2);
            ctx.lineTo(sx - w * 0.04, h / 2);
            ctx.lineTo(sx - w * 0.18, h / 2);
            ctx.closePath();
            ctx.fill();
          }
          ctx.restore();

          ctx.strokeStyle = 'rgba(255,255,255,0.28)';
          ctx.lineWidth = 1.2;
          roundRectPath(ctx, -w / 2 + 0.5, -h / 2 + 0.5, w - 1, h - 1, 6);
          ctx.stroke();
          ctx.restore();
        }
      }
    }

    function drawGates() {
      for (let g = 0; g < gates.length; g++) {
        const gate = gates[g];
        const remaining = Math.max(0, gate.openAfter - exitedCount);
        const isOpen = remaining === 0;
        const barLen = gate.span * cellSize - 6;
        const barThick = 8;

        let hx = 0;
        let hy = 0;
        let baseAngle = 0;
        let swingDir = -1;

        if (gate.side === 'top') {
          hx = lotX + gate.start * cellSize + 3;
          hy = lotY - 4;
          baseAngle = 0;
          swingDir = -1;
        } else if (gate.side === 'bottom') {
          hx = lotX + gate.start * cellSize + 3;
          hy = lotY + lotSize + 4;
          baseAngle = 0;
          swingDir = 1;
        } else if (gate.side === 'left') {
          hx = lotX - 4;
          hy = lotY + gate.start * cellSize + 3;
          baseAngle = Math.PI * 0.5;
          swingDir = 1;
        } else {
          hx = lotX + lotSize + 4;
          hy = lotY + gate.start * cellSize + 3;
          baseAngle = Math.PI * 0.5;
          swingDir = -1;
        }

        const swingAngle = baseAngle + swingDir * gate.openAnim * (Math.PI * 0.48);

        // Boom arm
        ctx.save();
        ctx.translate(hx, hy);
        ctx.rotate(swingAngle);

        ctx.fillStyle = isOpen ? '#2ECC71' : '#FF4D5E';
        roundRectPath(ctx, 0, -barThick / 2, barLen, barThick, 4);
        ctx.fill();

        // White hazard stripes along gate arm
        ctx.fillStyle = '#FFFFFF';
        for (let sx = 8; sx < barLen - 8; sx += 16) {
          ctx.fillRect(sx, -barThick / 2 + 1, 7, barThick - 2);
        }

        // Hinge post
        ctx.fillStyle = '#272C4F';
        ctx.beginPath();
        ctx.arc(0, 0, 7, 0, Math.PI * 2);
        ctx.fill();
        ctx.strokeStyle = isOpen ? '#2ECC71' : '#FFC928';
        ctx.lineWidth = 2;
        ctx.stroke();
        ctx.restore();

        // Counter badge at gate midpoint
        if (!isOpen) {
          let bx = hx + Math.cos(baseAngle) * (barLen * 0.5);
          let by = hy + Math.sin(baseAngle) * (barLen * 0.5);
          ctx.save();
          ctx.fillStyle = '#1B1F3B';
          ctx.beginPath();
          ctx.arc(bx, by, 11, 0, Math.PI * 2);
          ctx.fill();
          ctx.strokeStyle = '#FF4D5E';
          ctx.lineWidth = 2.2;
          ctx.stroke();

          ctx.fillStyle = '#FFFFFF';
          ctx.font = '900 11px system-ui, -apple-system, sans-serif';
          ctx.textAlign = 'center';
          ctx.textBaseline = 'middle';
          ctx.fillText(String(remaining), bx, by + 0.5);
          ctx.restore();
        }
      }
    }

    function drawCars() {
      const skinId = getSkinId();

      // Draw parked & bumping cars first, then exiting, then towing on top
      const order = ['parked', 'bumping', 'exiting', 'towing'];
      for (let oi = 0; oi < order.length; oi++) {
        const targetState = order[oi];
        for (let i = 0; i < cars.length; i++) {
          const car = cars[i];
          if (car.state !== targetState) continue;

          const carW = cellSize * 0.78;
          const carH = (car.len * cellSize) - cellSize * 0.16;

          const shakeX = car.shake > 0 ? Math.sin(timeSec * 65) * 3.5 * car.shake : 0;
          const wobbleX = car.wobble > 0 ? Math.sin(timeSec * 55) * 2.5 * car.wobble : 0;

          ctx.save();
          ctx.translate(car.x + shakeX + wobbleX, car.y);
          ctx.rotate(car.angle);
          ctx.scale(car.scale, car.scale);

          // Hint golden halo glow
          if (hintCarId === car.id && car.state === 'parked') {
            const pulse = 0.5 + 0.5 * Math.sin(timeSec * 7);
            ctx.save();
            ctx.strokeStyle = 'rgba(255, 201, 40, ' + (0.55 + pulse * 0.45) + ')';
            ctx.lineWidth = 3.5 + pulse * 2;
            ctx.shadowColor = '#FFC928';
            ctx.shadowBlur = 14;
            roundRectPath(ctx, -carW / 2 - 4, -carH / 2 - 4, carW + 8, carH + 8, 12);
            ctx.stroke();
            ctx.restore();
          }

          // Tow mode selectable dashed target outline
          if (towMode && car.state === 'parked') {
            ctx.save();
            ctx.strokeStyle = '#3DA5FF';
            ctx.lineWidth = 2.5;
            ctx.setLineDash([5, 4]);
            roundRectPath(ctx, -carW / 2 - 4, -carH / 2 - 4, carW + 8, carH + 8, 11);
            ctx.stroke();
            ctx.restore();
          }

          drawVehicleLocal(ctx, carW, carH, car.color, car.isTruck, skinId, timeSec, {
            lift: car.lift
          });

          ctx.restore();

          // Tow tractor beam glow while lifting
          if (car.state === 'towing' && car.towData) {
            ctx.save();
            const beamGrad = ctx.createLinearGradient(car.x, 0, car.x, car.y);
            beamGrad.addColorStop(0, 'rgba(61, 165, 255, 0.55)');
            beamGrad.addColorStop(1, 'rgba(61, 165, 255, 0.05)');
            ctx.fillStyle = beamGrad;
            ctx.beginPath();
            ctx.moveTo(car.x - 10, 0);
            ctx.lineTo(car.x + 10, 0);
            ctx.lineTo(car.x + carW * 0.7, car.y);
            ctx.lineTo(car.x - carW * 0.7, car.y);
            ctx.closePath();
            ctx.fill();
            ctx.restore();
          }
        }
      }
    }

    function drawVfx() {
      // Exhaust smoke puffs
      for (let i = 0; i < smokePuffs.length; i++) {
        const p = smokePuffs[i];
        const alpha = (1 - p.life / p.maxLife) * 0.45;
        ctx.fillStyle = 'rgba(235, 240, 255, ' + alpha.toFixed(3) + ')';
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
        ctx.fill();
      }

      // Shock rings
      for (let i = 0; i < shockRings.length; i++) {
        const r = shockRings[i];
        const t = r.life / r.maxLife;
        const rad = r.r + (r.maxR - r.r) * easeOutCubic(t);
        ctx.save();
        ctx.strokeStyle = r.color;
        ctx.globalAlpha = 1 - t;
        ctx.lineWidth = 3 * (1 - t) + 1;
        ctx.beginPath();
        ctx.arc(r.x, r.y, rad, 0, Math.PI * 2);
        ctx.stroke();
        ctx.restore();
      }

      // Sparks
      for (let i = 0; i < sparks.length; i++) {
        const s = sparks[i];
        const alpha = 1 - s.life / s.maxLife;
        ctx.save();
        ctx.globalAlpha = alpha;
        ctx.fillStyle = s.color;
        ctx.beginPath();
        ctx.arc(s.x, s.y, s.r, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();
      }

      // Level 1 Finger Tutorial Pointer
      if (tutorialActive && tutorialCarId) {
        const target = cars.find((c) => c.id === tutorialCarId && c.state === 'parked');
        if (target) {
          const bounce = Math.sin(timeSec * 5.2) * 7;
          const tx = target.x + 10;
          const ty = target.y + 18 + bounce;

          // Pulsing tap ring
          const ringT = (timeSec * 1.4) % 1;
          ctx.save();
          ctx.strokeStyle = 'rgba(255, 201, 40, ' + (1 - ringT).toFixed(2) + ')';
          ctx.lineWidth = 3;
          ctx.beginPath();
          ctx.arc(target.x, target.y, 12 + ringT * 24, 0, Math.PI * 2);
          ctx.stroke();

          // Stylized hand pointer icon drawn in Canvas 2D
          ctx.translate(tx, ty);
          ctx.fillStyle = '#FFFFFF';
          ctx.strokeStyle = '#1B1F3B';
          ctx.lineWidth = 2.5;
          ctx.beginPath();
          // Index finger pointing up-left
          ctx.moveTo(-6, -14);
          ctx.arc(-2, -14, 4.5, Math.PI, 0);
          ctx.lineTo(2.5, -4);
          ctx.arc(6.5, -4, 3.8, Math.PI, 0);
          ctx.lineTo(10.3, -1);
          ctx.arc(13.5, -1, 3.5, Math.PI, 0);
          ctx.lineTo(17, 10);
          ctx.quadraticCurveTo(16, 20, 4, 20);
          ctx.quadraticCurveTo(-8, 20, -10, 10);
          ctx.lineTo(-10, -2);
          ctx.quadraticCurveTo(-10, -6, -6, -6);
          ctx.closePath();
          ctx.fill();
          ctx.stroke();
          ctx.restore();

          // Floating tutorial pill
          const pillW = 148;
          const pillH = 28;
          const px = clamp(target.x - pillW / 2, 12, cssW - pillW - 12);
          const py = Math.max(8, lotY - 12);
          ctx.save();
          ctx.fillStyle = '#FFC928';
          roundRectPath(ctx, px, py, pillW, pillH, 14);
          ctx.fill();
          ctx.fillStyle = '#1B1F3B';
          ctx.font = '900 12px system-ui, -apple-system, sans-serif';
          ctx.textAlign = 'center';
          ctx.textBaseline = 'middle';
          ctx.fillText('TAP CAR TO EXIT!', px + pillW / 2, py + pillH / 2 + 0.5);
          ctx.restore();
        }
      }

      // Win confetti
      for (let i = 0; i < confetti.length; i++) {
        const c = confetti[i];
        const alpha = clamp(1 - (c.life / c.maxLife) * 0.7, 0, 1);
        ctx.save();
        ctx.globalAlpha = alpha;
        ctx.translate(c.x, c.y);
        ctx.rotate(c.rot);
        ctx.fillStyle = c.color;
        ctx.fillRect(-c.w / 2, -c.h / 2, c.w, c.h);
        ctx.restore();
      }
    }

    function draw() {
      ctx.save();
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      ctx.clearRect(0, 0, cssW, cssH);
      drawRoadAndLot();
      if (levelData) {
        drawObstacles();
        drawGates();
        drawCars();
        drawVfx();
      }
      ctx.restore();
    }

    function tick(ts) {
      if (!paused) {
        const dt = lastTs ? Math.min(0.05, (ts - lastTs) / 1000) : 0.016;
        lastTs = ts;
        update(dt);
        draw();
      } else {
        lastTs = ts;
      }
      rafId = window.requestAnimationFrame(tick);
    }

    function start() {
      computeLayout();
      if (rafId === null) {
        lastTs = 0;
        rafId = window.requestAnimationFrame(tick);
      }
    }

    function stop() {
      if (rafId !== null) {
        window.cancelAnimationFrame(rafId);
        rafId = null;
      }
    }

    function setPaused(p) {
      paused = Boolean(p);
      if (!paused) lastTs = 0;
    }

    function resize() {
      computeLayout();
      // Re-anchor parked cars to updated layout coordinates
      for (let i = 0; i < cars.length; i++) {
        if (cars[i].state === 'parked') {
          const rest = getCarRestCenter(cars[i]);
          cars[i].x = rest.x;
          cars[i].y = rest.y;
        }
      }
      draw();
    }

    return {
      loadLevel,
      start,
      stop,
      resize,
      setPaused,
      setTowMode,
      showHint,
      getParkedCount
    };
  }

  function renderSkinPreview(canvas, skinId) {
    const ctx = canvas.getContext('2d');
    const w = 88;
    const h = 64;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    canvas.width = w * dpr;
    canvas.height = h * dpr;
    canvas.style.width = w + 'px';
    canvas.style.height = h + 'px';

    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, w, h);

    // Subtle asphalt pad
    ctx.fillStyle = '#3A3F55';
    roundRectPath(ctx, 4, 4, w - 8, h - 8, 12);
    ctx.fill();

    // Draw horizontal vehicle preview
    ctx.save();
    ctx.translate(w / 2, h / 2);
    ctx.rotate(Math.PI * 0.5);
    const sampleColor =
      skinId === 'taxi'
        ? '#FFC928'
        : skinId === 'autorickshaw'
        ? '#2ECC71'
        : skinId === 'truckart'
        ? '#FF5A5F'
        : skinId === 'neon'
        ? '#3DA5FF'
        : '#FF5A5F';
    drawVehicleLocal(ctx, 28, 56, sampleColor, false, skinId, 0.5, {});
    ctx.restore();
  }

  window.NG_RENDERER = {
    createGameBoard,
    renderSkinPreview,
    drawVehicleLocal
  };
})();
