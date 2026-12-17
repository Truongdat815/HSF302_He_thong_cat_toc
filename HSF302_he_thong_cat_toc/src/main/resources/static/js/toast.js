(function () {
  function getContainer() {
    var existing = document.getElementById('bh-toast-container');
    if (existing) return existing;
    var container = document.createElement('div');
    container.id = 'bh-toast-container';
    container.className = 'bh-toast-container';
    container.setAttribute('aria-live', 'polite');
    container.setAttribute('aria-atomic', 'false');
    document.body.appendChild(container);
    return container;
  }

  function showToast(message, type, durationMs) {
    if (!message || !String(message).trim()) return;
    var kind = type === 'error' ? 'error' : 'success';
    var duration = typeof durationMs === 'number' ? durationMs : (kind === 'error' ? 5500 : 4000);
    var container = getContainer();

    var toast = document.createElement('div');
    toast.className = 'bh-toast bh-toast--' + kind;
    toast.setAttribute('role', kind === 'error' ? 'alert' : 'status');
    toast.style.setProperty('--toast-duration', duration + 'ms');

    var iconWrap = document.createElement('span');
    iconWrap.className = 'bh-toast__icon';
    iconWrap.setAttribute('aria-hidden', 'true');
    iconWrap.textContent = kind === 'error' ? '!' : '✓';

    var body = document.createElement('div');
    body.className = 'bh-toast__body';

    var title = document.createElement('p');
    title.className = 'bh-toast__title';
    title.textContent = kind === 'error' ? 'Thông báo lỗi' : 'Thành công';

    var text = document.createElement('p');
    text.className = 'bh-toast__message';
    text.textContent = String(message).trim();

    body.appendChild(title);
    body.appendChild(text);

    var closeBtn = document.createElement('button');
    closeBtn.type = 'button';
    closeBtn.className = 'bh-toast__close';
    closeBtn.setAttribute('aria-label', 'Đóng thông báo');
    closeBtn.textContent = '×';

    var progress = document.createElement('span');
    progress.className = 'bh-toast__progress';

    toast.appendChild(iconWrap);
    toast.appendChild(body);
    toast.appendChild(closeBtn);
    toast.appendChild(progress);
    container.appendChild(toast);

    requestAnimationFrame(function () {
      toast.classList.add('is-visible');
    });

    var remaining = duration;
    var startedAt = Date.now();
    var timerId = null;
    var dismissed = false;

    function dismiss() {
      if (dismissed) return;
      dismissed = true;
      if (timerId) clearTimeout(timerId);
      toast.classList.remove('is-visible');
      toast.classList.add('is-leaving');
      setTimeout(function () {
        if (toast.parentNode) toast.parentNode.removeChild(toast);
      }, 260);
    }

    function startTimer() {
      startedAt = Date.now();
      timerId = setTimeout(dismiss, remaining);
    }

    function pauseTimer() {
      if (timerId) {
        clearTimeout(timerId);
        timerId = null;
      }
      remaining = Math.max(400, remaining - (Date.now() - startedAt));
    }

    closeBtn.addEventListener('click', dismiss);
    toast.addEventListener('mouseenter', pauseTimer);
    toast.addEventListener('mouseleave', startTimer);
    startTimer();
  }

  function isEligibleFlashBanner(el) {
    if (!el || el.hidden || el.hasAttribute('data-no-toast')) return false;
    if (el.hasAttribute('data-error')) return false;
    if (el.closest('form, dialog, .bh-toast-container')) return false;
    var id = (el.id || '').toLowerCase();
    if (id && (id.endsWith('status') || id.endsWith('error') || id.endsWith('warning'))) return false;
    var text = (el.textContent || '').trim();
    if (!text) return false;
    return true;
  }

  function upgradeFlashBanners() {
    var seen = new Set();
    var candidates = [];

    document.querySelectorAll('[data-toast]').forEach(function (el) {
      if (!seen.has(el)) {
        seen.add(el);
        candidates.push({ el: el, type: el.getAttribute('data-toast') });
      }
    });

    var selector = [
      'main > [role="status"]',
      'main > [role="alert"]',
      'main > div > [role="status"]',
      'main > div > [role="alert"]',
      'main > section > [role="status"]',
      'main > section > [role="alert"]'
    ].join(', ');

    document.querySelectorAll(selector).forEach(function (el) {
      if (!seen.has(el) && isEligibleFlashBanner(el)) {
        seen.add(el);
        var role = el.getAttribute('role');
        candidates.push({ el: el, type: role === 'alert' ? 'error' : 'success' });
      }
    });

    candidates.forEach(function (item) {
      var copy = item.el.cloneNode(true);
      copy.querySelectorAll('.material-symbols-outlined').forEach(function (icon) { icon.remove(); });
      var parts = Array.from(copy.querySelectorAll('p'), function (p) { return p.textContent.trim(); }).filter(Boolean);
      var text = (parts.length ? parts.join('. ') : copy.textContent).replace(/\s+/g, ' ').replace(/([.!?])\./g, '$1').trim();
      if (!text) return;
      item.el.style.display = 'none';
      showToast(text, item.type);
    });
  }

  window.showToast = showToast;
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', upgradeFlashBanners);
  } else {
    upgradeFlashBanners();
  }
})();
