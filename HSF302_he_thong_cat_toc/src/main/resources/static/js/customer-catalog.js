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
  const picked = new Map();
  const storageKey = 'barberhub.catalog-selection';
  const vnd = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 2 });

  try {
    const stored = JSON.parse(sessionStorage.getItem(storageKey) || '[]');
    for (const item of stored) {
      if (/^\d+$/.test(item.id) && /^\d+$/.test(item.branch) &&
          Number.isFinite(item.price) && Number.isSafeInteger(item.duration)) {
        picked.set(item.id, item);
      }
    }
  } catch {
    picked.clear();
  }

  function itemFrom(button) {
    return { id: button.dataset.catalogPick, branch: button.dataset.branch,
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

  function render() {
    const items = Array.from(picked.values());
    const sum = items.reduce((result, item) => ({
      price: result.price + item.price, duration: result.duration + item.duration
    }), { price: 0, duration: 0 });
    bar.classList.toggle('hidden', items.length === 0);
    document.getElementById('sel-count').textContent = items.length;
    document.getElementById('sel-summary').textContent = `${vnd.format(sum.price)}đ • ${sum.duration} phút`;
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
      error.hidden = true;
      if (picked.has(item.id)) {
        picked.delete(item.id);
      } else {
        if (Array.from(picked.values()).some(existing => existing.branch !== item.branch)) {
          error.textContent = 'Hãy chọn các dịch vụ cùng chi nhánh.';
          error.hidden = false;
          return;
        }
        picked.set(item.id, item);
      }
      render();
    });
  }

  document.getElementById('clear-sel-btn').addEventListener('click', () => {
    error.hidden = true;
    picked.clear();
    render();
  });
  render();
})();
