(() => {
  const form = document.querySelector('[data-payout-form]');
  if (!form) return;
  const input = form.elements.amount;
  const feedback = document.getElementById('payout-feedback');
  const format = new Intl.NumberFormat('vi-VN');

  // Keep the submitted amount in whole đồng, even above Number.MAX_SAFE_INTEGER.
  const amount = document.createElement('input');
  amount.type = 'hidden';
  amount.name = input.name;
  input.removeAttribute('name');
  input.type = 'text';
  form.append(amount);

  function showError(error) {
    input.setCustomValidity(error);
    input.setAttribute('aria-invalid', String(Boolean(error)));
    feedback.textContent = error;
    feedback.hidden = !error;
  }

  function updateAmount() {
    const value = input.value;
    const digits = value.replaceAll('.', '');
    let error = '';
    if (value && !/^\d{1,18}$/.test(digits)) {
      error = 'Nhập số tiền nguyên dương, tối đa 18 chữ số.';
    } else if (digits) {
      const number = BigInt(digits);
      const remaining = value.slice(input.selectionStart).replaceAll('.', '').length;
      input.value = format.format(number);
      let caret = input.value.length;
      for (let i = 0; i < remaining && caret > 0; ) {
        if (input.value[--caret] !== '.') i++;
      }
      input.setSelectionRange(caret, caret);
      if (number === 0n) error = 'Số tiền chi phải lớn hơn 0.';
      else if (number > BigInt(input.max)) {
        error = 'Chỉ có thể chi tối đa ' + format.format(BigInt(input.max)) + ' VNĐ.';
      }
    }
    amount.value = error ? '' : digits;
    showError(error);
  }

  input.addEventListener('beforeinput', event => {
    if (event.inputType === 'insertText' && event.data === '.') {
      event.preventDefault();
      showError('Chỉ nhập chữ số. Dấu phân cách sẽ được thêm tự động.');
    }
  });
  input.addEventListener('paste', event => {
    const text = event.clipboardData.getData('text');
    if (!/^(?:\d+|\d{1,3}(?:\.\d{3})+)$/.test(text)) {
      event.preventDefault();
      showError('Dán số tiền dạng 227280 hoặc 227.280.');
    }
  });
  input.addEventListener('input', updateAmount);
  updateAmount();

  const dialog = form.closest('dialog');
  if (!dialog) return;
  document.querySelectorAll('[data-payout]').forEach(button => {
    button.addEventListener('click', () => {
      form.reset();
      const { barberId, barberName, amount: maximum } = button.dataset;
      form.elements.barberId.value = barberId;
      input.max = maximum;
      input.value = maximum;
      updateAmount();
      document.getElementById('payout-confirm-amount').textContent =
        barberName + ' · Tối đa ' + input.value + ' VNĐ';
      dialog.showModal();
      input.select();
    });
  });
  document.getElementById('payout-close').addEventListener('click', () => dialog.close());
})();
