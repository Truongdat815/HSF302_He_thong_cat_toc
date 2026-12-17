(function () {
  const ACCOUNTS_KEY = '4m1w_mock_accounts_v1';
  const SESSION_KEY = '4m1w_mock_session_v1';

  const DEFAULT_ACCOUNTS = [
    {
      id: 1,
      role: 'CUSTOMER',
      roleLabel: 'Khách hàng',
      fullName: 'Nguyễn Hoàng Nam',
      phone: '0901234567',
      email: 'nam.nguyen@gmail.com',
      password: '123456',
      homeUrl: '../customer/my-appointments.html'
    },
    {
      id: 2,
      role: 'BARBER',
      roleLabel: 'Thợ cắt tóc',
      fullName: 'Nguyễn Minh Tuấn',
      phone: '0902345678',
      email: 'tuan.barber@4m1w.vn',
      password: '123456',
      homeUrl: '../barber/dashboard.html'
    },
    {
      id: 3,
      role: 'ADMIN',
      roleLabel: 'Quản trị viên',
      fullName: 'Trần Quản Trị',
      phone: '0909999999',
      email: 'admin@4m1w.vn',
      password: '123456',
      homeUrl: '../admin/dashboard.html'
    }
  ];

  function getAccounts() {
    try {
      const raw = localStorage.getItem(ACCOUNTS_KEY);
      if (!raw) {
        localStorage.setItem(ACCOUNTS_KEY, JSON.stringify(DEFAULT_ACCOUNTS));
        return DEFAULT_ACCOUNTS.slice();
      }
      return JSON.parse(raw);
    } catch {
      return DEFAULT_ACCOUNTS.slice();
    }
  }

  function saveAccounts(list) {
    try {
      localStorage.setItem(ACCOUNTS_KEY, JSON.stringify(list));
    } catch {}
  }

  function getSession() {
    try {
      const raw = localStorage.getItem(SESSION_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  function setSession(user) {
    try {
      if (user) localStorage.setItem(SESSION_KEY, JSON.stringify(user));
      else localStorage.removeItem(SESSION_KEY);
    } catch {}
  }

  function login(phone, password) {
    const cleanPhone = String(phone || '').replace(/\s+/g, '');
    const accounts = getAccounts();
    const found = accounts.find((a) => a.phone === cleanPhone && a.password === password);
    if (!found) return null;
    setSession(found);
    return found;
  }

  function register({ fullName, phone, email, password }) {
    const cleanPhone = String(phone || '').replace(/\s+/g, '');
    const accounts = getAccounts();
    if (accounts.some((a) => a.phone === cleanPhone)) {
      return { ok: false, message: 'Số điện thoại này đã được đăng ký.' };
    }
    const newUser = {
      id: Date.now(),
      role: 'CUSTOMER',
      roleLabel: 'Khách hàng',
      fullName: fullName.trim(),
      phone: cleanPhone,
      email: (email || '').trim() || (cleanPhone + '@4m1w.vn'),
      password,
      homeUrl: '../customer/my-appointments.html'
    };
    accounts.push(newUser);
    saveAccounts(accounts);
    setSession(newUser);
    return { ok: true, user: newUser };
  }

  function logout() {
    setSession(null);
    window.location.href = '../auth/login.html';
  }

  window.BarberMockAuth = {
    DEFAULT_ACCOUNTS,
    getAccounts,
    getSession,
    setSession,
    login,
    register,
    logout
  };

  // Inject compact floating demo bar (collapsible, non-intrusive)
  function mountDemoPill() {
    if (document.getElementById('barberhub-demo-pill')) return;
    const user = getSession();
    const wrap = document.createElement('div');
    wrap.id = 'barberhub-demo-pill';
    wrap.style.cssText = 'position:fixed;right:14px;bottom:14px;z-index:9999;font-family:var(--bh-font-body,system-ui,sans-serif);';

    wrap.innerHTML = `
      <div id="demo-pill-menu" style="display:none;margin-bottom:8px;width:240px;background:#1C1C1E;color:#FFF8F2;border:1px solid rgba(201,162,39,.45);border-radius:12px;padding:10px;box-shadow:0 12px 28px rgba(0,0,0,.35);font-size:12px;">
        <div style="display:flex;justify-content:space-between;align-items:center;border-bottom:1px solid rgba(255,255,255,.12);padding-bottom:6px;margin-bottom:8px;">
          <span style="color:#C9A227;font-weight:700;">4M1W Demo Switcher</span>
          <a href="../index.html" style="color:#FFF8F2;text-decoration:underline;font-size:11px;">Hub (32)</a>
        </div>
        <div style="margin-bottom:8px;padding:6px 8px;background:rgba(255,255,255,.06);border-radius:8px;">
          <div style="font-size:10px;color:rgba(255,255,255,.6);">Đang đăng nhập:</div>
          <div style="font-weight:600;color:#FFEFCE;">${user ? user.fullName + ' (' + user.roleLabel + ')' : 'Khách (chưa đăng nhập)'}</div>
        </div>
        <div style="display:grid;gap:4px;">
          <a href="../customer/home.html" style="padding:6px 8px;border-radius:8px;color:#FFF8F2;text-decoration:none;background:rgba(255,255,255,.05);">Trang chủ Customer</a>
          <a href="../customer/booking.html" style="padding:6px 8px;border-radius:8px;color:#1C1C1E;font-weight:600;text-decoration:none;background:#C9A227;">Đặt lịch (Booking)</a>
          <a href="../barber/dashboard.html" style="padding:6px 8px;border-radius:8px;color:#FFF8F2;text-decoration:none;background:rgba(255,255,255,.05);">Barber Dashboard</a>
          <a href="../admin/dashboard.html" style="padding:6px 8px;border-radius:8px;color:#FFF8F2;text-decoration:none;background:rgba(255,255,255,.05);">Admin Dashboard</a>
          <a href="../auth/login.html" style="padding:6px 8px;border-radius:8px;color:#FFF8F2;text-decoration:none;background:rgba(255,255,255,.05);">Đăng nhập / Đăng ký</a>
          ${user ? '<button id="demo-pill-logout" type="button" style="margin-top:4px;padding:6px 8px;border-radius:8px;border:none;background:#7A1F1F;color:#fff;font-weight:600;cursor:pointer;text-align:left;">Đăng xuất</button>' : ''}
        </div>
      </div>
      <button id="demo-pill-toggle" type="button" style="display:inline-flex;align-items:center;gap:6px;background:#1C1C1E;color:#FFEFCE;border:1px solid #C9A227;border-radius:9999px;padding:7px 12px;font-size:12px;font-weight:600;cursor:pointer;box-shadow:0 6px 18px rgba(0,0,0,.25);">
        <span style="width:8px;height:8px;border-radius:9999px;background:#C9A227;display:inline-block;"></span>
        <span>${user ? user.role : 'DEMO'} • Menu</span>
      </button>
    `;

    document.body.appendChild(wrap);
    const btn = document.getElementById('demo-pill-toggle');
    const menu = document.getElementById('demo-pill-menu');
    btn.addEventListener('click', () => {
      menu.style.display = menu.style.display === 'none' ? 'block' : 'none';
    });
    const logoutBtn = document.getElementById('demo-pill-logout');
    if (logoutBtn) logoutBtn.addEventListener('click', logout);
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', mountDemoPill);
  } else {
    mountDemoPill();
  }
})();
