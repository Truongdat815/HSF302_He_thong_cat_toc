// Thẻ hiện lần lượt khi cuộn tới. Không ẩn sẵn bằng CSS, nên tắt JavaScript trang vẫn đầy đủ.
(() => {
  if (matchMedia('(prefers-reduced-motion: reduce)').matches || !('IntersectionObserver' in window)) return;
  const cards = document.querySelectorAll('#services-grid > article, #barbers-grid > article, #my-visits .visit, .ledger > *, main article.bh-glow-card, #style-icons figure, .booking-service-choice, .account-print main .max-w-md > *');
  if (!cards.length) return;
  const watcher = new IntersectionObserver(entries => {
    entries.filter(entry => entry.isIntersecting).forEach((entry, order) => {
      watcher.unobserve(entry.target);
      entry.target.animate(
        [{ opacity: 0, translate: '0 26px' }, { opacity: 1, translate: '0 0' }],
        { duration: 520, delay: Math.min(order, 6) * 70, easing: 'cubic-bezier(.2, .8, .3, 1)', fill: 'backwards' });
    });
  });
  cards.forEach(card => watcher.observe(card));
})();
