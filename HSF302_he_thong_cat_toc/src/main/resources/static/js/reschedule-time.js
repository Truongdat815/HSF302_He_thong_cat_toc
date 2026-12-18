function eligibleRescheduleBarbers(catalog, source) {
  const stages = catalog.stages.filter(stage => source.isCombo === 'true'
    ? stage.serviceId === Number(source.serviceId)
    : stage.id === Number(source.stageId));
  return catalog.barbers.filter(barber => barber.branchId === Number(source.branchId)
    && stages.length > 0 && stages.every(stage => stage.barberIds.includes(barber.id)));
}

function createRescheduleTimePicker(form) {
  const date = form.elements.newDate;
  const time = form.elements.newStartTime;
  const status = form.querySelector('[data-slot-status]');
  const options = form.querySelector('[data-slot-options]');
  const selectedLabel = form.querySelector('[data-slot-selected]');
  const submitBtn = form.querySelector('button[type="submit"]');
  let request;

  function syncSubmitState() {
    if (selectedLabel) {
      selectedLabel.textContent = time.value ? 'Đã chọn: ' + time.value : '';
    }
    if (submitBtn && submitBtn.dataset.externalDisabled !== 'true') {
      submitBtn.disabled = !time.value;
    }
  }

  function reset() {
    request?.abort();
    options.replaceChildren();
    time.value = '';
    status.textContent = 'Chọn thợ và ngày để xem các khung giờ trống hợp lệ.';
    syncSubmitState();
  }

  function markSelection() {
    options.querySelectorAll('button').forEach(button => {
      const active = button.dataset.time === time.value;
      button.setAttribute('aria-pressed', String(active));
      button.classList.toggle('ui-primary', active);
    });
    syncSubmitState();
  }

  async function update(source, barbers, useBackup = false) {
    reset();
    if (!date.value || !source?.scheduleId) return;
    const endpoint = form.dataset.slotEndpoint || '/booking/fragments/reassignment-slots';
    const controller = new AbortController();
    request = controller;
    status.textContent = 'Đang kiểm tra khung giờ trống khả dụng…';
    try {
      const query = new URLSearchParams({
        appointmentScheduleId: source.scheduleId,
        date: date.value,
        dutySubstitution: String(Boolean(useBackup))
      });
      if (barbers && barbers.length === 1 && barbers[0]) {
        query.set('barberId', String(barbers[0]));
      }
      const response = await fetch(endpoint + '?' + query, {signal: controller.signal});
      if (!response.ok) {
        throw new Error('LOAD_FAILED');
      }
      const html = await response.text();
      if (controller.signal.aborted) return;
      const box = document.createElement('div');
      box.innerHTML = html;
      const errEl = box.querySelector('[data-slot-error]');
      if (errEl) {
        status.textContent = errEl.textContent.trim();
        syncSubmitState();
        return;
      }
      const buttons = [...box.querySelectorAll('button[data-time]')];
      status.textContent = buttons.length
        ? 'Chọn một khung giờ trống bên dưới (' + buttons.length + ' khung giờ hợp lệ):'
        : 'Không còn khung giờ trống hợp lệ cho lựa chọn này. Hãy thử chọn ngày hoặc thợ khác.';
      for (const button of buttons) {
        button.setAttribute('aria-pressed', 'false');
        button.addEventListener('click', () => {
          time.value = button.dataset.time;
          markSelection();
        });
        options.append(button);
      }
      syncSubmitState();
    } catch (err) {
      if (controller.signal.aborted) return;
      status.textContent = (err && err.message && err.message !== 'LOAD_FAILED')
        ? err.message
        : 'Chưa tải được khung giờ trống. Vui lòng chọn lại ngày để thử lại.';
      syncSubmitState();
    }
  }

  form.addEventListener('submit', (event) => {
    if (!time.value) {
      event.preventDefault();
      status.textContent = 'Vui lòng bấm chọn một khung giờ trống hợp lệ trước khi gửi.';
    }
  });

  return {reset, update, syncSubmitState};
}
