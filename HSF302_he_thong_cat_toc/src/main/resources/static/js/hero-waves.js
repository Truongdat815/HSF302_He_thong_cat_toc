(() => {
  const hero = document.querySelector('.bh-home-hero');
  if (!hero) return;
  const photos = [...hero.querySelectorAll('.bh-home-backdrop')];
  const toggle = hero.querySelector('.wave-toggle');
  const reduced = matchMedia('(prefers-reduced-motion: reduce)');
  let paused = reduced.matches, visible = true, current = 0, timer;

  function schedule() {
    clearTimeout(timer);
    const stopped = paused || !visible || document.hidden;
    hero.classList.toggle('wave-paused', stopped);
    toggle.classList.toggle('play', paused);
    toggle.setAttribute('aria-label', paused ? 'Phát ảnh nền' : 'Tạm dừng ảnh nền');
    if (!stopped && !hero.querySelector('.arriving')) timer = setTimeout(advance, 6000);
  }

  function advance() {
    const next = photos.findIndex((_, i) => {
      const photo = photos[(current + i + 1) % photos.length];
      return photo.complete && photo.naturalWidth && photo !== photos[current];
    });
    if (next < 0) return schedule();
    const old = photos[current];
    current = (current + next + 1) % photos.length;
    const photo = photos[current];
    old.classList.add('outgoing');
    photo.hidden = false;
    photo.classList.add('drifting', 'arriving');
    function finish(event) {
      if (event.animationName !== 'photo-wave') return;
      photo.removeEventListener('animationend', finish);
      old.hidden = true;
      old.classList.remove('outgoing', 'drifting');
      photo.classList.remove('arriving');
      schedule();
    }
    photo.addEventListener('animationend', finish);
  }

  toggle.hidden = false;
  toggle.addEventListener('click', () => { paused = !paused; schedule(); });
  reduced.addEventListener('change', () => { paused = reduced.matches; schedule(); });
  document.addEventListener('visibilitychange', schedule);
  if ('IntersectionObserver' in window) {
    new IntersectionObserver(([entry]) => {
      visible = entry.isIntersecting;
      schedule();
    }).observe(hero);
  }
  photos[0].classList.add('drifting');
  schedule();
})();
