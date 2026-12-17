(() => {
  const bear = document.querySelector('.bh-bear');
  if (!bear) return;

  const mascot = document.querySelector('.bh-book-bear');
  const photos = bear.querySelectorAll('.bh-bear-photo');
  const hair = mascot.querySelectorAll('#bear-hair > g');
  const label = bear.querySelector('.bh-bear-switch span');
  const reset = bear.querySelector('.bh-bear-reset');
  const initialLabel = label.textContent;
  let current = -1;

  function show(index) {
    current = index;
    photos.forEach((photo, i) => { photo.hidden = i !== index; });
    hair.forEach((cut, i) => cut.toggleAttribute('hidden', i !== Math.max(0, index)));
    label.textContent = photos[index]?.alt ?? initialLabel;
    reset.hidden = index < 0;
    mascot.classList.toggle('is-styled', index >= 0);
  }

  const next = bear.querySelector('.bh-bear-switch');
  next.addEventListener('click', () => show((current + 1) % photos.length));
  document.querySelector('#open-styles').addEventListener('click', () => {
    show(0);
    bear.showModal();
  });
  reset.addEventListener('click', () => bear.close());
  bear.addEventListener('close', () => show(-1));

  const pupil = mascot.querySelector('.pupil');
  const reduced = matchMedia('(prefers-reduced-motion: reduce)');
  document.addEventListener('pointermove', event => {
    if (current >= 0 || reduced.matches || event.pointerType !== 'mouse') return;
    const rect = mascot.querySelector('svg').getBoundingClientRect();
    if (rect.bottom < 0 || rect.top > innerHeight) return;
    const angle = Math.atan2(event.clientY - rect.top - rect.height * .41,
                             event.clientX - rect.left - rect.width / 2);
    pupil.setAttribute('transform', 'translate(' + 10 * Math.cos(angle) + ' ' + 8 * Math.sin(angle) + ')');
  }, { passive: true });
})();
