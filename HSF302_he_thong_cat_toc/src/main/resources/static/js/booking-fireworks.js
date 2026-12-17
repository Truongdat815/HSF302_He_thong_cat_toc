// Pháo hoa mừng đặt lịch thành công: bắn vài giây rồi tự dọn. Mỗi mã lịch chỉ bắn một lần.
(() => {
  const stage = document.querySelector('[data-fireworks]');
  if (!stage || matchMedia('(prefers-reduced-motion: reduce)').matches) return;
  const key = 'fireworks:' + stage.dataset.fireworks;
  try {
    if (sessionStorage.getItem(key)) return;
    sessionStorage.setItem(key, '1');
  } catch { /* trình duyệt chặn lưu trữ thì cứ bắn */ }

  const canvas = document.createElement('canvas');
  canvas.className = 'fireworks';
  canvas.setAttribute('aria-hidden', 'true');
  document.body.append(canvas);
  const ink = canvas.getContext('2d');
  const COLORS = ['#b5442f', '#d9992b', '#27407a', '#2e7a58', '#e06a4e', '#8a5fa8'];
  const pick = list => list[Math.floor(Math.random() * list.length)];
  const between = (low, high) => low + Math.random() * (high - low);
  let width = 0;
  let height = 0;
  const fit = () => {
    const ratio = Math.min(devicePixelRatio || 1, 2);
    width = innerWidth;
    height = innerHeight;
    canvas.width = width * ratio;
    canvas.height = height * ratio;
    ink.setTransform(ratio, 0, 0, ratio, 0, 0);
  };
  fit();
  addEventListener('resize', fit);

  const rockets = [];
  const sparks = [];
  const papers = [];
  const small = width < 700;

  function launch(x, y) {
    rockets.push({x, y: height + 10, from: height + 10, to: y, age: 0, life: 42, color: pick(COLORS)});
  }
  function burst(x, y, color) {
    const count = small ? 48 : 84;
    const power = small ? 5.6 : 9.4;
    const second = pick(COLORS);
    for (let index = 0; index < count; index++) {
      const angle = index / count * Math.PI * 2;
      const speed = power * (index % 3 === 0 ? .55 : 1) * between(.86, 1.06);
      sparks.push({x, y, px: x, py: y, vx: Math.cos(angle) * speed, vy: Math.sin(angle) * speed, age: 0, life: between(52, 78), color: index % 3 === 0 ? second : color});
    }
  }
  function confetti(x, direction) {
    for (let index = 0; index < (small ? 34 : 64); index++) {
      papers.push({x, y: height + 8, vx: direction * between(2, small ? 6 : 12), vy: -between(9, small ? 16 : 20), turn: between(0, 6), spin: between(-.22, .22), size: between(6, 11), age: 0, life: 230, color: pick(COLORS)});
    }
  }

  const plan = [[4, () => { confetti(0, 1); confetti(width, -1); }], [10, .24, .3], [26, .74, .24], [48, .5, .18], [72, .14, .22], [84, .86, .34], [112, .36, .16], [124, .64, .2], [150, .5, .28]];
  let frame = 0;
  let last = 0;
  function tick(now) {
    // Giữ nhịp 60 khung mỗi giây kể cả trên màn hình 120Hz
    if (now - last < 15) { requestAnimationFrame(tick); return; }
    last = now;
    frame++;
    while (plan.length && plan[0][0] <= frame) {
      const [, x, y] = plan.shift();
      typeof x === 'function' ? x() : launch(width * x, height * y);
    }
    ink.clearRect(0, 0, width, height);
    ink.lineCap = 'round';
    for (let index = rockets.length - 1; index >= 0; index--) {
      const rocket = rockets[index];
      rocket.age++;
      const part = 1 - (1 - rocket.age / rocket.life) ** 2;
      const before = rocket.y;
      rocket.y = rocket.from + (rocket.to - rocket.from) * part;
      ink.strokeStyle = rocket.color;
      ink.lineWidth = 3;
      ink.globalAlpha = .8;
      ink.beginPath();
      ink.moveTo(rocket.x, Math.min(before + 26, height));
      ink.lineTo(rocket.x, rocket.y);
      ink.stroke();
      if (rocket.age >= rocket.life) {
        rockets.splice(index, 1);
        burst(rocket.x, rocket.y, rocket.color);
      }
    }
    for (let index = sparks.length - 1; index >= 0; index--) {
      const spark = sparks[index];
      spark.age++;
      if (spark.age > spark.life) { sparks.splice(index, 1); continue; }
      spark.px = spark.x;
      spark.py = spark.y;
      spark.vx *= .966;
      spark.vy = spark.vy * .966 + .055;
      spark.x += spark.vx;
      spark.y += spark.vy;
      const left = 1 - spark.age / spark.life;
      ink.globalAlpha = Math.min(1, left * 1.8);
      ink.strokeStyle = spark.color;
      ink.lineWidth = 1 + left * 3.2;
      ink.beginPath();
      ink.moveTo(spark.px - spark.vx * 1.5, spark.py - spark.vy * 1.5);
      ink.lineTo(spark.x, spark.y);
      ink.stroke();
    }
    for (let index = papers.length - 1; index >= 0; index--) {
      const paper = papers[index];
      paper.age++;
      paper.vx *= .985;
      paper.vy = Math.min(paper.vy + .3, 2.6);
      paper.x += paper.vx + Math.sin(paper.age / 11 + paper.turn) * .9;
      paper.y += paper.vy;
      paper.turn += paper.spin;
      if (paper.age > paper.life || paper.age > 40 && paper.y > height + 20) { papers.splice(index, 1); continue; }
      ink.save();
      ink.globalAlpha = Math.min(1, (paper.life - paper.age) / 45);
      ink.translate(paper.x, paper.y);
      ink.rotate(paper.turn);
      ink.scale(1, Math.abs(Math.cos(paper.age / 9 + paper.turn)) * .85 + .15);
      ink.fillStyle = paper.color;
      ink.fillRect(-paper.size / 2, -paper.size / 3, paper.size, paper.size * .66);
      ink.restore();
    }
    ink.globalAlpha = 1;
    if (plan.length || rockets.length || sparks.length || papers.length) requestAnimationFrame(tick);
    else {
      removeEventListener('resize', fit);
      canvas.remove();
    }
  }
  requestAnimationFrame(tick);
})();
