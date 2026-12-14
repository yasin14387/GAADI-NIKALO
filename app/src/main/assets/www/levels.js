/* ============================================================================
 * Nikalo Gaadi — Seeded Level Generator & Solvability Verifier (levels.js)
 * Guarantees every level (1 to infinity) is deterministically generated and
 * verified solvable via reverse-placement + independent forward solver.
 * ============================================================================ */

(function () {
  const CFG = window.NG_CONFIG;

  // Direction vectors: 0=UP, 1=RIGHT, 2=DOWN, 3=LEFT
  const DIRS = [
    { id: 0, name: 'up', dr: -1, dc: 0, axis: 'v' },
    { id: 1, name: 'right', dr: 0, dc: 1, axis: 'h' },
    { id: 2, name: 'down', dr: 1, dc: 0, axis: 'v' },
    { id: 3, name: 'left', dr: 0, dc: -1, axis: 'h' }
  ];

  // Mulberry32 deterministic PRNG
  function createRng(seed) {
    let a = seed >>> 0;
    return function next() {
      a |= 0;
      a = (a + 0x6d2b79f5) | 0;
      let t = Math.imul(a ^ (a >>> 15), 1 | a);
      t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }

  function randInt(rng, min, max) {
    return min + Math.floor(rng() * (max - min + 1));
  }

  function shuffle(rng, arr) {
    for (let i = arr.length - 1; i > 0; i--) {
      const j = Math.floor(rng() * (i + 1));
      const tmp = arr[i];
      arr[i] = arr[j];
      arr[j] = tmp;
    }
    return arr;
  }

  function getDifficultyParams(level) {
    const table = CFG.DIFFICULTY_TABLE;
    let tier = table[table.length - 1];
    for (let i = 0; i < table.length; i++) {
      if (level >= table[i].minLevel && level <= table[i].maxLevel) {
        tier = table[i];
        break;
      }
    }

    const span = Number.isFinite(tier.maxLevel)
      ? Math.max(1, tier.maxLevel - tier.minLevel)
      : 40;
    const t = Math.min(1, Math.max(0, (level - tier.minLevel) / span));
    const isBoss = level >= CFG.BOSS_EVERY_N_LEVELS && level % CFG.BOSS_EVERY_N_LEVELS === 0;

    const baseCars = Math.round(tier.minCars + (tier.maxCars - tier.minCars) * t);
    const targetCars = baseCars + (isBoss ? CFG.BOSS_EXTRA_CARS : 0);
    const blockedShare = Math.min(
      0.68,
      tier.minBlockedShare + (tier.maxBlockedShare - tier.minBlockedShare) * t + (isBoss ? 0.05 : 0)
    );

    return {
      level,
      gridSize: tier.gridSize,
      targetCars,
      blockedShare,
      truckChance: tier.truckChance,
      obstacles: tier.obstacles + (isBoss && tier.obstacles > 0 ? 1 : 0),
      gates: tier.gates,
      isBoss
    };
  }

  function getCarCells(car) {
    const cells = [];
    const vertical = car.dir === 0 || car.dir === 2;
    for (let i = 0; i < car.len; i++) {
      cells.push({
        r: vertical ? car.r + i : car.r,
        c: vertical ? car.c : car.c + i
      });
    }
    return cells;
  }

  function getForwardRay(car, gridSize) {
    const ray = [];
    const d = DIRS[car.dir];
    let r = car.r;
    let c = car.c;
    if (car.dir === 1) c = car.c + car.len - 1;
    if (car.dir === 2) r = car.r + car.len - 1;
    r += d.dr;
    c += d.dc;
    while (r >= 0 && r < gridSize && c >= 0 && c < gridSize) {
      ray.push({ r, c });
      r += d.dr;
      c += d.dc;
    }
    return ray;
  }

  function getExitSlot(car) {
    if (car.dir === 0) return { side: 'top', index: car.c };
    if (car.dir === 2) return { side: 'bottom', index: car.c };
    if (car.dir === 3) return { side: 'left', index: car.r };
    return { side: 'right', index: car.r };
  }

  function isBlockedByGate(car, gate, exitedCount) {
    if (!gate || exitedCount >= gate.openAfter) return false;
    const slot = getExitSlot(car);
    return slot.side === gate.side && slot.index >= gate.start && slot.index < gate.start + gate.span;
  }

  /**
   * Independent greedy forward solver.
   * Because clearing a car never blocks another car, a level is solvable
   * if and only if repeatedly clearing unobstructed cars empties the lot.
   */
  function verifySolvable(levelData) {
    const N = levelData.gridSize;
    const remaining = levelData.cars.map((c) => Object.assign({}, c));
    const obsSet = new Set(levelData.obstacles.map((o) => o.r + ',' + o.c));
    const gates = levelData.gates || [];

    let exited = 0;
    const solutionOrder = [];
    let progress = true;

    while (progress && remaining.length > 0) {
      progress = false;
      const occ = new Map();
      for (let i = 0; i < remaining.length; i++) {
        const cells = getCarCells(remaining[i]);
        for (let j = 0; j < cells.length; j++) {
          occ.set(cells[j].r + ',' + cells[j].c, remaining[i].id);
        }
      }

      for (let i = remaining.length - 1; i >= 0; i--) {
        const car = remaining[i];
        let gateBlocked = false;
        for (let g = 0; g < gates.length; g++) {
          if (isBlockedByGate(car, gates[g], exited)) {
            gateBlocked = true;
            break;
          }
        }
        if (gateBlocked) continue;

        const ray = getForwardRay(car, N);
        let clear = true;
        for (let j = 0; j < ray.length; j++) {
          const key = ray[j].r + ',' + ray[j].c;
          if (obsSet.has(key) || occ.has(key)) {
            clear = false;
            break;
          }
        }
        if (clear) {
          solutionOrder.push(car.id);
          remaining.splice(i, 1);
          exited++;
          progress = true;
          break;
        }
      }
    }

    return {
      solvable: remaining.length === 0 && levelData.cars.length > 0,
      solutionOrder
    };
  }

  function buildLevel1Tutorial() {
    const palette = CFG.COLORS.carPalette;
    const cars = [
      { id: 1, r: 2, c: 1, len: 2, dir: 1, color: palette[0], isTruck: false }, // Red -> blocked by Yellow
      { id: 2, r: 1, c: 3, len: 2, dir: 0, color: palette[3], isTruck: false }, // Yellow -> UP (CLEAR! Tutorial target)
      { id: 3, r: 4, c: 2, len: 2, dir: 3, color: palette[1], isTruck: false }, // Blue -> LEFT (CLEAR)
      { id: 4, r: 3, c: 4, len: 2, dir: 2, color: palette[2], isTruck: false }  // Green -> DOWN (CLEAR)
    ];
    return {
      level: 1,
      gridSize: 6,
      isBoss: false,
      isTutorial: true,
      tutorialCarId: 2,
      cars,
      obstacles: [],
      gates: []
    };
  }

  function generateAttempt(params, seed) {
    const rng = createRng(seed);
    const N = params.gridSize;
    const palette = CFG.COLORS.carPalette;

    // 1. Place static obstacles (cones & walls) for level 11+
    const obstacles = [];
    const obsGrid = new Uint8Array(N * N);

    if (params.obstacles > 0) {
      const candidates = [];
      for (let r = 1; r < N - 1; r++) {
        for (let c = 1; c < N - 1; c++) {
          candidates.push({ r, c });
        }
      }
      shuffle(rng, candidates);

      const usedRows = new Map();
      const usedCols = new Map();

      for (let i = 0; i < candidates.length && obstacles.length < params.obstacles; i++) {
        const pt = candidates[i];
        // Avoid clustering obstacles in the same row/column or directly adjacent
        if ((usedRows.get(pt.r) || 0) >= 1) continue;
        if ((usedCols.get(pt.c) || 0) >= 1) continue;
        let adjacent = false;
        for (let j = 0; j < obstacles.length; j++) {
          if (Math.abs(obstacles[j].r - pt.r) + Math.abs(obstacles[j].c - pt.c) <= 1) {
            adjacent = true;
            break;
          }
        }
        if (adjacent) continue;

        const type = obstacles.length % 2 === 0 ? 'cone' : 'wall';
        obstacles.push({ id: 'obs_' + obstacles.length, r: pt.r, c: pt.c, type });
        obsGrid[pt.r * N + pt.c] = 1;
        usedRows.set(pt.r, (usedRows.get(pt.r) || 0) + 1);
        usedCols.set(pt.c, (usedCols.get(pt.c) || 0) + 1);
      }
    }

    // 2. Reverse-placement of cars:
    // Accept a new car ONLY if its forward exit path is completely clear
    // of all cars and obstacles already placed.
    const cars = [];
    const occGrid = new Uint8Array(N * N);
    const rayCoverage = new Array(N * N);
    for (let i = 0; i < N * N; i++) rayCoverage[i] = [];

    const blockedSet = new Set();

    // Build reusable list of all possible placements
    const allPlacements = [];
    for (let len = 2; len <= 3; len++) {
      for (let dir = 0; dir < 4; dir++) {
        const vertical = dir === 0 || dir === 2;
        const maxR = vertical ? N - len : N - 1;
        const maxC = vertical ? N - 1 : N - len;
        for (let r = 0; r <= maxR; r++) {
          for (let c = 0; c <= maxC; c++) {
            allPlacements.push({ r, c, len, dir });
          }
        }
      }
    }

    let nextCarId = 1;
    let colorCursor = Math.floor(rng() * palette.length);

    for (let step = 0; step < params.targetCars; step++) {
      const wantTruck = params.gridSize >= 7 && rng() < params.truckChance;
      const curBlockedRatio = cars.length > 0 ? blockedSet.size / cars.length : 0;
      const needMoreBlocked = curBlockedRatio < params.blockedShare;

      let bestScore = -Infinity;
      const topCandidates = [];

      for (let i = 0; i < allPlacements.length; i++) {
        const cand = allPlacements[i];
        const vertical = cand.dir === 0 || cand.dir === 2;

        // Check body occupancy
        let bodyClear = true;
        for (let k = 0; k < cand.len; k++) {
          const rr = vertical ? cand.r + k : cand.r;
          const cc = vertical ? cand.c : cand.c + k;
          const idx = rr * N + cc;
          if (occGrid[idx] || obsGrid[idx]) {
            bodyClear = false;
            break;
          }
        }
        if (!bodyClear) continue;

        // Check forward exit ray against obstacles & already-placed cars
        const ray = getForwardRay(cand, N);
        let rayClear = true;
        for (let k = 0; k < ray.length; k++) {
          const idx = ray[k].r * N + ray[k].c;
          if (occGrid[idx] || obsGrid[idx]) {
            rayClear = false;
            break;
          }
        }
        if (!rayClear) continue;

        // Score candidate to shape difficulty & visual balance
        let newlyBlocked = 0;
        let alreadyBlockedHits = 0;
        const hitIds = new Set();
        for (let k = 0; k < cand.len; k++) {
          const rr = vertical ? cand.r + k : cand.r;
          const cc = vertical ? cand.c : cand.c + k;
          const watchers = rayCoverage[rr * N + cc];
          for (let w = 0; w < watchers.length; w++) {
            const wid = watchers[w];
            if (!hitIds.has(wid)) {
              hitIds.add(wid);
              if (blockedSet.has(wid)) alreadyBlockedHits++;
              else newlyBlocked++;
            }
          }
        }

        let score = rng() * 1.4;
        if (cand.len === (wantTruck ? 3 : 2)) score += 1.6;
        else if (cand.len === 3) score -= 0.4;

        // Prefer interior placement early so later cars have room to cross exit rays
        const centerR = vertical ? cand.r + (cand.len - 1) * 0.5 : cand.r;
        const centerC = vertical ? cand.c : cand.c + (cand.len - 1) * 0.5;
        const distFromCenter = Math.abs(centerR - (N - 1) / 2) + Math.abs(centerC - (N - 1) / 2);
        if (step < params.targetCars * 0.45) {
          score -= distFromCenter * 0.35;
        }

        if (needMoreBlocked) {
          score += newlyBlocked * 4.2 + alreadyBlockedHits * 0.7;
        } else {
          score -= newlyBlocked * 3.0;
        }

        // Encourage mixing horizontal and vertical orientations
        if (cars.length > 0) {
          const lastVert = cars[cars.length - 1].dir === 0 || cars[cars.length - 1].dir === 2;
          if (lastVert !== vertical) score += 0.9;
        }

        if (score > bestScore - 0.5) {
          if (score > bestScore) {
            bestScore = score;
          }
          topCandidates.push({ cand, score, hitIds, ray });
        }
      }

      if (topCandidates.length === 0) break;

      const filtered = topCandidates.filter((item) => item.score >= bestScore - 0.55);
      const pick = filtered[Math.floor(rng() * filtered.length)];
      const chosen = pick.cand;

      const color = palette[colorCursor % palette.length];
      colorCursor += 1 + Math.floor(rng() * 2);

      const car = {
        id: nextCarId++,
        r: chosen.r,
        c: chosen.c,
        len: chosen.len,
        dir: chosen.dir,
        color,
        isTruck: chosen.len === 3
      };
      cars.push(car);

      const cells = getCarCells(car);
      for (let k = 0; k < cells.length; k++) {
        occGrid[cells[k].r * N + cells[k].c] = 1;
      }
      pick.hitIds.forEach((wid) => blockedSet.add(wid));

      for (let k = 0; k < pick.ray.length; k++) {
        rayCoverage[pick.ray[k].r * N + pick.ray[k].c].push(car.id);
      }
    }

    // 3. Pedestrian Gate (Level 26+):
    // Choose a 2-cell border gate that covers at least 1 early car's exit
    // while leaving the final `openAfter` placed cars completely unobstructed.
    const gates = [];
    if (params.gates > 0 && cars.length >= 8) {
      const openAfter = Math.max(
        3,
        Math.min(6, Math.floor(cars.length * 0.25) + (params.isBoss ? 1 : 0))
      );
      const safeStartIdx = cars.length - openAfter;
      const forbiddenSlots = new Set();
      for (let i = safeStartIdx; i < cars.length; i++) {
        const slot = getExitSlot(cars[i]);
        forbiddenSlots.add(slot.side + ':' + slot.index);
      }

      const earlySlotCounts = new Map();
      for (let i = 0; i < safeStartIdx; i++) {
        const slot = getExitSlot(cars[i]);
        const key = slot.side + ':' + slot.index;
        earlySlotCounts.set(key, (earlySlotCounts.get(key) || 0) + 1);
      }

      const sides = ['top', 'right', 'bottom', 'left'];
      const gateCandidates = [];
      for (let s = 0; s < sides.length; s++) {
        const side = sides[s];
        for (let start = 1; start <= N - 3; start++) {
          const k0 = side + ':' + start;
          const k1 = side + ':' + (start + 1);
          if (forbiddenSlots.has(k0) || forbiddenSlots.has(k1)) continue;
          const covered = (earlySlotCounts.get(k0) || 0) + (earlySlotCounts.get(k1) || 0);
          if (covered >= 1) {
            gateCandidates.push({ side, start, span: 2, openAfter, covered });
          }
        }
      }

      if (gateCandidates.length > 0) {
        gateCandidates.sort((a, b) => b.covered - a.covered);
        const topSlice = gateCandidates.slice(0, Math.min(4, gateCandidates.length));
        const picked = topSlice[Math.floor(rng() * topSlice.length)];
        gates.push({
          id: 'gate_1',
          side: picked.side,
          start: picked.start,
          span: picked.span,
          openAfter: picked.openAfter
        });
      }
    }

    return {
      level: params.level,
      gridSize: N,
      isBoss: params.isBoss,
      isTutorial: false,
      tutorialCarId: null,
      cars,
      obstacles,
      gates
    };
  }

  function generateLevel(levelNumber) {
    const level = Math.max(1, Math.floor(levelNumber));
    if (level === 1) {
      return buildLevel1Tutorial();
    }

    const params = getDifficultyParams(level);
    const minAcceptableCars = Math.max(4, Math.floor(params.targetCars * 0.72));

    let fallback = null;
    for (let attempt = 0; attempt < 25; attempt++) {
      const seed = (level * 2654435761 + attempt * 1013904223) >>> 0;
      const candidate = generateAttempt(params, seed);
      const check = verifySolvable(candidate);
      if (check.solvable) {
        if (!fallback || candidate.cars.length > fallback.cars.length) {
          fallback = candidate;
        }
        if (candidate.cars.length >= minAcceptableCars) {
          return candidate;
        }
      }
    }

    return fallback || buildLevel1Tutorial();
  }

  function getMovableCarIds(cars, obstacles, gates, gridSize, exitedCount) {
    const occ = new Set();
    for (let i = 0; i < cars.length; i++) {
      const c = cars[i];
      if (c.state === 'exiting' || c.state === 'towing' || c.state === 'gone') continue;
      const cells = getCarCells(c);
      for (let j = 0; j < cells.length; j++) {
        occ.add(cells[j].r + ',' + cells[j].c);
      }
    }
    const obsSet = new Set(obstacles.map((o) => o.r + ',' + o.c));
    const movable = [];

    for (let i = 0; i < cars.length; i++) {
      const car = cars[i];
      if (car.state !== 'parked') continue;
      let gateBlocked = false;
      for (let g = 0; g < gates.length; g++) {
        if (isBlockedByGate(car, gates[g], exitedCount)) {
          gateBlocked = true;
          break;
        }
      }
      if (gateBlocked) continue;

      const ray = getForwardRay(car, gridSize);
      let clear = true;
      for (let j = 0; j < ray.length; j++) {
        const key = ray[j].r + ',' + ray[j].c;
        if (obsSet.has(key) || occ.has(key)) {
          clear = false;
          break;
        }
      }
      if (clear) movable.push(car.id);
    }
    return movable;
  }

  window.NG_LEVELS = {
    DIRS,
    getDifficultyParams,
    getCarCells,
    getForwardRay,
    getExitSlot,
    isBlockedByGate,
    verifySolvable,
    generateLevel,
    getMovableCarIds
  };
})();
