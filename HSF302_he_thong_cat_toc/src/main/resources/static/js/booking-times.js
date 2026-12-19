// Only accept the expected Thymeleaf fragment (a login redirect is not a slot list).
async function bookingFragment(url, selector, signal) {
  const response = await fetch(url, {signal, headers: {Accept: 'text/html'}});
  const page = new DOMParser().parseFromString(await response.text(), 'text/html');
  const fragment = page.querySelector(selector);
  if (!response.ok || response.redirected || !fragment) {
    throw new Error(page.querySelector('[data-mvc-error]')?.textContent || 'Không tải được dữ liệu. Hãy tải lại trang.');
  }
  return fragment;
}

async function bookingTimes(url, params, signal) {
  const view = await bookingFragment(url + '?' + new URLSearchParams(params), '[data-time-options]', signal);
  return [...view.querySelectorAll('button[data-time]')];
}
