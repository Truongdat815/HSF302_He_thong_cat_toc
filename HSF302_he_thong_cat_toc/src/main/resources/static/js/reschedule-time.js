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
  let request;

  function reset() {
    request?.abort();
    options.replaceChildren();
    time.value = '';
    status.textContent = 'Chọn ngày để xem giờ gợi ý.';
  }

  function markSelection() {
    options.querySelectorAll('button').forEach(button => {
      button.setAttribute('aria-pressed', String(button.dataset.time === time.value));
    });
  }

  async function update(source, barbers, useBackup = false) {
    reset();
    if (!date.value) return;
    if (source.isCombo === 'true' || useBackup) {
      status.textContent = 'Nhập giờ dự kiến. Hệ thống sẽ kiểm tra khi gửi.';
      return;
    }
    if (!source.stageId || !barbers.length) {
      status.textContent = 'Chưa có thợ phù hợp để tra giờ trống.';
      return;
    }
    const controller = new AbortController();
    request = controller;
    status.textContent = 'Đang tải giờ trống…';
    const results = await Promise.allSettled([...new Set(barbers)].map(async barberId => {
      const query = new URLSearchParams({
        branchId: source.branchId, barberId, stageId: source.stageId, date: date.value
      });
      const response = await fetch(form.dataset.slotEndpoint + '?' + query, {signal: controller.signal});
      if (!response.ok) throw new Error();
      return response.json();
    }));
    if (controller.signal.aborted) return;
    const returned = results.filter(result => result.status === 'fulfilled');
    const times = [...new Set(returned.flatMap(result => result.value.slots.map(slot => slot.start.slice(11, 16))))].sort();
    status.textContent = times.length ? 'Chọn một giờ trống hoặc nhập giờ khác để hệ thống kiểm tra.'
      : returned.length ? 'Chưa thấy giờ trống. Thử ngày hoặc thợ khác.'
      : 'Chưa tải được giờ trống. Chọn lại ngày để thử lại hoặc nhập giờ dự kiến.';
    for (const value of times) {
      const button = document.createElement('button');
      button.type = 'button';
      button.className = 'ui-button';
      button.dataset.time = value;
      button.textContent = value;
      button.setAttribute('aria-pressed', 'false');
      button.addEventListener('click', () => {
        time.value = value;
        markSelection();
      });
      options.append(button);
    }
  }

  time.addEventListener('input', markSelection);
  return {reset, update};
}
