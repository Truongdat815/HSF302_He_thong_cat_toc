(() => {
  const quickBooking = document.getElementById('quick-book-form');
  if (quickBooking) {
    const service = document.getElementById('qb-service');
    const branch = document.getElementById('qb-branch');
    const barber = document.getElementById('qb-barber');
    const date = document.getElementById('qb-date');
    const today = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Ho_Chi_Minh' }).format(new Date());
    date.min = today;
    date.value = today;

    function updateOptions() {
      branch.value = service.selectedOptions[0]?.dataset.branch || '';
      for (const option of Array.from(barber.options).slice(1)) {
        const eligible = option.dataset.branch === branch.value && option.dataset.services.split(',').includes(service.value);
        option.hidden = !eligible;
        option.disabled = !eligible;
      }
      if (barber.selectedOptions[0]?.disabled) barber.value = '';
    }

    service.addEventListener('change', updateOptions);
    updateOptions();
  }

  const dialog = document.getElementById('barber-modal');
  if (dialog) {
    const body = document.getElementById('barber-modal-body');
    for (const button of document.querySelectorAll('[data-barber-details]')) {
      button.hidden = false;
      button.addEventListener('click', () => {
        const details = document.getElementById(button.dataset.barberDetails);
        body.replaceChildren(details.content.cloneNode(true));
        dialog.showModal();
      });
    }
  }

  const booking = document.getElementById('catalog-booking');
  if (!booking) return;

  const buttons = Array.from(document.querySelectorAll('[data-catalog-pick]'));
  const bar = document.getElementById('selection-bar');
  const error = document.getElementById('selection-error');
  const main = document.getElementById('sel-main');
  const clash = document.getElementById('sel-clash');
  const swap = document.getElementById('swap-sel-btn');
  let wanted = null;
  const picked = new Map();
  const storageKey = 'barberhub.catalog-selection';
  const vnd = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 0 });

  try {
    const stored = JSON.parse(sessionStorage.getItem(storageKey) || '[]');
    for (const item of stored) {
      if (item.name && item.branchName && /^\d+$/.test(item.id) && /^\d+$/.test(item.branch) &&
          Number.isFinite(item.price) && Number.isSafeInteger(item.duration)) {
        picked.set(item.id, item);
      }
    }
  } catch {
    picked.clear();
  }

  function itemFrom(button) {
    return { id: button.dataset.catalogPick, name: button.dataset.name,
      branch: button.dataset.branch, branchName: button.dataset.branchName,
      price: Number(button.dataset.price), duration: Number(button.dataset.duration) };
  }

  function field(name, value) {
    const input = document.createElement('input');
    input.type = 'hidden';
    input.name = name;
    input.value = value;
    input.dataset.catalogField = '';
    return input;
  }

  // Dịch vụ khác chi nhánh: hỏi ngay trong khay, khách chọn giữ hoặc đổi.
  function ask(item) {
    const wasAsking = wanted;
    wanted = item;
    main.hidden = Boolean(item);
    clash.hidden = !item;
    if (item) {
      const current = picked.values().next().value.branchName;
      error.textContent = `“${item.name}” làm ở ${item.branchName}, còn bạn đang chọn dịch vụ ở ${current}. Mỗi lịch hẹn chỉ đặt được một chi nhánh.`;
      swap.textContent = 'Đổi sang ' + item.branchName;
      swap.focus({ preventScroll: true });
    } else if (wasAsking) {
      buttons.find(button => button.dataset.catalogPick === wasAsking.id)?.focus({ preventScroll: true });
    }
  }

  function chip(item) {
    const row = document.createElement('li');
    const remove = document.createElement('button');
    remove.type = 'button';
    remove.setAttribute('aria-label', 'Bỏ ' + item.name);
    remove.textContent = '×';
    remove.addEventListener('click', () => {
      picked.delete(item.id);
      render();
    });
    row.append(item.name, remove);
    return row;
  }

  function render() {
    const items = Array.from(picked.values());
    const sum = items.reduce((result, item) => ({
      price: result.price + item.price, duration: result.duration + item.duration
    }), { price: 0, duration: 0 });
    bar.classList.toggle('hidden', items.length === 0);
    document.getElementById('sel-count').textContent = items.length;
    document.getElementById('sel-branch').textContent = items[0]?.branchName || '';
    document.getElementById('sel-items').replaceChildren(...items.map(chip));
    const total = document.createElement('strong');
    total.textContent = `${vnd.format(sum.price)} VNĐ`;
    document.getElementById('sel-summary').replaceChildren(total, `${sum.duration} phút`);
    booking.querySelectorAll('[data-catalog-field]').forEach(input => input.remove());
    booking.append(...items.map(item => field('serviceIds', item.id)));
    if (items.length) booking.append(field('branchId', items[0].branch));

    for (const button of buttons) {
      const selected = picked.has(button.dataset.catalogPick);
      button.querySelector('[data-pick-icon]').textContent = selected ? 'check' : 'add';
      button.querySelector('[data-pick-label]').textContent = selected ? 'Đã chọn' : 'Thêm';
      button.setAttribute('aria-pressed', String(selected));
      button.classList.toggle('bg-muted-gold', selected);
      button.classList.toggle('bg-surface-container', !selected);
      button.closest('article').classList.toggle('ring-2', selected);
      button.closest('article').classList.toggle('ring-muted-gold/30', selected);
    }

    try {
      sessionStorage.setItem(storageKey, JSON.stringify(items));
    } catch {
      // Selection still works on the current page if browser storage is unavailable.
    }
  }

  for (const button of buttons) {
    button.hidden = false;
    const item = itemFrom(button);
    if (picked.has(item.id)) picked.set(item.id, item);
    button.addEventListener('click', () => {
      if (wanted) ask(null);
      if (picked.has(item.id)) {
        picked.delete(item.id);
      } else {
        if (Array.from(picked.values()).some(existing => existing.branch !== item.branch)) {
          ask(item);
          return;
        }
        picked.set(item.id, item);
      }
      render();
    });
  }

  document.getElementById('clear-sel-btn').addEventListener('click', () => {
    picked.clear();
    render();
  });
  document.getElementById('keep-sel-btn').addEventListener('click', () => ask(null));
  swap.addEventListener('click', () => {
    const item = wanted;
    picked.clear();
    picked.set(item.id, item);
    ask(null);
    render();
  });
  render();
})();
