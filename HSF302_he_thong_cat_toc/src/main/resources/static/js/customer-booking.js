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
  let selectedComboServiceIds = [];
  let comboServiceGroups = [];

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

  async function htmlFragment(url, params) {
    const response = await fetch(url + '?' + new URLSearchParams(params));
    if (!response.ok) throw new Error('Không tải được dữ liệu');
    return response.text();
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
    const isMultiServiceCombo = mode === 'combo' && comboServiceGroups.length > 1;
    const fixed = mode === 'combo'
      ? (isMultiServiceCombo ? null : comboBarber?.value)
      : chosenBarber()?.value;
    const barberPrices = fixed ? (barberServicePrices[fixed] || {}) : {};
    const fallback = mode === 'combo'
      ? (comboServiceGroups.length
          ? comboServiceGroups.reduce((total, group) => {
              const gBarber = group.barberSelect?.value || '';
              const gPrices = gBarber ? (barberServicePrices[gBarber] || {}) : {};
              const eff = gBarber && gPrices[group.serviceId] != null ? Number(gPrices[group.serviceId]) : Number(group.basePrice || 0);
              return total + eff;
            }, 0)
          : Number((fixed && barberPrices[service.value] != null) ? barberPrices[service.value] : (comboService?.dataset.price || 0)))
      : selected.reduce((total, input) => {
          const effective = (fixed && barberPrices[input.value] != null) ? Number(barberPrices[input.value]) : Number(input.dataset.price);
          return total + effective;
        }, 0);
    const fixedLevel = mode === 'combo'
      ? (BARBER_OPTIONS || []).find(b => String(b.id) === String(fixed))?.level
      : chosenBarber()?.dataset.level;
    const hasPrice = mode === 'combo' ? (comboServiceGroups.length > 0 || Boolean(service.value)) : selected.length > 0;
    const allComboBarbersChosen = mode === 'combo' && comboServiceGroups.length > 0
      && comboServiceGroups.every(g => Boolean(g.barberSelect?.value));
    const showPrice = (value, useBase) => {
      const text = money(value);
      const levelSuffix = fixed && fixedLevel ? ' (hạng ' + fixedLevel + ')' : '';
      const count = mode === 'single' && selected.length > 1
        ? selected.length + ' dịch vụ, tạm tính '
        : (isMultiServiceCombo ? comboServiceGroups.length + ' dịch vụ/combo, tạm tính ' : 'Tạm tính ');
      id('booking-step-total').textContent = hasPrice ? count + text + levelSuffix : 'Chọn dịch vụ để bắt đầu';
      id('summary-price').textContent = text;
      id('multi-review-total').textContent = text;
      id('booking-price-note').classList.toggle('hidden', !hasPrice || !useBase);
    };
    showPrice(fallback, hasPrice && (mode === 'combo' ? !allComboBarbersChosen : !fixed));

    id('summary-services').textContent = selected.map(input => input.dataset.name).join(', ');
    id('summary-barber').textContent = chosenBarber()?.dataset.name || 'Tiệm sẽ xếp thợ theo giờ hẹn';
    id('summary-date').textContent = displayDate(date.value);
    id('summary-time').textContent = time.value || 'Chưa chọn';
    id('summary-duration').textContent = selected.reduce((total, input) => total + (stageCatalog[input.value] || [])
      .reduce((minutes, stage) => minutes + stage.estimatedDurationMinutes + stage.minimumGapMinutes, 0), 0) + ' phút';
    id('multistage-summary-title').textContent = comboServiceGroups.length
      ? comboServiceGroups.map(g => g.serviceName).join(' + ')
      : (comboService?.textContent || 'Combo');
    const comboBarberLabel = isMultiServiceCombo
      ? comboServiceGroups.map(g => g.serviceName + ': ' + (g.barberSelect?.value ? g.barberSelect.selectedOptions[0].textContent : 'Tiệm sẽ xếp thợ')).join(' · ')
      : (comboBarber?.value
          ? 'Thợ phụ trách trọn gói: ' + comboBarber.selectedOptions[0].textContent
          : 'Thợ phụ trách trọn gói: Tiệm sẽ xếp thợ');
    const multiReviewBarber = id('multi-review-barber');
    if (multiReviewBarber) multiReviewBarber.textContent = comboBarberLabel;
    id('multi-review-list').replaceChildren(...stages.map(({stage, serviceName, day, hour}) => {
      const item = document.createElement('li');
      const prefix = isMultiServiceCombo && serviceName ? '[' + serviceName + '] ' : '';
      item.textContent = prefix + stage.name + ', ' + displayDate(day.value) + ' ' + hour.value;
      return item;
    }));
    if (!fixed || !hasPrice) return;
    const params = mode === 'combo'
      ? {branchId: comboBranch.value, serviceIds: service.value, barberId: fixed} : serviceParams();
    htmlFragment('/booking/fragments/quote', params).then(html => {
      if (request !== quoteRequest) return;
      const box = document.createElement('div');
      box.innerHTML = html;
      const amount = Number(box.querySelector('[data-amount]')?.dataset.amount);
      showPrice(Number.isFinite(amount) ? amount : fallback, !Number.isFinite(amount));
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
      const html = await htmlFragment(slots.dataset.slotsUrl, params);
      if (request !== singleRequest) return;
      status.textContent = '';
      slots.innerHTML = html;
      const buttons = [...slots.querySelectorAll('.slot-btn')];
      id('slots-empty-alert').classList.toggle('hidden', buttons.length > 0);
      if (buttons.some(btn => btn.dataset.time === selected.slice(0, 5))) time.value = selected.slice(0, 5);
      markSlot(time.value);
    } catch {
      if (request !== singleRequest) return;
      status.textContent = 'Chưa tải được giờ trống. Vui lòng thử lại.';
      retry.classList.remove('hidden');
    }
    if (mode === 'single' && request === singleRequest) updateSummary();
  }

  function syncComboBarberInputs(targetServiceId = null) {
    for (const item of stages) {
      if (targetServiceId != null && String(item.serviceId) !== String(targetServiceId)) continue;
      const group = comboServiceGroups.find(g => String(g.serviceId) === String(item.serviceId));
      item.barber.value = group?.barberSelect ? group.barberSelect.value : (comboBarber ? comboBarber.value : '');
    }
  }

  function serviceMeta(serviceId) {
    const cb = single.querySelector('.svc-checkbox[value="' + serviceId + '"]');
    if (cb) {
      return {
        serviceId: String(serviceId),
        serviceName: cb.dataset.name || ('Dịch vụ #' + serviceId),
        basePrice: Number(cb.dataset.price || 0),
        isCombo: cb.dataset.combo === 'true'
      };
    }
    const opt = [...service.options].find(o => o.value === String(serviceId));
    return {
      serviceId: String(serviceId),
      serviceName: opt?.textContent || ('Dịch vụ #' + serviceId),
      basePrice: Number(opt?.dataset.price || 0),
      isCombo: (stageCatalog[serviceId] || []).length > 1
    };
  }

  function buildStages(draft = [], serviceIds = null) {
    ++comboRequest;
    stages = [];
    comboServiceGroups = [];
    stageRows.replaceChildren();

    const targetIds = (Array.isArray(serviceIds) && serviceIds.length
      ? serviceIds
      : (selectedComboServiceIds.length ? selectedComboServiceIds : (service.value ? [service.value] : [])))
      .map(String);
    selectedComboServiceIds = targetIds;

    const topBarberBox = comboBarber?.closest('div');
    const isMulti = targetIds.length > 1;
    if (topBarberBox) topBarberBox.classList.toggle('hidden', isMulti);

    let globalStageIndex = 0;

    for (const [groupIdx, svcId] of targetIds.entries()) {
      const meta = serviceMeta(svcId);
      const serviceStages = stageCatalog[svcId] || [];
      const eligibleIds = serviceStages.length
        ? (serviceStages[0].barberIds || []).filter(barberId =>
            serviceStages.every(st => (st.barberIds || []).includes(barberId))
          )
        : [];

      const savedBarber = draft.find(item => String(item.serviceId) === svcId && item.barberId != null)?.barberId;
      let groupBarberSelect = comboBarber;
      let groupContainer = stageRows;

      if (isMulti) {
        const groupBox = document.createElement('div');
        groupBox.className = 'rounded-2xl border border-outline-variant bg-white p-4 space-y-3';
        const header = document.createElement('div');
        header.className = 'flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-2 border-b border-outline-variant/50';
        const titleEl = document.createElement('h3');
        titleEl.className = 'font-bold text-sm text-on-surface';
        titleEl.textContent = (meta.isCombo ? 'Gói ' : 'Dịch vụ ') + (groupIdx + 1) + ': ' + meta.serviceName;
        header.append(titleEl);
        groupBox.append(header);

        const barberBox = document.createElement('div');
        barberBox.className = 'rounded-xl border border-muted-gold/60 bg-muted-gold-soft/40 p-3 space-y-1.5';
        const barberLabel = document.createElement('label');
        barberLabel.className = 'block text-xs font-semibold text-on-surface';
        barberLabel.textContent = meta.isCombo ? 'Thợ phụ trách trọn gói Combo' : 'Thợ thực hiện dịch vụ';
        groupBarberSelect = document.createElement('select');
        groupBarberSelect.className = 'mt-1 w-full rounded-xl border-outline-variant bg-white text-sm font-semibold focus:border-matte-black focus:ring-muted-gold';
        groupBarberSelect.add(new Option(
          eligibleIds.length ? 'Để tiệm chọn thợ' : 'Chưa có thợ đủ chuyên môn cho dịch vụ/combo này',
          ''
        ));
        for (const option of (BARBER_OPTIONS || []).filter(b => eligibleIds.includes(b.id))) {
          groupBarberSelect.add(new Option(option.name + (option.level ? ' (' + option.level + ')' : ''), option.id));
        }
        groupBarberSelect.disabled = eligibleIds.length === 0;
        groupBarberSelect.value = savedBarber != null && eligibleIds.includes(Number(savedBarber)) ? String(savedBarber) : '';
        barberLabel.append(groupBarberSelect);
        const barberNoteEl = document.createElement('p');
        barberNoteEl.className = 'text-xs text-on-surface-variant';
        barberNoteEl.textContent = eligibleIds.length
          ? 'Có ' + eligibleIds.length + ' thợ đủ chuyên môn đảm nhiệm ' + (meta.isCombo ? 'trọn gói Combo này.' : 'dịch vụ này.')
          : 'Hiện chưa có thợ nào đủ chuyên môn cho dịch vụ/combo này.';
        barberBox.append(barberLabel, barberNoteEl);
        groupBox.append(barberBox);

        const firstStageIdxForGroup = globalStageIndex;
        groupBarberSelect.addEventListener('change', () => {
          syncComboBarberInputs(svcId);
          for (const item of stages) {
            if (String(item.serviceId) === svcId) {
              item.savedHour = '';
              item.rawSlotsKey = null;
            }
          }
          refreshCombo(0);
        });

        stageRows.append(groupBox);
        groupContainer = groupBox;
      } else {
        comboEligibleBarberIds = eligibleIds;
        if (comboBarber) {
          comboBarber.replaceChildren(new Option(
            eligibleIds.length
              ? 'Để tiệm chọn thợ'
              : 'Chưa có thợ đủ chuyên môn cho trọn gói Combo này',
            ''
          ));
          for (const option of (BARBER_OPTIONS || []).filter(b => eligibleIds.includes(b.id))) {
            comboBarber.add(new Option(option.name + (option.level ? ' (' + option.level + ')' : ''), option.id));
          }
          comboBarber.disabled = eligibleIds.length === 0;
          comboBarber.value = savedBarber != null && eligibleIds.includes(Number(savedBarber))
            ? String(savedBarber)
            : '';
          if (comboBarberNote) {
            comboBarberNote.textContent = eligibleIds.length
              ? 'Có ' + eligibleIds.length + ' thợ đủ chuyên môn đảm nhiệm trọn gói Combo này.'
              : 'Hiện chưa có thợ nào đủ chuyên môn cho toàn bộ công đoạn của gói Combo này.';
          }
        }
      }

      comboServiceGroups.push({
        serviceId: svcId,
        serviceName: meta.serviceName,
        basePrice: meta.basePrice,
        isCombo: meta.isCombo,
        eligibleBarberIds: eligibleIds,
        barberSelect: groupBarberSelect
      });

      for (const [stageIdx, stage] of serviceStages.entries()) {
        const index = globalStageIndex++;
        const saved = draft.find(item => Number(item.serviceStageId) === stage.id);
        const card = document.createElement('fieldset');
        card.className = 'rounded-xl border border-outline-variant bg-surface-low/50 p-4 space-y-3';
        const title = document.createElement('legend');
        title.className = 'px-1 font-bold text-sm';
        const gapNote = stage.minimumGapMinutes > 0 ? ', cách công đoạn trước ít nhất ' + stage.minimumGapMinutes + ' phút' : '';
        title.textContent = 'Công đoạn ' + (stageIdx + 1) + ': ' + stage.name + ', ' + stage.estimatedDurationMinutes + ' phút' + gapNote;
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
        barber.value = groupBarberSelect ? groupBarberSelect.value : '';
        card.append(barber);

        const fields = document.createElement('div');
        fields.className = index === 0 ? 'grid gap-3 sm:grid-cols-2' : 'space-y-2';
        let day;
        let syncedDateHint = null;
        if (index === 0) {
          day = document.createElement('input');
          day.type = 'date';
          day.name = prefix + 'appointmentDate';
          day.min = BOOKING_MIN_DATE;
          day.max = BOOKING_MAX_DATE;
          day.required = true;
          day.value = saved?.appointmentDate || date.value || BOOKING_MIN_DATE;
        } else {
          day = document.createElement('input');
          day.type = 'hidden';
          day.name = prefix + 'appointmentDate';
          day.value = stages[0].day.value;
          card.append(day);
          syncedDateHint = document.createElement('p');
          syncedDateHint.className = 'text-xs text-on-surface-variant';
          syncedDateHint.textContent = 'Thực hiện cùng ngày: ' + displayDate(day.value);
          fields.append(syncedDateHint);
        }
        const hour = document.createElement('select');
        hour.name = prefix + 'startTime';
        hour.required = true;
        hour.add(new Option('Chọn giờ trống', ''));
        const pairs = index === 0
          ? [['Ngày thực hiện (chung cho cả lịch)', day], ['Giờ bắt đầu', hour]]
          : [['Giờ bắt đầu', hour]];
        for (const [label, input] of pairs) {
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
        retry.addEventListener('click', () => {
          stages[index].rawSlotsKey = null;
          refreshCombo(index);
        });
        card.append(fields, status, retry);
        groupContainer.append(card);
        stages.push({
          stage,
          serviceId: svcId,
          serviceName: meta.serviceName,
          eligibleBarberIds: eligibleIds,
          barberSelect: groupBarberSelect,
          barber,
          day,
          syncedDateHint,
          hour,
          status,
          retry,
          rawSlots: null,
          rawSlotsKey: null,
          savedHour: saved?.startTime?.slice(0, 5) || ''
        });
        if (index === 0) {
          day.addEventListener('change', () => {
            for (let k = 1; k < stages.length; k++) {
              stages[k].day.value = day.value;
              if (stages[k].syncedDateHint) {
                stages[k].syncedDateHint.textContent = 'Thực hiện cùng ngày: ' + displayDate(day.value);
              }
              stages[k].savedHour = '';
              stages[k].rawSlotsKey = null;
            }
            stages[0].savedHour = '';
            stages[0].rawSlotsKey = null;
            refreshCombo(0);
          });
        }
        hour.addEventListener('change', () => {
          stages[index].savedHour = hour.value;
          refreshCombo(0, index);
        });
      }
    }
    if (!stages.length) stageRows.textContent = 'Dịch vụ chưa có công đoạn khả dụng.';
  }

  function previousInSameService(currentStages, index) {
    if (index <= 0) return null;
    const prev = currentStages[index - 1];
    return String(prev.serviceId) === String(currentStages[index].serviceId) ? prev : null;
  }

  function candidateAllowed(currentStages, index, candidate) {
    const current = currentStages[index];
    const start = Date.parse(current.day.value + 'T' + candidate + ':00Z');
    const end = start + (current.stage.estimatedDurationMinutes || 30) * 60000;

    // 1. Trong cùng 1 gói/combo: bắt buộc công đoạn sau phải sau công đoạn trước + khoảng chờ minimumGapMinutes
    const prevSame = previousInSameService(currentStages, index);
    if (prevSame) {
      if (!prevSame.hour.value) return false;
      const gapMinutes = current.stage.minimumGapMinutes || 0;
      const prevEnd = Date.parse(prevSame.day.value + 'T' + prevSame.hour.value + ':00Z')
        + ((prevSame.stage.estimatedDurationMinutes || 30) + gapMinutes) * 60000;
      if (start < prevEnd) return false;
    }

    // 2. Giữa các gói/dịch vụ khác nhau: cho phép xếp tự do trước hoặc sau, miễn không trùng (overlap) khung giờ
    for (let k = 0; k < currentStages.length; k++) {
      if (k === index) continue;
      const other = currentStages[k];
      if (String(other.serviceId) === String(current.serviceId)) continue;
      if (!other.hour.value || !other.day.value) continue;
      const otherStart = Date.parse(other.day.value + 'T' + other.hour.value + ':00Z');
      const otherEnd = otherStart + (other.stage.estimatedDurationMinutes || 30) * 60000;
      if (start < otherEnd && otherStart < end) return false;
    }
    return true;
  }

  async function refreshCombo(from, changedIndex = -1) {
    const request = ++comboRequest;
    const currentStages = stages;
    const remembered = currentStages.map(({savedHour}) => savedHour);

    for (let index = from; index < currentStages.length; index++) {
      if (index === changedIndex) continue;
      const item = currentStages[index];
      const prevSame = previousInSameService(currentStages, index);

      if (index > 0 && currentStages[0]) {
        item.day.value = currentStages[0].day.value;
        if (item.syncedDateHint) {
          item.syncedDateHint.textContent = 'Thực hiện cùng ngày: ' + displayDate(item.day.value);
        }
      }

      if (prevSame && !prevSame.hour.value) {
        item.hour.replaceChildren(new Option('Chọn giờ trống', ''));
        item.hour.disabled = true;
        item.savedHour = '';
        item.status.textContent = 'Chọn giờ cho công đoạn trước.';
        item.retry.classList.add('hidden');
        continue;
      }

      if (!item.day.value || (item.day.type === 'date' && !item.day.validity.valid)) {
        item.hour.replaceChildren(new Option('Chọn giờ trống', ''));
        item.hour.disabled = true;
        item.status.textContent = 'Chọn ngày trong khoảng đặt lịch.';
        item.retry.classList.add('hidden');
        continue;
      }

      const itemBarberSelect = item.barberSelect || comboBarber;
      const itemEligible = item.eligibleBarberIds || comboEligibleBarberIds;
      const barberVal = itemBarberSelect ? itemBarberSelect.value : '';
      const candidates = barberVal ? [barberVal] : itemEligible;
      if (!candidates.length) {
        item.hour.replaceChildren(new Option('Chọn giờ trống', ''));
        item.hour.disabled = true;
        item.status.textContent = 'Chưa có thợ đủ chuyên môn cho dịch vụ/combo này.';
        item.retry.classList.add('hidden');
        continue;
      }

      const cacheKey = [comboBranch.value, item.stage.id, barberVal, item.day.value].join('|');
      if (item.rawSlotsKey !== cacheKey || !Array.isArray(item.rawSlots)) {
        item.hour.replaceChildren(new Option('Chọn giờ trống', ''));
        item.hour.disabled = true;
        item.status.textContent = 'Đang tải giờ trống…';
        item.retry.classList.add('hidden');
        try {
          const results = await Promise.all(candidates.map(barberId => json('/api/schedule/availability', {
            branchId: comboBranch.value, stageId: item.stage.id, barberId, date: item.day.value
          })));
          if (request !== comboRequest) return;
          item.rawSlots = [...new Set(results.flatMap(result => result.slots.map(slot => slot.start.slice(11, 16))))].sort();
          item.rawSlotsKey = cacheKey;
        } catch {
          if (request !== comboRequest) return;
          item.rawSlots = null;
          item.rawSlotsKey = null;
          item.status.textContent = 'Chưa tải được giờ trống.';
          item.retry.classList.remove('hidden');
          continue;
        }
      }

      const times = item.rawSlots.filter(candidate => candidateAllowed(currentStages, index, candidate));
      item.hour.replaceChildren(new Option('Chọn giờ trống', ''));
      for (const candidate of times) item.hour.add(new Option(candidate, candidate));
      item.hour.disabled = times.length === 0;
      if (times.includes(remembered[index])) {
        item.hour.value = remembered[index];
        item.savedHour = remembered[index];
      } else {
        item.savedHour = '';
      }
      item.status.textContent = times.length ? '' : 'Không còn giờ phù hợp. Thử chọn thợ hoặc ngày khác.';
      item.retry.classList.add('hidden');
    }
    if (mode === 'combo' && request === comboRequest) updateSummary();
  }

  function validSchedule() {
    return mode === 'single'
      ? Boolean(chosenServices().length && time.value && date.value)
      : stages.length > 0 && stages.every(({hour, day}) => hour.value && !hour.disabled && Boolean(day.value) && (day.type !== 'date' || day.validity.valid));
  }

  function announceError(message) {
    const output = id('booking-step-error');
    output.textContent = message;
    output.scrollIntoView({block: 'nearest'});
  }

  function openCombo(serviceIds, draft = []) {
    const ids = Array.isArray(serviceIds) ? serviceIds.map(String) : [String(serviceIds)];
    comboBranch.value = branch.value;
    if (ids.length) service.value = ids[0];
    buildStages(draft, ids);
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
  service.addEventListener('change', () => { buildStages([], [service.value]); refreshCombo(0); updateSummary(); });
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
      const hasMultiStageCombo = selected.some(
        input => input.dataset.combo === 'true' && (stageCatalog[input.value] || []).length > 1
      );
      if (hasMultiStageCombo) {
        const selectedIds = selected.map(input => String(input.value));
        const sameSelection = selectedIds.length === selectedComboServiceIds.length
          && selectedIds.every((val, idx) => val === selectedComboServiceIds[idx]);
        if (sameSelection && stages.length) showStep(2, 'combo');
        else openCombo(selectedIds);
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
    const savedIds = [...new Set(savedStages.map(item => String(item.serviceId)))];
    for (const savedId of savedIds) {
      const selected = single.querySelector('.svc-checkbox[value="' + savedId + '"]');
      if (selected) selected.checked = true;
    }
    openCombo(savedIds, savedStages).then(() => {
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
