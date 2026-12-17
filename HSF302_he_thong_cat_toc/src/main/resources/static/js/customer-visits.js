// Lịch hẹn của tôi: đưa lịch sắp tới lên đầu theo giờ hẹn và làm nổi lịch gần nhất.
(() => {
  const list = document.getElementById('my-visits');
  if (!list) return;
  const now = Date.now();
  const cards = [...list.querySelectorAll('.visit')].map(node => {
    const starts = Date.parse(node.dataset.visitStarts);
    const open = ['PENDING', 'CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS'].includes(node.dataset.state);
    const serving = ['CHECKED_IN', 'IN_PROGRESS'].includes(node.dataset.state);
    return {node, starts: Number.isNaN(starts) ? 0 : starts, ahead: open && (serving || starts > now)};
  });
  cards.sort((a, b) => b.ahead - a.ahead || (a.ahead ? a.starts - b.starts : b.starts - a.starts));
  list.append(...cards.map(card => card.node));

  const next = cards[0];
  if (!next?.ahead) return;
  next.node.classList.add('is-next');
  const midnight = time => new Date(time).setHours(0, 0, 0, 0);
  const days = Math.round((midnight(next.starts) - midnight(now)) / 864e5);
  const minutes = Math.round((next.starts - now) / 6e4);
  let text = 'Còn ' + days + ' ngày nữa gặp bạn';
  if (minutes <= 0) text = 'Bạn đang ở tiệm';
  else if (minutes < 60) text = 'Còn ' + minutes + ' phút nữa là tới giờ hẹn';
  else if (days === 0) text = 'Hôm nay, còn khoảng ' + Math.round(minutes / 60) + ' tiếng nữa';
  else if (days === 1) text = 'Ngày mai gặp bạn';
  next.node.querySelector('.visit-count').textContent = text;
})();
