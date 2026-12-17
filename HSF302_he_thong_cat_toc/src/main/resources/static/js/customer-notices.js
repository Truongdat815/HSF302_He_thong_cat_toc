// Mục "Thông báo" của khách: đọc trang Lịch hẹn của chính khách rồi đổi thành các tin cần biết.
// Nếu tải lỗi hoặc tắt JavaScript, nút Thông báo vẫn là link mở trang Lịch hẹn.
// Menu tài khoản ở góc phải: bấm ra ngoài hoặc nhấn Esc thì đóng.
document.querySelectorAll('[data-account-menu]').forEach(menu => {
  document.addEventListener('click', event => { if (!menu.contains(event.target)) menu.open = false; });
  menu.addEventListener('keydown', event => {
    if (event.key !== 'Escape' || !menu.open) return;
    menu.open = false;
    menu.querySelector('summary').focus();
  });
});

// Gấu ở thanh bên đưa mắt theo con trỏ chuột.
(() => {
  const bear = document.querySelector('[data-rail-bear]');
  const pupils = bear?.querySelector('[data-rail-bear-pupils]');
  if (!pupils || matchMedia('(prefers-reduced-motion: reduce)').matches) return;
  document.addEventListener('pointermove', event => {
    if (event.pointerType !== 'mouse') return;
    const box = bear.getBoundingClientRect();
    if (!box.height) return;
    const angle = Math.atan2(event.clientY - box.top - box.height * .45, event.clientX - box.left - box.width / 2);
    pupils.setAttribute('transform', 'translate(' + (10 * Math.cos(angle)).toFixed(1) + ' ' + (9 * Math.sin(angle)).toFixed(1) + ')');
  }, {passive: true});
})();

