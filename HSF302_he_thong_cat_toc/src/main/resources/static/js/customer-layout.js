(function () {
  function mountCustomerLayout(activeKey) {
    const headerHost = document.getElementById('customer-navbar');
    const footerHost = document.getElementById('customer-footer');
    const user = window.BarberMockAuth ? window.BarberMockAuth.getSession() : null;

    const navItems = [
      { key: 'home', label: 'Trang chủ', href: 'home.html' },
      { key: 'services', label: 'Dịch vụ', href: 'services.html' },
      { key: 'barbers', label: 'Thợ cắt tóc', href: 'barbers.html' },
      { key: 'appointments', label: 'Lịch hẹn của tôi', href: 'my-appointments.html' }
    ];

    if (headerHost) {
      const linksHtml = navItems.map((item) => {
        const isActive = item.key === activeKey;
        return `<a href="${item.href}" class="relative py-2 text-sm font-semibold transition ${isActive ? 'text-muted-gold' : 'text-white/80 hover:text-white'}">
          ${item.label}
          ${isActive ? '<span class="absolute left-0 right-0 -bottom-0.5 h-0.5 bg-muted-gold rounded-full"></span>' : ''}
        </a>`;
      }).join('');

      const authArea = user
        ? `<div class="relative" id="user-menu-wrap">
            <button type="button" id="user-menu-btn" class="inline-flex items-center gap-2.5 pl-2 pr-3 py-1.5 rounded-xl bg-white/10 hover:bg-white/15 border border-white/15 text-white transition">
              <span class="w-7 h-7 rounded-lg bg-muted-gold text-matte-black font-bold text-xs flex items-center justify-center">${user.fullName.split(' ').slice(-1)[0][0]}</span>
              <span class="hidden sm:inline text-xs font-semibold max-w-[120px] truncate">${user.fullName}</span>
              <span class="material-symbols-outlined text-[16px] text-white/70">expand_more</span>
            </button>
            <div id="user-menu-dropdown" class="hidden absolute right-0 mt-2 w-56 rounded-xl bg-white text-on-surface border border-outline-variant shadow-xl py-1.5 z-50">
              <div class="px-3.5 py-2 border-b border-outline-variant/50">
                <p class="text-xs font-bold text-on-surface truncate">${user.fullName}</p>
                <p class="text-[11px] text-on-surface-variant">${user.roleLabel} • ${user.phone}</p>
              </div>
              <a href="my-appointments.html" class="flex items-center gap-2.5 px-3.5 py-2 text-sm hover:bg-surface-low transition">
                <span class="material-symbols-outlined text-[18px] text-on-surface-variant">calendar_month</span> Lịch hẹn của tôi
              </a>
              <a href="profile.html" class="flex items-center gap-2.5 px-3.5 py-2 text-sm hover:bg-surface-low transition">
                <span class="material-symbols-outlined text-[18px] text-on-surface-variant">person</span> Hồ sơ cá nhân
              </a>
              ${user.role === 'BARBER' ? '<a href="../barber/dashboard.html" class="flex items-center gap-2.5 px-3.5 py-2 text-sm hover:bg-surface-low transition"><span class="material-symbols-outlined text-[18px] text-muted-gold">content_cut</span> Barber Portal</a>' : ''}
              ${user.role === 'ADMIN' ? '<a href="../admin/dashboard.html" class="flex items-center gap-2.5 px-3.5 py-2 text-sm hover:bg-surface-low transition"><span class="material-symbols-outlined text-[18px] text-deep-red">admin_panel_settings</span> Admin Portal</a>' : ''}
              <button type="button" id="nav-logout-btn" class="w-full text-left flex items-center gap-2.5 px-3.5 py-2 text-sm text-deep-red font-semibold hover:bg-deep-red-soft transition border-t border-outline-variant/50 mt-1">
                <span class="material-symbols-outlined text-[18px]">logout</span> Đăng xuất
              </button>
            </div>
          </div>`
        : `<a href="../auth/login.html" class="px-4 py-2 rounded-xl border border-white/25 text-white text-sm font-semibold hover:bg-white/10 transition">Đăng nhập</a>`;

      headerHost.innerHTML = `
        <header class="sticky top-0 z-40 bg-matte-black/95 backdrop-blur border-b border-white/10">
          <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-18 py-3 flex items-center justify-between gap-4">
            <a href="home.html" class="flex items-center shrink-0">
              <img src="../../static/img/logo-4m1w.svg" alt="4M1W Barbershop" class="h-10 w-auto">
            </a>
            <nav class="hidden md:flex items-center gap-8" aria-label="Điều hướng chính">
              ${linksHtml}
            </nav>
            <div class="flex items-center gap-2.5">
              ${authArea}
              <a href="booking.html" class="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-muted-gold text-matte-black text-sm font-bold hover:brightness-105 transition shadow-sm">
                <span class="material-symbols-outlined text-[18px]">calendar_add_on</span>
                <span>Đặt lịch</span>
              </a>
              <button type="button" id="mobile-nav-btn" class="md:hidden p-2 rounded-lg text-white hover:bg-white/10" aria-label="Mở menu">
                <span class="material-symbols-outlined">menu</span>
              </button>
            </div>
          </div>
          <div id="mobile-nav-panel" class="hidden md:hidden border-t border-white/10 bg-matte-black px-4 py-3 space-y-1">
            ${navItems.map((i) => `<a href="${i.href}" class="block px-3 py-2.5 rounded-lg text-sm font-semibold ${i.key === activeKey ? 'bg-white/10 text-muted-gold' : 'text-white/85 hover:bg-white/5'}">${i.label}</a>`).join('')}
          </div>
        </header>
      `;

      const mobileBtn = document.getElementById('mobile-nav-btn');
      const mobilePanel = document.getElementById('mobile-nav-panel');
      if (mobileBtn && mobilePanel) {
        mobileBtn.addEventListener('click', () => mobilePanel.classList.toggle('hidden'));
      }
      const userBtn = document.getElementById('user-menu-btn');
      const userDrop = document.getElementById('user-menu-dropdown');
      if (userBtn && userDrop) {
        userBtn.addEventListener('click', (e) => {
          e.stopPropagation();
          userDrop.classList.toggle('hidden');
        });
        document.addEventListener('click', () => userDrop.classList.add('hidden'));
      }
      const logoutBtn = document.getElementById('nav-logout-btn');
      if (logoutBtn && window.BarberMockAuth) {
        logoutBtn.addEventListener('click', () => window.BarberMockAuth.logout());
      }
    }

    if (footerHost) {
      footerHost.innerHTML = `
        <footer class="bg-matte-black text-white/80 border-t border-white/10 mt-20">
          <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-14 grid grid-cols-1 md:grid-cols-12 gap-10">
            <div class="md:col-span-5 space-y-4">
              <img src="../../static/img/logo-4m1w.svg" alt="4M1W Barbershop" class="h-11 w-auto">
              <p class="text-sm text-white/65 leading-relaxed max-w-sm">
                Không gian cắt tóc cổ điển chuẩn quý ông tại trung tâm TP.HCM. Đặt lịch trực tuyến nhanh chóng, chọn đúng thợ yêu thích, không chờ đợi.
              </p>
              <div class="flex items-center gap-3 pt-1 text-xs text-muted-gold font-semibold">
                <span class="inline-flex items-center gap-1"><span class="material-symbols-outlined text-[16px]">schedule</span> 09:00 – 20:00 (Thứ 2 – CN)</span>
              </div>
            </div>
            <div class="md:col-span-3 space-y-3">
              <h3 class="text-xs font-bold uppercase tracking-wider text-muted-gold">Khám phá</h3>
              <ul class="space-y-2 text-sm">
                <li><a href="services.html" class="hover:text-muted-gold transition">Bảng giá dịch vụ</a></li>
                <li><a href="barbers.html" class="hover:text-muted-gold transition">Đội ngũ Barber</a></li>
                <li><a href="booking.html" class="hover:text-muted-gold transition">Đặt lịch trực tuyến</a></li>
                <li><a href="my-appointments.html" class="hover:text-muted-gold transition">Tra cứu lịch hẹn</a></li>
              </ul>
            </div>
            <div class="md:col-span-4 space-y-3">
              <h3 class="text-xs font-bold uppercase tracking-wider text-muted-gold">Liên hệ chi nhánh</h3>
              <ul class="space-y-2.5 text-sm text-white/75">
                <li class="flex items-start gap-2"><span class="material-symbols-outlined text-[18px] text-muted-gold mt-0.5">location_on</span> 142 Lý Tự Trọng, Phường Bến Thành, Quận 1, TP.HCM</li>
                <li class="flex items-center gap-2"><span class="material-symbols-outlined text-[18px] text-muted-gold">call</span> <span class="tabular-nums">0901 234 567</span></li>
                <li class="flex items-center gap-2"><span class="material-symbols-outlined text-[18px] text-muted-gold">mail</span> booking@4m1wbarbershop.vn</li>
              </ul>
            </div>
          </div>
          <div class="border-t border-white/10">
            <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-5 flex flex-col sm:flex-row items-center justify-between gap-3 text-xs text-white/50">
              <p>© 2026 4M1W Barbershop — HSF302 Group 6.</p>
              <div class="flex items-center gap-4">
                <a href="../index.html" class="hover:text-muted-gold transition">Demo Hub</a>
                <a href="../barber/dashboard.html" class="hover:text-muted-gold transition">Barber Portal</a>
                <a href="../admin/dashboard.html" class="hover:text-muted-gold transition">Admin Portal</a>
              </div>
            </div>
          </div>
        </footer>
      `;
    }
  }

  window.mountCustomerLayout = mountCustomerLayout;
})();
