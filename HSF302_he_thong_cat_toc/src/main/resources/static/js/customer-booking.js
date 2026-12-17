(() => {
  const id = name => document.getElementById(name);
  const single = id('booking-main-form');
  const combo = id('booking-multistage-form');
  const service = id('multi-service-select');
  const branch = id('branchId');
  const comboBranch = id('multiBranchId');
  const date = id('appointmentDate');
  const time = id('startTimeInput');
  const slots = id('slots-grid');
  const next = id('booking-next');
  const back = id('booking-back');
  const progress = id('booking-progress');
  const controls = id('booking-controls');
  const stageRows = id('multistage-rows');
  const comboBarber = id('combo-barber-select');
  const comboBarberNote = id('combo-barber-note');
  const money = value => Number(value).toLocaleString('vi-VN', {maximumFractionDigits: 0}) + ' VNĐ';
  const displayDate = value => value ? value.split('-').reverse().join('/') : '';
  const chosenServices = () => [...single.querySelectorAll('.svc-checkbox:checked')];
  const chosenBarber = () => single.querySelector('.barber-radio:checked');
  const stageCatalog = STAGE_CATALOG || {};
  const barberServicePrices = typeof BARBER_SERVICE_PRICES !== 'undefined' && BARBER_SERVICE_PRICES ? BARBER_SERVICE_PRICES : {};
  const savedStages = BOOKING_STAGE_DRAFT || [];
  let mode = 'single';
  let step = 1;
  let singleRequest = 0;
  let quoteRequest = 0;
  let comboRequest = 0;
  let stages = [];
  let comboEligibleBarberIds = [];

  function showStep(number, nextMode = mode, focus = true) {
    mode = nextMode;
    step = number;
    single.classList.toggle('hidden', mode !== 'single');
    combo.classList.toggle('hidden', mode !== 'combo');
    const active = mode === 'single' ? single : combo;
    active.dataset.step = String(step);
    active.querySelectorAll('[data-booking-step]').forEach(section => {
      section.classList.toggle('hidden', Number(section.dataset.bookingStep) !== step);
    });
    progress.querySelectorAll('[data-progress]').forEach(item => {
      const current = Number(item.dataset.progress) === step;
      current ? item.setAttribute('aria-current', 'step') : item.removeAttribute('aria-current');
      item.querySelector('button').disabled = Number(item.dataset.progress) >= step;
      item.classList.toggle('bg-matte-black', current);
      item.classList.toggle('text-white', current);
    });
    back.classList.toggle('hidden', step === 1 && mode === 'single');
    const submit = active.querySelector('[data-booking-submit]');
    next.textContent = step === 3 ? submit.querySelector('[data-booking-label]').textContent : step === 2 ? 'Kiểm tra lịch' : 'Chọn thợ và giờ';
    next.disabled = step === 3 && submit.disabled;
    id('booking-step-error').textContent = '';
    updateSummary();
    if (focus) {
      const heading = active.querySelector('[data-booking-step="' + step + '"] h2');
      heading.tabIndex = -1;
      heading.focus({preventScroll: true});
      progress.scrollIntoView({block: 'start'});
    }
  }

  progress.addEventListener('click', event => {
    const target = event.target.closest('[data-progress] button');
    if (!target || target.disabled) return;
    const previousStep = Number(target.parentElement.dataset.progress);
    showStep(previousStep, previousStep === 1 ? 'single' : mode);
  });

  async function json(url, params) {
    const response = await fetch(url + '?' + new URLSearchParams(params));
    if (!response.ok) throw new Error('Không tải được dữ liệu');
    return response.json();
  }

  function serviceParams() {
    const params = new URLSearchParams({branchId: branch.value});
    chosenServices().forEach(input => params.append('serviceIds', input.value));
    if (chosenBarber()?.value) params.set('barberId', chosenBarber().value);
    return params;
  }

  function updateSingleBarbers() {
    const required = chosenServices().flatMap(input => (stageCatalog[input.value] || []).filter(stage => stage.required));
    for (const label of single.querySelectorAll('[data-barber-option]')) {
      const allowed = required.every(stage => stage.barberIds.includes(Number(label.dataset.barberOption)));
      label.classList.toggle('hidden', !allowed);
      label.querySelector('input').disabled = !allowed;
    }
    if (!chosenBarber() || chosenBarber().disabled) single.querySelector('.barber-radio[value=""]').checked = true;
  }

  function syncServiceCardPrices() {
    const selectedBarberInput = chosenBarber();
    const barberId = selectedBarberInput?.value || '';
    const barberPrices = barberId ? (barberServicePrices[barberId] || {}) : {};
    const banner = id('selected-barber-banner');
    const bannerName = id('selected-barber-banner-name');
    if (banner && bannerName) {
      if (barberId) {
        const level = selectedBarberInput?.dataset.level;
        bannerName.textContent = (selectedBarberInput?.dataset.name || 'Thợ đã chọn') + (level ? ' (' + level + ')' : '');
        banner.classList.remove('hidden');
      } else {
        banner.classList.add('hidden');
      }
    }
    single.querySelectorAll('[data-service-price-display]').forEach(el => {
      const svcId = el.dataset.serviceId;
      const base = Number(el.dataset.basePrice || 0);
      const effective = barberId && barberPrices[svcId] != null ? Number(barberPrices[svcId]) : base;
      el.textContent = money(effective);
      const strike = single.querySelector('[data-service-base-strike][data-service-id="' + svcId + '"]');
      if (strike) {
        if (barberId && effective !== base) {
          strike.textContent = money(base);
          strike.classList.remove('hidden');
        } else {
          strike.textContent = '';
          strike.classList.add('hidden');
        }
      }
    });
  }

  function updateSummary() {
    syncServiceCardPrices();
    const request = ++quoteRequest;
    const selected = chosenServices();
    const comboService = service.selectedOptions[0];
    const fixed = mode === 'combo' ? comboBarber?.value : chosenBarber()?.value;
    const barberPrices = fixed ? (barberServicePrices[fixed] || {}) : {};
    const fallback = mode === 'combo'
      ? Number((fixed && barberPrices[service.value] != null) ? barberPrices[service.value] : (comboService?.dataset.price || 0))
      : selected.reduce((total, input) => {
          const effective = (fixed && barberPrices[input.value] != null) ? Number(barberPrices[input.value]) : Number(input.dataset.price);
          return total + effective;
        }, 0);
    const fixedLevel = mode === 'combo'
      ? (BARBER_OPTIONS || []).find(b => String(b.id) === String(fixed))?.level
      : chosenBarber()?.dataset.level;
    const hasPrice = mode === 'combo' ? Boolean(service.value) : selected.length > 0;
    const showPrice = (value, useBase) => {
      const text = money(value);
      const levelSuffix = fixed && fixedLevel ? ' (hạng ' + fixedLevel + ')' : '';
      const count = mode === 'single' && selected.length > 1 ? selected.length + ' dịch vụ, tạm tính ' : 'Tạm tính ';
      id('booking-step-total').textContent = hasPrice ? count + text + levelSuffix : 'Chọn dịch vụ để bắt đầu';
      id('summary-price').textContent = text;
      id('multi-review-total').textContent = text;
      id('booking-price-note').classList.toggle('hidden', !hasPrice || !useBase);
    };
    showPrice(fallback, hasPrice && !fixed);

    id('summary-services').textContent = selected.map(input => input.dataset.name).join(', ');
    id('summary-barber').textContent = chosenBarber()?.dataset.name || 'Tiệm sẽ xếp thợ theo giờ hẹn';
    id('summary-date').textContent = displayDate(date.value);
    id('summary-time').textContent = time.value || 'Chưa chọn';
    id('summary-duration').textContent = selected.reduce((total, input) => total + (stageCatalog[input.value] || [])
      .reduce((minutes, stage) => minutes + stage.estimatedDurationMinutes + stage.minimumGapMinutes, 0), 0) + ' phút';
    id('multistage-summary-title').textContent = comboService?.textContent || 'Combo';
    const comboBarberLabel = comboBarber?.value
      ? 'Thợ phụ trách trọn gói: ' + comboBarber.selectedOptions[0].textContent
      : 'Thợ phụ trách trọn gói: Tiệm sẽ xếp thợ';
    const multiReviewBarber = id('multi-review-barber');
    if (multiReviewBarber) multiReviewBarber.textContent = comboBarberLabel;
    id('multi-review-list').replaceChildren(...stages.map(({stage, day, hour}) => {
      const item = document.createElement('li');
      item.textContent = stage.name + ', ' + displayDate(day.value) + ' ' + hour.value;
      return item;
    }));
    if (!fixed || !hasPrice) return;
    const params = mode === 'combo'
      ? {branchId: comboBranch.value, serviceIds: service.value, barberId: fixed} : serviceParams();
    json('/api/booking/quote', params).then(value => {
      if (request === quoteRequest) showPrice(value, false);
    }).catch(() => {
      if (request === quoteRequest) showPrice(fallback, true);
    });
  }

  function markSlot(selected) {
    for (const button of slots.querySelectorAll('.slot-btn')) {
      const active = button.dataset.time === selected;
      button.setAttribute('aria-pressed', String(active));
      button.classList.toggle('bg-muted-gold', active);
      button.classList.toggle('border-muted-gold', active);
    }
  }

  async function refreshSingle(selected = '') {
    const request = ++singleRequest;
    const status = id('slot-loading');
    const retry = id('reload-booking-slots');
    id('slots-empty-alert').classList.add('hidden');
    retry.classList.add('hidden');
    slots.replaceChildren();
    time.value = '';
    if (!date.value || !date.validity.valid || !chosenServices().length) {
      status.textContent = 'Chọn dịch vụ và ngày hẹn để xem giờ trống.';
      return;
    }
    const params = serviceParams();
    params.set('date', date.value);
    status.textContent = 'Đang tải giờ trống…';
    try {
      const result = await json(slots.dataset.slotsUrl, params);
      if (request !== singleRequest) return;
      status.textContent = '';
      const available = result.filter(slot => slot.available);
      id('slots-empty-alert').classList.toggle('hidden', available.length > 0);
      for (const entry of available) {
        const button = document.createElement('button');
        button.type = 'button';
        button.dataset.time = entry.startTime.slice(0, 5);
        button.textContent = button.dataset.time;
        button.className = 'slot-btn rounded-xl border border-outline-variant px-2 py-2.5 text-sm font-bold tabular-nums';
        slots.append(button);
      }
      if (available.some(entry => entry.startTime.slice(0, 5) === selected.slice(0, 5))) time.value = selected.slice(0, 5);
      markSlot(time.value);
    } catch {
      if (request !== singleRequest) return;
      status.textContent = 'Chưa tải được giờ trống. Vui lòng thử lại.';
      retry.classList.remove('hidden');
    }
    if (mode === 'single' && request === singleRequest) updateSummary();
  }

  function syncComboBarberInputs() {
    const selectedBarberId = comboBarber ? comboBarber.value : '';
    for (const item of stages) {
      item.barber.value = selectedBarberId;
    }
  }

  function buildStages(draft = []) {
    ++comboRequest;
    stages = [];
    stageRows.replaceChildren();
    const serviceStages = stageCatalog[service.value] || [];

    // Tính giao tập thợ đủ chuyên môn cho TẤT CẢ công đoạn của gói Combo (1 Combo = 1 Thợ duy nhất)
    if (serviceStages.length) {
      comboEligibleBarberIds = (serviceStages[0].barberIds || []).filter(barberId =>
        serviceStages.every(st => (st.barberIds || []).includes(barberId))
      );
    } else {
      comboEligibleBarberIds = [];
    }

    if (comboBarber) {
      const savedBarber = draft.find(item => item.barberId != null)?.barberId;
      comboBarber.replaceChildren(new Option(
        comboEligibleBarberIds.length
          ? 'Để tiệm chọn thợ'
          : 'Chưa có thợ đủ chuyên môn cho trọn gói Combo này',
        ''
      ));
      for (const option of (BARBER_OPTIONS || []).filter(b => comboEligibleBarberIds.includes(b.id))) {
        comboBarber.add(new Option(option.name + (option.level ? ' (' + option.level + ')' : ''), option.id));
      }
      comboBarber.disabled = comboEligibleBarberIds.length === 0;
      comboBarber.value = savedBarber != null && comboEligibleBarberIds.includes(Number(savedBarber))
        ? String(savedBarber)
        : '';
      if (comboBarberNote) {
        comboBarberNote.textContent = comboEligibleBarberIds.length
          ? 'Có ' + comboEligibleBarberIds.length + ' thợ đủ chuyên môn đảm nhiệm trọn gói Combo này.'
          : 'Hiện chưa có thợ nào đủ chuyên môn cho toàn bộ công đoạn của gói Combo này.';
      }
    }

    for (const [index, stage] of serviceStages.entries()) {
      const saved = draft.find(item => Number(item.serviceStageId) === stage.id);
      const card = document.createElement('fieldset');
      card.className = 'rounded-xl border border-outline-variant bg-surface-low/50 p-4 space-y-3';
      const title = document.createElement('legend');
      title.className = 'px-1 font-bold text-sm';
      const gapNote = stage.minimumGapMinutes > 0 ? ', cách công đoạn trước ít nhất ' + stage.minimumGapMinutes + ' phút' : '';
      title.textContent = 'Công đoạn ' + (index + 1) + ': ' + stage.name + ', ' + stage.estimatedDurationMinutes + ' phút' + gapNote;
      card.append(title);
      const prefix = 'stageBookings[' + index + '].';
      for (const [field, value] of [['serviceId', stage.serviceId], ['serviceStageId', stage.id]]) {
        const hidden = document.createElement('input');
        hidden.type = 'hidden';
        hidden.name = prefix + field;
        hidden.value = value;
        card.append(hidden);
      }
      const barber = document.createElement('input');
      barber.type = 'hidden';
      barber.name = prefix + 'barberId';
      barber.value = comboBarber ? comboBarber.value : '';
      card.append(barber);

      const fields = document.createElement('div');
      fields.className = 'grid gap-3 sm:grid-cols-2';
      const day = document.createElement('input');
      day.type = 'date';
      day.name = prefix + 'appointmentDate';
      day.min = BOOKING_MIN_DATE;
      day.max = BOOKING_MAX_DATE;
      day.required = true;
      day.value = saved?.appointmentDate || date.value || BOOKING_MIN_DATE;
      const hour = document.createElement('select');
      hour.name = prefix + 'startTime';
      hour.required = true;
      hour.add(new Option('Chọn giờ trống', ''));
      for (const [label, input] of [['Ngày thực hiện', day], ['Giờ bắt đầu', hour]]) {
        const wrapper = document.createElement('label');
        wrapper.className = 'block text-sm font-semibold';
        input.className = 'mt-1 w-full rounded-xl border-outline-variant bg-white text-sm';
        wrapper.append(label, input);
        fields.append(wrapper);
      }
      const status = document.createElement('p');
      status.className = 'text-sm text-on-surface-variant';
      status.setAttribute('role', 'status');
      const retry = document.createElement('button');
      retry.type = 'button';
      retry.className = 'hidden text-sm underline';
      retry.textContent = 'Tải lại giờ trống';
      retry.addEventListener('click', () => refreshCombo(index));
      card.append(fields, status, retry);
      stageRows.append(card);
      stages.push({stage, barber, day, hour, status, retry, savedHour: saved?.startTime?.slice(0, 5) || ''});
      day.addEventListener('change', () => {
        stages[index].savedHour = '';
        refreshCombo(index);
      });
      hour.addEventListener('change', () => {
        stages[index].savedHour = hour.value;
        refreshCombo(index + 1);
      });
    }
    if (!stages.length) stageRows.textContent = 'Dịch vụ chưa có công đoạn khả dụng.';
  }

  function separatedByGap(current, previous, candidate) {
    if (!previous) return true;
    const previousEnd = Date.parse(previous.day.value + 'T' + previous.hour.value + ':00Z')
      + (previous.stage.estimatedDurationMinutes + current.stage.minimumGapMinutes) * 60000;
    return Date.parse(current.day.value + 'T' + candidate + ':00Z') >= previousEnd;
  }

  async function refreshCombo(from) {
    const request = ++comboRequest;
    const currentStages = stages;
    const remembered = currentStages.map(({savedHour}) => savedHour);
    for (const item of currentStages.slice(from)) {
      item.hour.replaceChildren(new Option('Chọn giờ trống', ''));
      item.hour.disabled = true;
      item.status.textContent = '';
      item.retry.classList.add('hidden');
    }
    for (let index = from; index < currentStages.length; index++) {
      const item = currentStages[index];
      const previous = currentStages[index - 1];
      if (previous && !previous.hour.value) {
        item.status.textContent = 'Chọn giờ cho công đoạn trước.';
        continue;
      }
      if (previous && item.day.value < previous.day.value) item.day.value = previous.day.value;
      if (!item.day.value || !item.day.validity.valid) {
        item.status.textContent = 'Chọn ngày trong khoảng đặt lịch.';
        continue;
      }
      const candidates = comboBarber && comboBarber.value ? [comboBarber.value] : comboEligibleBarberIds;
      if (!candidates.length) {
        item.status.textContent = 'Chưa có thợ đủ chuyên môn cho trọn gói Combo này.';
        continue;
      }
      item.status.textContent = 'Đang tải giờ trống…';
      try {
        const results = await Promise.all(candidates.map(barberId => json('/api/schedule/availability', {
          branchId: comboBranch.value, stageId: item.stage.id, barberId, date: item.day.value
        })));
        if (request !== comboRequest) return;
        const times = [...new Set(results.flatMap(result => result.slots.map(slot => slot.start.slice(11, 16))))]
          .filter(candidate => separatedByGap(item, previous, candidate)).sort();
        for (const candidate of times) item.hour.add(new Option(candidate, candidate));
        item.hour.disabled = times.length === 0;
        if (times.includes(remembered[index])) item.hour.value = remembered[index];
        item.status.textContent = times.length ? '' : 'Không còn giờ phù hợp. Thử chọn thợ hoặc ngày khác.';
      } catch {
        if (request !== comboRequest) return;
        item.status.textContent = 'Chưa tải được giờ trống.';
        item.retry.classList.remove('hidden');
      }
    }
    if (mode === 'combo' && request === comboRequest) updateSummary();
  }

  function validSchedule() {
    return mode === 'single'
      ? Boolean(chosenServices().length && time.value && date.value)
      : stages.length > 0 && stages.every(({hour, day}) => hour.value && !hour.disabled && day.validity.valid);
  }

  function announceError(message) {
    const output = id('booking-step-error');
    output.textContent = message;
    output.scrollIntoView({block: 'nearest'});
  }

  function openCombo(serviceId, draft = []) {
    comboBranch.value = branch.value;
    service.value = serviceId;
    buildStages(draft);
    showStep(2, 'combo');
    return refreshCombo(0);
  }

  for (const field of [branch, comboBranch]) {
    field.addEventListener('change', () => {
      if (field.value) location.href = '/booking?' + new URLSearchParams({branchId: field.value});
    });
  }
  slots.addEventListener('click', event => {
    const button = event.target.closest('.slot-btn');
    if (!button) return;
    time.value = button.dataset.time;
    markSlot(time.value);
    updateSummary();
  });
  id('reload-booking-slots').addEventListener('click', () => refreshSingle());
  single.querySelectorAll('.svc-checkbox').forEach(input => input.addEventListener('change', () => {
    time.value = '';
    updateSingleBarbers();
    updateSummary();
  }));
  single.querySelectorAll('.barber-radio').forEach(input => input.addEventListener('change', () => {
    updateSummary();
    refreshSingle();
  }));
  id('clear-selected-barber')?.addEventListener('click', () => {
    const autoRadio = single.querySelector('.barber-radio[value=""]');
    if (autoRadio) {
      autoRadio.checked = true;
      updateSummary();
      refreshSingle();
    }
  });
  date.addEventListener('change', () => refreshSingle());
  service.addEventListener('change', () => { buildStages(); refreshCombo(0); updateSummary(); });
  if (comboBarber) {
    comboBarber.addEventListener('change', () => {
      syncComboBarberInputs();
      stages.forEach(item => { item.savedHour = ''; });
      refreshCombo(0);
    });
  }
  back.addEventListener('click', () => {
    if (step === 3) showStep(2);
    else showStep(1, 'single');
  });
  next.addEventListener('click', () => {
    if (step === 3) {
      const form = mode === 'single' ? single : combo;
      form.requestSubmit(form.querySelector('[data-booking-submit]'));
      return;
    }
    if (step === 1) {
      const selected = chosenServices();
      if (mode === 'combo' && service.value) { openCombo(service.value); return; }
      if (!selected.length) { announceError('Chọn ít nhất một dịch vụ để tiếp tục.'); return; }
      const first = selected[0];
      if (selected.length === 1 && first.dataset.combo === 'true' && (stageCatalog[first.value] || []).length > 1) {
        if (service.value === first.value && stages.length) showStep(2, 'combo');
        else openCombo(first.value);
      } else {
        showStep(2, 'single');
        refreshSingle(time.value);
      }
      return;
    }
    if (!validSchedule()) { announceError('Chọn đủ ngày và giờ trống để tiếp tục.'); return; }
    showStep(3);
  });
  for (const form of [single, combo]) {
    form.querySelector('[data-booking-submit]').classList.add('hidden');
    form.addEventListener('submit', event => {
      if (step !== 3 || !validSchedule()) {
        event.preventDefault();
        showStep(2);
        announceError('Hãy kiểm tra và chọn lại giờ trống.');
      }
    });
  }

  single.querySelectorAll('[data-service-duration]').forEach(output => {
    const minutes = (stageCatalog[output.dataset.serviceDuration] || [])
      .reduce((total, stage) => total + stage.estimatedDurationMinutes + stage.minimumGapMinutes, 0);
    if (minutes) output.textContent = minutes + ' phút';
  });
  progress.classList.replace('hidden', 'grid');
  controls.classList.replace('hidden', 'flex');
  updateSingleBarbers();
  const requestedStep = Number(BOOKING_START_STEP);
  if (savedStages.length && (stageCatalog[savedStages[0].serviceId] || []).length) {
    const selected = single.querySelector('.svc-checkbox[value="' + savedStages[0].serviceId + '"]');
    if (selected) selected.checked = true;
    openCombo(String(savedStages[0].serviceId), savedStages).then(() => {
      if (requestedStep === 3 && step === 2 && validSchedule()) showStep(3, 'combo', false);
    });
  } else if (BOOKING_MODE === 'multi' || new URLSearchParams(location.search).get('mode') === 'multi') {
    showStep(1, 'combo', false);
  } else if (requestedStep > 1 && chosenServices().length) {
    showStep(2, 'single', false);
    refreshSingle(time.value).then(() => {
      if (requestedStep === 3 && step === 2 && validSchedule()) showStep(3, 'single', false);
    });
  } else {
    showStep(1, 'single', false);
  }
})();
