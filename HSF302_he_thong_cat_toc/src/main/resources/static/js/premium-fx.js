(function () {
  function initPremiumFX() {
    // 1. Scroll progress bar
    if (!document.querySelector('.bh-progress')) {
      const bar = document.createElement('div');
      bar.className = 'bh-progress';
      document.body.prepend(bar);
      const updateBar = () => {
        const docH = document.documentElement.scrollHeight - window.innerHeight;
        const pct = docH > 0 ? Math.min(100, (window.scrollY / docH) * 100) : 0;
        bar.style.width = pct + '%';
      };
      window.addEventListener('scroll', updateBar, { passive: true });
      updateBar();
    }

    // 2. Sticky pill navbar state
    const onScrollNav = () => {
      const nav = document.querySelector('.bh-nav');
      if (nav) nav.classList.toggle('is-stuck', window.scrollY > 36);
    };
    window.addEventListener('scroll', onScrollNav, { passive: true });
    onScrollNav();

    // 3. Scroll reveal (IntersectionObserver)
    const revealEls = document.querySelectorAll('.bh-reveal');
    if ('IntersectionObserver' in window && revealEls.length) {
      const io = new IntersectionObserver((entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible');
            io.unobserve(entry.target);
          }
        });
      }, { threshold: 0.12, rootMargin: '0px 0px -40px 0px' });
      revealEls.forEach((el) => io.observe(el));
    } else {
      revealEls.forEach((el) => el.classList.add('is-visible'));
    }

    // 4. Radial mouse glow on .bh-glow-card
    document.addEventListener('pointermove', (e) => {
      const card = e.target.closest('.bh-glow-card');
      if (!card) return;
      const rect = card.getBoundingClientRect();
      card.style.setProperty('--mx', (e.clientX - rect.left) + 'px');
      card.style.setProperty('--my', (e.clientY - rect.top) + 'px');
    });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initPremiumFX);
  } else {
    initPremiumFX();
  }
  window.initPremiumFX = initPremiumFX;
})();
