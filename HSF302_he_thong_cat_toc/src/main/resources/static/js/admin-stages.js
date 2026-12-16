(() => {
  const direct = document.querySelector('.stage-dialog[data-current="true"]');

  document.querySelectorAll('.stage-dialog').forEach(dialog => {
    const trigger = document.querySelector(`[aria-controls="${dialog.id}"]`);
    let dirty = false;
    let busy = false;

    function canDiscard() {
      return !dirty || window.confirm('Bỏ các thay đổi chưa lưu của công đoạn này?');
    }

    function preview() {
      dialog.querySelectorAll('.stage-actions, .stage-editor, [data-feedback]').forEach(el => el.remove());
      dialog.querySelector('footer').hidden = false;
      dialog.querySelector('[data-request-error]').hidden = true;
      dialog.scrollTop = 0;
      dirty = false;
    }

    function focusContent() {
      const error = dialog.querySelector('[role="alert"]:not([hidden])');
      if (error) {
        error.tabIndex = -1;
        error.focus();
      } else if (dialog.querySelector('.stage-fields[data-editing="true"]')) {
        dialog.querySelector('.stage-fields input[name="name"]').focus();
      } else {
        dialog.querySelector('[data-close]').focus();
        dialog.scrollTop = 0;
      }
    }

    function selectStage(button) {
      if (!canDiscard()) return;
      const form = dialog.querySelector('.stage-fields');
      const stage = button?.dataset;
      form.action = stage?.action ?? form.dataset.create;
      form.dataset.editing = String(!!stage);
      dialog.querySelector('.stage-editor h3').textContent = stage ? 'Sửa công đoạn' : 'Thêm công đoạn';
      dialog.querySelector('[data-stage-new]').hidden = !stage;
      dialog.querySelectorAll('[data-stage-edit]').forEach(item => {
        item.setAttribute('aria-pressed', String(item === button));
      });
      dialog.querySelectorAll('[data-feedback], .stage-fields [role="alert"]').forEach(el => el.remove());
      dialog.querySelector('[data-request-error]').hidden = true;
      for (const key of ['name', 'description', 'sequenceOrder', 'estimatedDurationMinutes', 'commissionBaseAmount']) {
        form.elements.namedItem(key).value = stage?.[key] ?? '';
      }
      form.elements.minimumGapMinutes.value = stage?.minimumGapMinutes ?? '0';
      form.elements.required.checked = !stage || stage.required === 'true';
      dirty = false;
      form.elements.namedItem('name').focus();
    }

    async function refresh(url, form) {
      if (busy) return;
      busy = true;
      dialog.setAttribute('aria-busy', 'true');
      const data = form ? new URLSearchParams(new FormData(form)) : undefined;
      const controls = dialog.querySelectorAll('button, input');
      controls.forEach(el => el.disabled = true);
      try {
        const response = await fetch(url, {
          method: form ? 'POST' : 'GET',
          body: data,
          headers: { 'X-Stage-Dialog': 'true' }
        });
        const doc = new DOMParser().parseFromString(await response.text(), 'text/html');
        const updated = doc.getElementById(dialog.id);
        if (!response.ok || !updated || response.redirected) {
          throw new Error('Unexpected stage response');
        }
        dialog.replaceChildren(...updated.childNodes);
        const duration = document.getElementById('duration-' + dialog.dataset.serviceId);
        duration.textContent = updated.dataset.minutes + ' phút';
        if (dialog.dataset.combo === 'true') {
          const summary = document.getElementById('summary-' + dialog.dataset.serviceId);
          if (summary) {
            const names = Array.from(dialog.querySelectorAll('.stage-list strong'), el => el.textContent);
            summary.textContent = names.join(' + ') || '–';
          }
        }
        dirty = !!dialog.querySelector('.stage-fields [role="alert"]');
      } catch {
        const error = dialog.querySelector('[data-request-error]');
        error.textContent = 'Không thể cập nhật danh sách. Hãy kiểm tra kết nối, phiên đăng nhập và chi nhánh đang chọn.';
        error.hidden = false;
      } finally {
        controls.forEach(el => el.disabled = false);
        busy = false;
        dialog.removeAttribute('aria-busy');
        focusContent();
      }
    }

    trigger.addEventListener('click', event => {
      if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
      event.preventDefault();
      dialog.showModal();
    });
    dialog.addEventListener('input', event => {
      if (event.target.closest('.stage-fields')) dirty = true;
    });
    dialog.addEventListener('click', event => {
      const button = event.target.closest('button, a');
      if (!button || busy) return;
      if (button.matches('[data-open-editor="true"]')) {
        event.preventDefault();
        refresh(button.href);
      } else if (button.matches('[data-stage-edit]')) {
        selectStage(button);
      } else if (button.matches('[data-stage-new]')) {
        selectStage(null);
      } else if (button.matches('[data-stage-cancel]') && canDiscard()) {
        preview();
        dialog.querySelector('[data-open-editor]').focus();
      } else if (button.matches('[data-close]') && canDiscard()) {
        dialog.close();
      }
    });
    dialog.addEventListener('submit', event => {
      event.preventDefault();
      const form = event.target;
      if (form.closest('.stage-actions') && (!canDiscard() || !window.confirm('Xóa công đoạn này?'))) return;
      refresh(form.action, form);
    });
    dialog.addEventListener('cancel', event => {
      if (busy || !canDiscard()) event.preventDefault();
    });
    dialog.addEventListener('close', () => {
      preview();
      if (dialog === direct) {
        const url = new URL(document.querySelector('.catalog-branch').action);
        url.searchParams.set('branchId', document.getElementById('catalog-branch').value);
        url.searchParams.set('tab', dialog.dataset.combo === 'true' ? 'combos' : 'single');
        history.replaceState(null, '', url);
        trigger.focus();
      }
    });
    if (dialog === direct) {
      dialog.showModal();
      dirty = !!dialog.querySelector('.stage-fields [role="alert"]');
      focusContent();
    }
  });
})();
