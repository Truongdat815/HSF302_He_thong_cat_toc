// Lớp giao diện của trang đặt lịch cho khách đã đăng nhập: phiếu hẹn tự điền, dải ngày, giờ theo buổi, thẻ thợ.
// Mọi lựa chọn vẫn nằm trong biểu mẫu do customer-booking.js quản lý; file này chỉ hiển thị lại và bấm hộ.
(() => {
  const id = name => document.getElementById(name);
  const ticket = document.querySelector('[data-ticket]');
  const desk = id('book-desk');
  if (!ticket || !desk) return;
  const single = id('booking-main-form');
  const combo = id('booking-multistage-form');
  const comboService = id('multi-service-select');
  const comboBarber = id('combo-barber-select');
  const stageRows = id('multistage-rows');
  const slots = id('slots-grid');
  const controls = id('booking-controls');
  const make = (tag, className, text) => {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text) node.textContent = text;
    return node;
  };
  const watch = (nodes, callback, options) => {
    const observer = new MutationObserver(callback);
    nodes.forEach(node => observer.observe(node, options));
  };

  /* ---------- Dải ngày ---------- */
  const WEEKDAYS = ['Chủ nhật', 'Thứ 2', 'Thứ 3', 'Thứ 4', 'Thứ 5', 'Thứ 6', 'Thứ 7'];
  const strips = [];
  const dayName = (value, first) => {
    const gap = Math.round((Date.parse(value) - Date.parse(first)) / 864e5);
    return gap === 0 ? 'Hôm nay' : gap === 1 ? 'Ngày mai' : WEEKDAYS[new Date(value + 'T00:00:00Z').getUTCDay()];
  };
  function addDayStrip(input, place) {
    if (!input.min || !input.max) return;
    const strip = make('div', 'day-strip');
    strip.setAttribute('role', 'group');
    strip.setAttribute('aria-label', 'Chọn ngày');
    for (let day = Date.parse(input.min), end = Date.parse(input.max); day <= end; day += 864e5) {
      const value = new Date(day).toISOString().slice(0, 10);
      const button = make('button', 'day-chip');
      button.type = 'button';
      button.dataset.day = value;
      button.append(make('span', '', dayName(value, input.min)), make('b', '', value.slice(8) + '/' + value.slice(5, 7)));
      button.addEventListener('click', () => {
        input.value = value;
        input.dispatchEvent(new Event('change', {bubbles: true}));
        render();
      });
      strip.append(button);
    }
    place(strip);
    input.classList.add('is-mirrored');
    input.tabIndex = -1;
    strips.push({input, strip});
  }

  /* ---------- Nút chọn thay cho ô sổ xuống ---------- */
  const mirrors = [];
  function addChips(select, className, label, decorate) {
    const row = make('div', className);
    row.setAttribute('role', 'group');
    row.setAttribute('aria-label', label);
    select.after(row);
    select.classList.add('is-mirrored');
    select.tabIndex = -1;
    const build = () => {
      const options = [...select.options].filter(option => option.value || decorate);
      row.replaceChildren(...options.map(option => {
        const button = make('button', decorate ? 'who-card' : 'slot-btn');
        button.type = 'button';
        button.dataset.value = option.value;
        decorate ? decorate(button, option) : button.append(option.textContent);
        button.disabled = select.disabled;
        button.addEventListener('click', () => {
          select.value = option.value;
          mark();
          select.dispatchEvent(new Event('change', {bubbles: true}));
          render();
        });
        return button;
      }));
      mark();
    };
    const mark = () => row.querySelectorAll('button').forEach(button =>
      button.setAttribute('aria-pressed', String(button.dataset.value === select.value && (Boolean(select.value) || Boolean(decorate)))));
    watch([select], build, {childList: true, attributes: true, attributeFilter: ['disabled']});
    mirrors.push(mark);
    build();
  }

  /* ---------- Thợ: ảnh đại diện lấy từ trang Đội ngũ thợ, chưa có thì dùng chữ cái đầu ---------- */
  const faces = new Map();
  const initials = name => {
    const words = name.trim().split(/\s+/);
    return ((words[0]?.[0] || '') + (words.length > 1 ? words.at(-1)[0] : '')).toUpperCase();
  };
  function badge(barberId, name) {
    const node = make('span', 'who-badge');
    node.setAttribute('aria-hidden', 'true');
    if (!barberId) {
      const bear = make('img');
      bear.src = document.querySelector('[data-ticket]').dataset.bear || '/img/bear.svg';
      bear.alt = '';
      node.append(bear);
      node.classList.add('is-bear');
      return node;
    }
    node.dataset.face = barberId;
    node.textContent = initials(name);
    showFace(node);
    return node;
  }
  function showFace(node) {
    const source = faces.get(node.dataset.face);
    if (!source) return;
    const image = make('img');
    image.alt = '';
    image.addEventListener('load', () => node.replaceChildren(image), {once: true});
    image.src = source;
  }
  single.querySelectorAll('.barber-radio').forEach(radio => {
    const card = radio.closest('label');
    card.classList.add('who-card');
    radio.after(badge(radio.value, radio.dataset.name || ''));
  });
  const team = single.querySelector('[data-barber-option]')?.parentElement;
  const anyone = single.querySelector('.barber-radio[value=""]')?.closest('label');
  if (team && anyone) team.prepend(anyone);
  if (comboBarber) {
    addChips(comboBarber, 'who-row', 'Chọn thợ', (button, option) => {
      const [, name, level] = option.textContent.match(/^(.*?)(?: \((.*)\))?$/) || [];
      const text = make('span', 'who-text');
      text.append(make('b', '', name), make('small', '', option.value ? level || '' : 'Ai rảnh giờ đó sẽ làm cho bạn'));
      button.append(badge(option.value, name || ''), text);
    });
  }
  (async () => {
    let url = '/customer/barbers?' + new URLSearchParams({branchId: id('branchId').value});
    for (let page = 0; url && page < 4; page++) {
      const response = await fetch(url);
      if (!response.ok) return;
      const html = new DOMParser().parseFromString(await response.text(), 'text/html');
      html.querySelectorAll('#barbers-grid article').forEach(card => {
        const key = card.querySelector('a[href*="/customer/barbers/"]')?.getAttribute('href').match(/barbers\/(\d+)/)?.[1];
        const source = card.querySelector('img')?.getAttribute('src');
        if (key && source) faces.set(key, source);
      });
      document.querySelectorAll('[data-face]').forEach(showFace);
      url = [...html.querySelectorAll('#barbers-pagination a[href]')].find(link => link.textContent.includes('Sau'))?.getAttribute('href');
    }
  })().catch(() => { /* không có ảnh thì giữ chữ cái đầu */ });

  /* ---------- Giờ trống chia theo buổi ---------- */
  function groupSlots() {
    if (slots.querySelector('.slot-part')) return;
    let part = '';
    slots.querySelectorAll('.slot-btn').forEach(button => {
      const hour = Number(button.dataset.time.slice(0, 2));
      const name = hour < 12 ? 'Sáng' : hour < 17 ? 'Chiều' : 'Tối';
      if (name === part) return;
      part = name;
      button.before(make('p', 'slot-part', name));
    });
  }
  watch([slots], groupSlots, {childList: true});

  addDayStrip(id('appointmentDate'), strip => slots.closest('section').querySelector('#startTimeInput').before(strip));
  function dressStages() {
    stageRows.querySelectorAll('fieldset:not([data-dressed])').forEach(card => {
      card.dataset.dressed = 'true';
      const day = card.querySelector('input[type="date"]');
      const hour = card.querySelector('select');
      if (day) addDayStrip(day, strip => day.after(strip));
      if (hour) addChips(hour, 'hour-row', 'Chọn giờ');
    });
  }
  watch([stageRows], dressStages, {childList: true, subtree: true});

  /* ---------- Gợi ý ghi chú ---------- */
  const HINTS = ['Fade thấp', 'Giữ mái dài', 'Không cạo gáy', 'Tóc đang uốn', 'Da đầu nhạy cảm'];
  document.querySelectorAll('#book-desk textarea[name="note"]').forEach(note => {
    const row = make('div', 'note-row');
    const parts = () => note.value.split(',').map(part => part.trim()).filter(Boolean);
    const mark = () => row.querySelectorAll('button').forEach(button =>
      button.setAttribute('aria-pressed', String(parts().includes(button.textContent))));
    HINTS.forEach(text => {
      const button = make('button', '', text);
      button.type = 'button';
      button.addEventListener('click', () => {
        const list = parts();
        note.value = (list.includes(text) ? list.filter(part => part !== text) : [...list, text]).join(', ');
        mark();
        render();
      });
      row.append(button);
    });
    note.addEventListener('input', mark);
    note.after(row);
    mark();
  });

  /* ---------- Phiếu hẹn ---------- */
  // Bấm thẳng vào bước kế tiếp trên thanh ba bước cũng là đi tiếp.
  id('booking-progress').addEventListener('click', event => {
    const target = Number(event.target.closest('[data-progress]')?.dataset.progress);
    if (target === Number(desk.dataset.step) + 1) id('booking-next').click();
  });

  function write(name, text, blank) {
    const line = ticket.querySelector('[data-ticket-line="' + name + '"]');
    const value = text || blank;
    line.classList.toggle('is-blank', !text);
    if (line.textContent === value) return;
    line.textContent = value;
    line.classList.remove('is-new');
    if (text) {
      void line.offsetWidth;
      line.classList.add('is-new');
    }
  }
  const minutesOf = serviceId => (STAGE_CATALOG?.[serviceId] || [])
    .reduce((total, stage) => total + stage.estimatedDurationMinutes + stage.minimumGapMinutes, 0);
  const shortDay = value => value.slice(8, 10) + '/' + value.slice(5, 7);

  function render() {
    const isCombo = !combo.classList.contains('hidden');
    const form = isCombo ? combo : single;
    const step = Number(form.dataset.step || 1);
    desk.dataset.step = String(step);
    const chosen = [...single.querySelectorAll('.svc-checkbox:checked')];
    const names = isCombo ? [comboService.selectedOptions[0]?.textContent.trim()].filter(Boolean) : chosen.map(input => input.dataset.name);
    const barber = isCombo
      ? comboBarber.value && comboBarber.selectedOptions[0].textContent.replace(/ \(.*\)$/, '')
      : single.querySelector('.barber-radio:checked')?.dataset.name;
    const first = id('appointmentDate').min;
    let when = '';
    let done = false;
    if (isCombo) {
      const stages = [...stageRows.querySelectorAll('fieldset')].map(card => ({
        day: (card.querySelector('input[type="date"]') || card.querySelector('input[name$="appointmentDate"]'))?.value || '',
        hour: card.querySelector('select')?.value || ''
      }));
      const filled = stages.filter(stage => stage.hour);
      when = filled.map(stage => stage.hour + ', ' + dayName(stage.day, first).toLowerCase() + ' ' + shortDay(stage.day)).join('\n');
      done = stages.length > 0 && filled.length === stages.length;
    } else {
      const hour = id('startTimeInput').value;
      const day = id('appointmentDate').value;
      done = Boolean(hour && names.length);
      if (done) when = hour + ', ' + dayName(day, first).toLowerCase() + ' ' + shortDay(day);
    }
    const minutes = isCombo ? minutesOf(comboService.value) : chosen.reduce((total, input) => total + minutesOf(input.value), 0);
    write('branch', id('branchId').selectedOptions[0]?.textContent.trim(), 'Chưa chọn');
    write('services', names.join('\n'), 'Chưa chọn');
    write('barber', names.length && step > 1 ? barber || 'Tiệm xếp thợ' : barber || '', 'Chọn ở bước 2');
    write('when', when, 'Chọn ở bước 2');
    write('duration', names.length && minutes ? 'Khoảng ' + minutes + ' phút' : '', 'Tính theo dịch vụ');
    write('note', form.querySelector('textarea[name="note"]').value.trim(), 'Ghi ở bước 3');
    const total = names.length ? id(isCombo ? 'multi-review-total' : 'summary-price').textContent : '0 VNĐ';
    ticket.querySelector('[data-ticket-total]').textContent = total;
    id('booking-step-total').dataset.short = names.length ? total : 'Chọn dịch vụ';
    ticket.querySelector('[data-ticket-hint]').textContent =
      !names.length ? 'Chọn một dịch vụ để mở phiếu.'
        : step === 1 ? 'Giờ chọn thợ và giờ ghé nhé.'
          : !done ? 'Còn thiếu giờ hẹn.'
            : step === 2 ? 'Đủ rồi, xem lại một lượt nhé.' : 'Bấm xác nhận là tiệm giữ ghế cho bạn.';
    ticket.style.setProperty('--cut', String(!names.length ? 0 : !done ? (step > 1 ? .5 : .33) : step === 3 ? 1 : .78));
    controls.classList.toggle('is-ready', step === 1 ? names.length > 0 : done);
    strips.forEach(({input, strip}) => strip.querySelectorAll('button').forEach(button => {
      button.setAttribute('aria-pressed', String(button.dataset.day === input.value));
    }));
    mirrors.forEach(mark => mark());
  }
  watch(['summary-services', 'summary-barber', 'summary-date', 'summary-time', 'summary-price', 'multi-review-list', 'multi-review-total'].map(id),
    render, {childList: true, characterData: true, subtree: true});
  watch([single, combo], render, {attributes: true, attributeFilter: ['class', 'data-step']});
  desk.addEventListener('change', render);
  desk.addEventListener('input', render);
  render();
})();
