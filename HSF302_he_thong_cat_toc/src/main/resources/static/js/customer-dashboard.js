// Biểu đồ "Chi tiêu 6 tháng qua": đọc lịch đã hoàn thành từ trang Lịch hẹn của chính khách rồi cộng theo tháng.
(() => {
  const section = document.getElementById('visit-chart');
  if (!section) return;
  const MONTHS = 6;
  const money = value => Number(value).toLocaleString('vi-VN', {maximumFractionDigits: 0}) + ' VNĐ';
  const short = value => value >= 1e6
    ? (value / 1e6).toLocaleString('vi-VN', {maximumFractionDigits: 1}) + ' tr'
    : Math.round(value / 1e3) + 'k';

  fetch(section.dataset.source)
    .then(response => response.ok ? response.text() : Promise.reject(new Error(response.status)))
    .then(html => {
      const [year, month] = section.dataset.today.split('-').map(Number);
      const months = Array.from({length: MONTHS}, (_, index) => {
        const date = new Date(year, month - MONTHS + index, 1);
        return {key: date.getFullYear() + '-' + String(date.getMonth() + 1).padStart(2, '0'), label: 'Tháng ' + (date.getMonth() + 1), total: 0, visits: 0};
      });
      new DOMParser().parseFromString(html, 'text/html').querySelectorAll('[data-visit-starts]').forEach(item => {
        const slot = months.find(entry => item.dataset.visitStarts.startsWith(entry.key));
        if (!slot) return;
        slot.visits += 1;
        slot.total += Number(item.dataset.visitTotal) || 0;
      });
      draw(months);
    })
    .catch(() => section.remove());

  function draw(months) {
    const visits = months.reduce((sum, entry) => sum + entry.visits, 0);
    if (!visits) { section.remove(); return; }
    const total = months.reduce((sum, entry) => sum + entry.total, 0);
    const top = Math.max(...months.map(entry => entry.total)) || 1;
    section.querySelector('[data-chart-summary]').textContent =
      'Bạn ghé tiệm ' + visits + ' lần, chi tổng cộng ' + money(total) + '.';
    const bars = section.querySelector('[data-chart-bars]');
    const table = section.querySelector('[data-chart-table]');
    months.forEach(entry => {
      const column = document.createElement('div');
      column.className = 'visit-col' + (entry.total && entry.total === top ? ' is-top' : '');
      column.style.setProperty('--share', entry.total / top);
      const value = document.createElement('span');
      value.className = 'visit-value';
      value.textContent = entry.visits ? short(entry.total) : '';
      const bar = document.createElement('span');
      bar.className = 'visit-bar';
      const label = document.createElement('span');
      label.className = 'visit-label';
      label.textContent = entry.label;
      const tip = document.createElement('span');
      tip.className = 'visit-tip';
      tip.textContent = entry.visits ? entry.visits + ' lần, ' + money(entry.total) : 'Không ghé tiệm';
      column.append(tip, value, bar, label);
      bars.append(column);
      const row = table.insertRow();
      row.insertCell().textContent = entry.label;
      row.insertCell().textContent = entry.visits + ' lần';
      row.insertCell().textContent = money(entry.total);
    });
    section.hidden = false;
  }
})();