(() => {
  const openers = [...document.querySelectorAll('[data-notice-open]')];
  if (!openers.length) return;
  const source = openers[0].href;
  const SEEN_KEY = 'notice-seen';
  const DAY = 864e5;
  const read = () => { try { return JSON.parse(localStorage.getItem(SEEN_KEY)) || []; } catch { return []; } };
  const save = keys => { try { localStorage.setItem(SEEN_KEY, JSON.stringify(keys.slice(-60))); } catch { /* trình duyệt chặn lưu trữ */ } };
  const make = (tag, className, text) => {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text) node.textContent = text;
    return node;
  };

  const panel = make('dialog', 'notice-panel');
  panel.setAttribute('aria-labelledby', 'notice-title');
  const head = make('div', 'notice-head');
  const title = make('h2', '', 'Thông báo');
  title.id = 'notice-title';
  const close = make('button', 'notice-close', 'Đóng');
  close.type = 'button';
  close.addEventListener('click', () => panel.close());
  head.append(title, close);
  const body = make('div', 'notice-body');
  body.append(make('p', 'notice-empty', 'Đang tải thông báo…'));
  panel.append(head, body);
  panel.addEventListener('click', event => { if (event.target === panel) panel.close(); });
  document.body.append(panel);

  let notices = null;
  openers.forEach(opener => {
    opener.setAttribute('aria-haspopup', 'dialog');
    opener.addEventListener('click', event => {
      if (event.ctrlKey || event.metaKey || event.shiftKey) return;
      event.preventDefault();
      opener.closest('details')?.removeAttribute('open');
      panel.showModal();
      markSeen();
    });
  });

  fetch(source)
    .then(response => response.ok && !new URL(response.url || source).pathname.endsWith('/login')
      ? response.text() : Promise.reject(new Error(response.status)))
    .then(html => {
      notices = collect(new DOMParser().parseFromString(html, 'text/html'));
      draw();
      panel.open ? markSeen() : count();
    })
    .catch(() => {
      const link = make('a', 'notice-more', 'Mở Lịch hẹn của tôi');
      link.href = source;
      body.replaceChildren(make('p', 'notice-empty', 'Chưa tải được thông báo.'), link);
    });

  function collect(page) {
    const now = Date.now();
    const list = [];
    page.querySelectorAll('.visit').forEach(visit => {
      const link = visit.querySelector('h3 a');
      const starts = Date.parse(visit.dataset.visitStarts);
      if (!link || Number.isNaN(starts)) return;
      const states = [...visit.querySelectorAll('[data-status]')];
      const status = states.at(-1)?.dataset.status;
      const hour = visit.querySelector('.visit-when strong')?.textContent.trim();
      const date = visit.querySelector('.visit-when span')?.textContent.trim().slice(0, 5);
      const when = hour + ' ngày ' + date;
      const name = link.textContent.trim();
      const href = link.getAttribute('href');
      const active = ['PENDING', 'CONFIRMED'].includes(status) && starts > now;
      const add = (rank, kind, icon, heading, text, action, target = href) =>
        list.push({rank, kind, icon, heading, text, action, href: target, starts, key: [href, kind, visit.dataset.visitStarts].join('|')});

      if (states.length > 1 && active) {
        add(0, 'change', 'edit_calendar', 'Tiệm đề xuất đổi lịch', name + ', đang hẹn ' + when + '. Bạn xem và trả lời giúp tiệm nhé.', 'Trả lời đề xuất');
      } else if (active && starts - now < DAY) {
        add(1, 'soon', 'alarm', 'Sắp đến giờ hẹn', name + ' lúc ' + when + '.', 'Xem lịch hẹn');
      } else if (active && status === 'CONFIRMED') {
        add(2, 'confirmed', 'event_available', 'Lịch đã được xác nhận', name + ' lúc ' + when + '.', 'Xem lịch hẹn');
      } else if (active) {
        add(2, 'waiting', 'hourglass_top', 'Lịch đang chờ tiệm xác nhận', name + ' lúc ' + when + '.', 'Xem lịch hẹn');
      } else if (status === 'COMPLETED' && now - starts < 14 * DAY) {
        const review = visit.querySelector('.open-review-btn');
        if (review) {
          const url = new URL(source);
          url.search = new URLSearchParams({tab: 'COMPLETED', reviewDetailId: review.dataset.detailId});
          add(3, 'review', 'rate_review', 'Lần cắt vừa rồi thế nào?', name + ' ngày ' + date + '. Đánh giá giúp thợ làm tốt hơn.', 'Viết đánh giá', url.href);
        }
      } else if (status === 'CANCELLED' && now - starts < 7 * DAY) {
        add(4, 'cancelled', 'event_busy', 'Lịch đã hủy', name + ', hẹn ' + when + '.', 'Xem chi tiết');
      }
    });
    return list.sort((a, b) => a.rank - b.rank || (a.rank < 3 ? a.starts - b.starts : b.starts - a.starts)).slice(0, 8);
  }

  function draw() {
    if (!notices.length) {
      body.replaceChildren(make('p', 'notice-empty', 'Chưa có gì mới. Khi lịch của bạn được xác nhận, đổi giờ hoặc sắp đến hẹn, tin sẽ hiện ở đây.'));
      return;
    }
    const seen = read();
    const list = make('ul', 'notice-list');
    notices.forEach(notice => {
      const item = make('li');
      const link = make('a', 'notice-item' + (notice.kind === 'change' ? ' is-urgent' : ''));
      link.href = notice.href;
      const icon = make('span', 'material-symbols-outlined notranslate', notice.icon);
      icon.setAttribute('aria-hidden', 'true');
      icon.translate = false;
      const text = make('span', 'notice-text');
      const heading = make('strong', '', notice.heading);
      if (!seen.includes(notice.key)) heading.append(' ', make('small', '', 'Mới'));
      text.append(heading, make('span', '', notice.text), make('em', '', notice.action));
      link.append(icon, text);
      item.append(link);
      list.append(item);
    });
    const more = make('a', 'notice-more', 'Xem tất cả lịch hẹn');
    more.href = source;
    body.replaceChildren(list, more);
  }

  // Đề xuất đổi lịch luôn được đếm cho tới khi khách trả lời.
  function count() {
    const seen = read();
    const total = notices.filter(notice => notice.kind === 'change' || !seen.includes(notice.key)).length;
    openers.forEach(opener => {
      const badge = opener.querySelector('[data-notice-count]');
      badge.hidden = !total;
      badge.textContent = total;
      opener.setAttribute('aria-label', total ? 'Thông báo, ' + total + ' tin cần xem' : 'Thông báo');
    });
  }

  function markSeen() {
    if (!notices) return;
    save([...new Set([...read(), ...notices.map(notice => notice.key)])]);
    count();
  }
})();
