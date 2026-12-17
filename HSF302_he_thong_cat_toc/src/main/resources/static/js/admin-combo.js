const comboForm = document.getElementById('combo-form');

if (comboForm) {
    const branch = comboForm.elements.branchId;
    const price = comboForm.elements.basePrice;
    const savedBranch = comboForm.dataset.savedBranch;
    const refreshStages = comboForm.elements.refreshStages;
    const refreshPanel = document.getElementById('combo-refresh-panel');
    const choices = Array.from(comboForm.querySelectorAll('[data-combo-branch]'));
    const checks = choices.map(choice => choice.querySelector('input[type="checkbox"]'));
    const empty = document.getElementById('combo-no-services');
    const selectionError = document.getElementById('combo-selection-error');
    const totals = document.getElementById('combo-totals');
    const savingsRow = document.getElementById('combo-savings-row');
    const priceError = document.getElementById('combo-price-error');
    const serverPriceError = document.getElementById('combo-price-server-error');
    const priceWarning = document.getElementById('combo-price-warning');
    const currency = new Intl.NumberFormat('vi-VN');
    const amountPattern = /^\d{1,12}$/; // Giá combo chỉ nhận số nguyên VNĐ

    function toCents(amount) {
        const [whole, fraction = ''] = amount.split('.');
        return BigInt(whole || '0') * 100n + BigInt(fraction.padEnd(2, '0'));
    }

    // Tiền hiển thị không có phần lẻ: làm tròn đến đồng (từ 50 xu trở lên làm tròn lên).
    function formatMoney(cents) {
        const sign = cents < 0n ? -1n : 1n;
        const abs = cents * sign;
        const rounded = (abs / 100n + (abs % 100n >= 50n ? 1n : 0n)) * sign;
        return currency.format(rounded) + ' VNĐ';
    }

    function validatePrice() {
        const invalid = price.validity.badInput || (price.value !== '' && !amountPattern.test(price.value));
        const hasServerError = serverPriceError && !serverPriceError.hidden;
        price.setAttribute('aria-invalid', String(invalid || Boolean(hasServerError)));
        priceError.textContent = invalid ? 'Nhập giá là số nguyên VNĐ, không âm, không có số lẻ (tối đa 12 chữ số).' : '';
        priceError.hidden = !invalid || Boolean(hasServerError);
        return !invalid && !hasServerError && price.value !== '';
    }

    function selectedServices() {
        return checks.filter(input => input.checked && !input.disabled);
    }

    function updateTotals() {
        const selected = selectedServices();
        const hasPrice = validatePrice();
        const savedSelection = branch.value === savedBranch &&
            selected.length === Number(comboForm.dataset.savedCount) &&
            selected.every(input => Number(input.dataset.savedOrder) >= 0);
        if (refreshPanel) {
            refreshPanel.hidden = !savedSelection;
            refreshStages.disabled = !savedSelection;
        }
        totals.hidden = selected.length < 2;
        savingsRow.hidden = true;
        priceWarning.hidden = true;
        if (totals.hidden) return;

        const useSavedStages = savedSelection && !refreshStages?.checked;
        if (savedSelection) {
            selected.sort((left, right) => Number(left.dataset.savedOrder) - Number(right.dataset.savedOrder));
        }
        let minutes = 0;
        let gaps = 0;
        let regular = 0n;
        selected.forEach((input, index) => {
            minutes += Number(input.dataset.minutes);
            gaps += Number(input.dataset.gaps) + (index === 0 ? 0 : Number(input.dataset.firstGap));
            regular += toCents(input.dataset.price);
        });
        const workDuration = useSavedStages ? Number(comboForm.dataset.savedDuration) : minutes;
        const slotDuration = useSavedStages ? Number(comboForm.dataset.savedSlotDuration) : minutes + gaps;
        document.getElementById('combo-duration').textContent = workDuration + ' phút';
        document.getElementById('combo-slot-duration').textContent = slotDuration + ' phút';
        document.getElementById('combo-timing-source').textContent = useSavedStages ? '(đang áp dụng)' : '(dự kiến)';
        document.getElementById('combo-regular-price').textContent = regular > 0n ? formatMoney(regular) : 'Miễn phí';

        if (hasPrice) {
            const savings = regular - toCents(price.value);
            document.getElementById('combo-savings').textContent = savings > 0n
                ? formatMoney(savings) : 'Không giảm giá';
            savingsRow.hidden = false;
            priceWarning.hidden = savings >= 0n;
        }
    }

    function filterChoices() {
        let visible = 0;
        choices.forEach((choice, index) => {
            const sameBranch = choice.dataset.comboBranch === branch.value;
            choice.style.display = sameBranch ? '' : 'none';
            checks[index].disabled = !sameBranch;
            if (sameBranch) visible++;
        });
        empty.hidden = visible > 0;
        empty.textContent = branch.value ? 'Chi nhánh này chưa có dịch vụ lẻ phù hợp.' : 'Chọn chi nhánh để xem dịch vụ lẻ.';
        selectionError.hidden = true;
        updateTotals();
    }

    branch.addEventListener('change', filterChoices);
    price.addEventListener('input', () => {
        if (serverPriceError) serverPriceError.hidden = true;
        updateTotals();
    });
    price.addEventListener('invalid', updateTotals);
    refreshStages?.addEventListener('change', updateTotals);
    for (const input of checks) {
        input.addEventListener('change', () => {
            selectionError.hidden = true;
            updateTotals();
        });
    }
    comboForm.addEventListener('submit', event => {
        if (!validatePrice()) {
            event.preventDefault();
            price.focus();
            return;
        }
        const count = selectedServices().length;
        const keepLegacyStages = comboForm.dataset.legacy === 'true' && branch.value === savedBranch && count === 0;
        if (count < 2 && !keepLegacyStages) {
            event.preventDefault();
            selectionError.hidden = false;
            checks.find(input => !input.disabled)?.focus();
        }
    });
    filterChoices();
}
