(function () {
  const DB_KEY = '4m1w_barbershop_db_v2';

  function formatDateISO(offsetDays = 0) {
    const d = new Date();
    d.setDate(d.getDate() + offsetDays);
    const yyyy = d.getFullYear();
    const mm = String(d.getMonth() + 1).padStart(2, '0');
    const dd = String(d.getDate()).padStart(2, '0');
    return `${yyyy}-${mm}-${dd}`;
  }

  function buildInitialSchedules() {
    const schedules = [];
    let id = 1;
    for (let dayOffset = 0; dayOffset < 7; dayOffset++) {
      const workDate = formatDateISO(dayOffset);
      for (let barberId = 1; barberId <= 6; barberId++) {
        // Make Barber 2 off on dayOffset=2, Barber 4 off on dayOffset=1 to test "Day Off" state
        const isOff = (barberId === 2 && dayOffset === 2) || (barberId === 4 && dayOffset === 1);
        schedules.push({
          scheduleId: id++,
          barberId,
          workDate,
          startTime: '09:00',
          endTime: '20:00',
          isAvailable: !isOff
        });
      }
    }
    return schedules;
  }

  const INITIAL_DB = {
    services: [
      { id: 1, name: 'Cắt tóc Classic Gentleman', category: 'Cắt tóc', price: 120000, durationMinutes: 30, isActive: true, popular: true, image: '../../static/img/work-skin-fade.jpg', description: 'Tư vấn kiểu tóc theo khuôn mặt, cắt tỉa chuẩn xác, gội xả thư giãn và tạo kiểu sáp cao cấp.' },
      { id: 2, name: 'Combo Quý Ông 7 Bước', category: 'Combo', price: 220000, durationMinutes: 60, isActive: true, popular: true, image: '../../static/img/work-pompadour.jpg', description: 'Cắt tóc thiết kế, gội massage cổ vai gáy, đắp khăn nóng, cạo râu tạo form và vuốt sáp.' },
      { id: 3, name: 'Skin Fade & Taper Chuyên Sâu', category: 'Cắt tóc', price: 150000, durationMinutes: 40, isActive: true, popular: true, image: '../../static/img/work-skin-fade.jpg', description: 'Kỹ thuật fade mượt sát chân tóc, xử lý đường viền sắc nét bằng dao cạo cổ điển.' },
      { id: 4, name: 'Cạo râu khăn nóng & Tỉa viền', category: 'Chăm sóc râu', price: 90000, durationMinutes: 25, isActive: true, popular: false, image: '../../static/img/work-beard-shave.jpg', description: 'Ủ khăn nóng tinh dầu bạc hà, cạo sạch bằng dao cạo thẳng và thoa dưỡng làm dịu da.' },
      { id: 5, name: 'Tạo form râu Quý Ông', category: 'Chăm sóc râu', price: 110000, durationMinutes: 30, isActive: true, popular: false, image: '../../static/img/work-beard-trim.jpg', description: 'Định hình khung râu cân đối theo góc hàm, tỉa độ dài và dưỡng dầu râu tự nhiên.' },
      { id: 6, name: 'Uốn Textured Crop / Premlock', category: 'Uốn & Nhuộm', price: 380000, durationMinutes: 90, isActive: true, popular: true, image: '../../static/img/work-textured-crop.jpg', description: 'Uốn tạo phồng tự nhiên, giữ nếp lâu 2–3 tháng, dễ dàng chăm sóc tại nhà.' },
      { id: 7, name: 'Uốn Side Part 7/3 Hàn Quốc', category: 'Uốn & Nhuộm', price: 350000, durationMinutes: 80, isActive: true, popular: false, image: '../../static/img/work-pompadour.jpg', description: 'Uốn chữ S nhẹ nhàng tạo độ rũ và phồng chân tóc, phù hợp công sở và dự tiệc.' },
      { id: 8, name: 'Nhuộm màu thời trang (Không tẩy)', category: 'Uốn & Nhuộm', price: 320000, durationMinutes: 75, isActive: true, popular: false, image: '../../static/img/work-dye-fashion.jpg', description: 'Thuốc nhuộm cao cấp ít hư tổn, bảng màu nâu lạnh, khói trầm, xanh đen lịch lãm.' },
      { id: 9, name: 'Nhuộm phủ bạc tự nhiên', category: 'Uốn & Nhuộm', price: 250000, durationMinutes: 50, isActive: true, popular: false, image: '../../static/img/work-dye-silver.jpg', description: 'Phủ bạc đều màu đen tự nhiên hoặc nâu đen, an toàn cho da đầu.' },
      { id: 10, name: 'Combo Doanh Nhân VIP', category: 'Combo', price: 320000, durationMinutes: 75, isActive: true, popular: true, image: '../../static/img/hero-barbershop.jpg', description: 'Trọn gói cắt thiết kế, cạo râu khăn nóng, lấy ráy tai êm ái, đắp mặt nạ than tre và massage.' },
      { id: 11, name: 'Gội đầu dưỡng sinh & Massage', category: 'Chăm sóc râu', price: 80000, durationMinutes: 30, isActive: true, popular: false, image: '../../static/img/work-beard-shave.jpg', description: 'Gội thảo dược sạch gàu kết hợp bấm huyệt đầu, cổ, vai gáy giúp giảm căng thẳng.' },
      { id: 12, name: 'Cắt tóc Trẻ Em (Dưới 12 tuổi)', category: 'Cắt tóc', price: 90000, durationMinutes: 25, isActive: true, popular: false, image: '../../static/img/work-textured-crop.jpg', description: 'Kiểu tóc gọn gàng, năng động, thợ kiên nhẫn và thân thiện với các bé.' }
    ],
    barbers: [
      { id: 1, fullName: 'Nguyễn Minh Tuấn', level: 'Master Barber', experienceYears: 8, rating: 4.9, reviewCount: 214, status: 'ACTIVE', image: '../../static/img/barber-tuan.jpg', specialties: ['Skin Fade', 'Classic Pompadour', 'Tư vấn form đầu'], bio: '8 năm kinh nghiệm chuyên dòng tóc cổ điển châu Âu và Skin Fade sắc nét. Được khách hàng doanh nhân tin chọn.' },
      { id: 2, fullName: 'Trần Đức Hoàng', level: 'Senior Barber', experienceYears: 6, rating: 4.9, reviewCount: 178, status: 'ACTIVE', image: '../../static/img/barber-hoang.jpg', specialties: ['Side Part', 'Cạo râu khăn nóng', 'Tạo form râu'], bio: 'Chuyên gia tạo kiểu Side Part và nghệ thuật cạo râu khăn nóng chuẩn truyền thống.' },
      { id: 3, fullName: 'Lê Quang Minh', level: 'Stylist', experienceYears: 5, rating: 4.8, reviewCount: 142, status: 'ACTIVE', image: '../../static/img/barber-minh.jpg', specialties: ['Textured Crop', 'Uốn tạo phồng', 'Nhuộm trầm'], bio: 'Thế mạnh về các kiểu tóc hiện đại, uốn giữ nếp tự nhiên và xử lý chất tóc mỏng.' },
      { id: 4, fullName: 'Phạm Gia Khang', level: 'Stylist', experienceYears: 4, rating: 4.8, reviewCount: 96, status: 'ACTIVE', image: '../../static/img/barber-khang.jpg', specialties: ['Undercut', 'Taper Fade', 'Tạo kiểu nhanh'], bio: 'Phong cách cắt trẻ trung, tỉ mỉ từng đường tông đơ, luôn cập nhật xu hướng mới.' },
      { id: 5, fullName: 'Võ Thành Đạt', level: 'Senior Barber', experienceYears: 7, rating: 4.9, reviewCount: 165, status: 'ACTIVE', image: '../../static/img/work-beard-trim.jpg', specialties: ['Slick Back', 'Combo VIP', 'Râu quý ông'], bio: 'Từng tu nghiệp kỹ thuật cắt kéo cổ điển, mang đến trải nghiệm thư thái chuẩn quý ông.' },
      { id: 6, fullName: 'Đặng Quốc Bảo', level: 'Stylist', experienceYears: 3, rating: 4.7, reviewCount: 68, status: 'ACTIVE', image: '../../static/img/work-dye-fashion.jpg', specialties: ['Nhuộm thời trang', 'Mullet', 'Mohican'], bio: 'Nhiệt huyết, sáng tạo trong phối màu nhuộm và các kiểu tóc cá tính cho giới trẻ.' }
    ],
    workingSchedules: buildInitialSchedules(),
    appointments: [
      { id: 'BK-202601', customerName: 'Nguyễn Hoàng Nam', customerPhone: '0901234567', barberId: 1, serviceIds: [2], appointmentDate: formatDateISO(0), startTime: '10:00', status: 'CONFIRMED', note: 'Cắt gọn 2 bên, giữ phần mái dài để vuốt Side Part', createdAt: formatDateISO(-1) + ' 14:20' },
      { id: 'BK-202602', customerName: 'Lê Văn Hùng', customerPhone: '0912345678', barberId: 1, serviceIds: [1, 4], appointmentDate: formatDateISO(0), startTime: '14:00', status: 'CONFIRMED', note: 'Cạo râu kỹ giúp mình', createdAt: formatDateISO(-1) + ' 16:05' },
      { id: 'BK-202603', customerName: 'Nguyễn Hoàng Nam', customerPhone: '0901234567', barberId: 2, serviceIds: [1, 11], appointmentDate: formatDateISO(1), startTime: '15:30', status: 'PENDING', note: 'Gội nước ấm vừa phải', createdAt: formatDateISO(0) + ' 08:15' },
      { id: 'BK-202604', customerName: 'Trần Minh Khôi', customerPhone: '0933456789', barberId: 3, serviceIds: [6], appointmentDate: formatDateISO(0), startTime: '11:00', status: 'IN_PROGRESS', note: 'Uốn nhẹ tự nhiên', createdAt: formatDateISO(-2) + ' 10:00' },
      { id: 'BK-202605', customerName: 'Nguyễn Hoàng Nam', customerPhone: '0901234567', barberId: 1, serviceIds: [3], appointmentDate: formatDateISO(-3), startTime: '16:00', status: 'COMPLETED', note: 'Skin fade cao vừa', createdAt: formatDateISO(-5) + ' 19:10' },
      { id: 'BK-202606', customerName: 'Nguyễn Hoàng Nam', customerPhone: '0901234567', barberId: 4, serviceIds: [10], appointmentDate: formatDateISO(-10), startTime: '10:30', status: 'COMPLETED', note: '', createdAt: formatDateISO(-12) + ' 11:45' },
      { id: 'BK-202607', customerName: 'Nguyễn Hoàng Nam', customerPhone: '0901234567', barberId: 2, serviceIds: [4], appointmentDate: formatDateISO(-15), startTime: '18:00', status: 'CANCELLED', note: 'Bận họp đột xuất', createdAt: formatDateISO(-16) + ' 09:30' },
      { id: 'BK-202608', customerName: 'Phạm Quốc Huy', customerPhone: '0988112233', barberId: 1, serviceIds: [1], appointmentDate: formatDateISO(0), startTime: '16:30', status: 'CONFIRMED', note: '', createdAt: formatDateISO(-1) + ' 20:00' },
      { id: 'BK-202609', customerName: 'Nguyễn Hoàng Nam', customerPhone: '0901234567', barberId: 5, serviceIds: [2], appointmentDate: formatDateISO(-22), startTime: '09:30', status: 'COMPLETED', note: 'Rất hài lòng', createdAt: formatDateISO(-24) + ' 12:00' },
      { id: 'BK-202610', customerName: 'Nguyễn Hoàng Nam', customerPhone: '0901234567', barberId: 3, serviceIds: [8], appointmentDate: formatDateISO(-30), startTime: '13:30', status: 'COMPLETED', note: 'Nhuộm nâu lạnh', createdAt: formatDateISO(-32) + ' 15:20' }
    ]
  };

  function loadDB() {
    try {
      const raw = localStorage.getItem(DB_KEY);
      if (!raw) {
        localStorage.setItem(DB_KEY, JSON.stringify(INITIAL_DB));
        return JSON.parse(JSON.stringify(INITIAL_DB));
      }
      return JSON.parse(raw);
    } catch {
      return JSON.parse(JSON.stringify(INITIAL_DB));
    }
  }

  function saveDB(db) {
    try {
      localStorage.setItem(DB_KEY, JSON.stringify(db));
    } catch {}
  }

  function formatVnd(amount) {
    return Number(amount || 0).toLocaleString('vi-VN') + ' VNĐ';
  }

  function timeToMinutes(t) {
    const [h, m] = String(t).split(':').map(Number);
    return h * 60 + m;
  }

  function minutesToTime(mins) {
    const h = Math.floor(mins / 60);
    const m = mins % 60;
    return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
  }

  function getAppointmentTotals(db, serviceIds) {
    const list = (serviceIds || []).map((id) => db.services.find((s) => s.id === Number(id))).filter(Boolean);
    return {
      services: list,
      totalPrice: list.reduce((sum, s) => sum + s.price, 0),
      totalDuration: list.reduce((sum, s) => sum + s.durationMinutes, 0)
    };
  }

  function isBarberWorking(db, barberId, dateStr) {
    const sch = db.workingSchedules.find((s) => s.barberId === Number(barberId) && s.workDate === dateStr);
    if (!sch) return { available: true, startTime: '09:00', endTime: '20:00' };
    return { available: sch.isAvailable, startTime: sch.startTime, endTime: sch.endTime };
  }

  function checkSlotConflict(db, barberId, dateStr, startTime, durationMinutes, ignoreAppointmentId = null) {
    const startA = timeToMinutes(startTime);
    const endA = startA + Math.max(durationMinutes || 30, 15);
    const work = isBarberWorking(db, barberId, dateStr);
    if (!work.available) {
      return { conflict: true, reason: 'Thợ nghỉ phép trong ngày này' };
    }
    if (startA < timeToMinutes(work.startTime) || endA > timeToMinutes(work.endTime)) {
      return { conflict: true, reason: 'Vượt quá giờ làm việc của thợ' };
    }
    const activeAppts = db.appointments.filter((a) =>
      a.barberId === Number(barberId) &&
      a.appointmentDate === dateStr &&
      a.status !== 'CANCELLED' &&
      a.id !== ignoreAppointmentId
    );
    for (const appt of activeAppts) {
      const totals = getAppointmentTotals(db, appt.serviceIds);
      const startB = timeToMinutes(appt.startTime);
      const endB = startB + Math.max(totals.totalDuration || 30, 30);
      if (startA < endB && endA > startB) {
        return {
          conflict: true,
          reason: `Trùng lịch hẹn ${appt.id} (${appt.startTime}–${minutesToTime(endB)})`,
          conflictAppt: appt
        };
      }
    }
    return { conflict: false, reason: '' };
  }

  function createAppointment(payload) {
    const db = loadDB();
    const totals = getAppointmentTotals(db, payload.serviceIds);
    const check = checkSlotConflict(db, payload.barberId, payload.appointmentDate, payload.startTime, totals.totalDuration);
    if (check.conflict) {
      return { ok: false, message: check.reason };
    }
    const newId = 'BK-' + String(Date.now()).slice(-6);
    const now = new Date();
    const createdAt = `${formatDateISO(0)} ${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
    const appt = {
      id: newId,
      customerName: payload.customerName,
      customerPhone: payload.customerPhone,
      barberId: Number(payload.barberId),
      serviceIds: payload.serviceIds.map(Number),
      appointmentDate: payload.appointmentDate,
      startTime: payload.startTime,
      status: 'CONFIRMED',
      note: (payload.note || '').trim(),
      createdAt
    };
    db.appointments.unshift(appt);
    saveDB(db);
    return { ok: true, appointment: appt };
  }

  function updateAppointmentStatus(id, newStatus) {
    const db = loadDB();
    const appt = db.appointments.find((a) => a.id === id);
    if (!appt) return false;
    appt.status = newStatus;
    saveDB(db);
    return true;
  }

  function showToast(message, type = 'success') {
    let container = document.getElementById('barberhub-toast-container');
    if (!container) {
      container = document.createElement('div');
      container.id = 'barberhub-toast-container';
      container.className = 'fixed top-20 right-4 z-[9999] flex flex-col gap-2 max-w-sm w-full pointer-events-none';
      document.body.appendChild(container);
    }
    const colors = {
      success: 'bg-[#1C1C1E] text-[#FFF8F2] border-[#C9A227]',
      error: 'bg-[#7A1F1F] text-white border-[#FFEDEB]/40',
      info: 'bg-[#1C1C1E] text-[#FFEFCE] border-white/20'
    };
    const icons = { success: 'check_circle', error: 'error', info: 'info' };
    const el = document.createElement('div');
    el.className = `pointer-events-auto flex items-center gap-3 px-4 py-3 rounded-xl border shadow-xl text-sm font-medium transition-all duration-200 translate-x-4 opacity-0 ${colors[type] || colors.info}`;
    el.innerHTML = `<span class="material-symbols-outlined text-[20px] ${type === 'success' ? 'text-[#C9A227]' : ''}">${icons[type] || 'info'}</span><span class="flex-1">${message}</span>`;
    container.appendChild(el);
    requestAnimationFrame(() => {
      el.classList.remove('translate-x-4', 'opacity-0');
    });
    setTimeout(() => {
      el.classList.add('translate-x-4', 'opacity-0');
      setTimeout(() => el.remove(), 220);
    }, 3200);
  }

  function renderPagination(containerEl, { page, pageSize, totalItems, onPageChange }) {
    if (!containerEl) return;
    const totalPages = Math.max(1, Math.ceil(totalItems / pageSize));
    const safePage = Math.min(Math.max(1, page), totalPages);
    const start = totalItems === 0 ? 0 : (safePage - 1) * pageSize + 1;
    const end = Math.min(safePage * pageSize, totalItems);

    let buttons = '';
    for (let p = 1; p <= totalPages; p++) {
      const active = p === safePage;
      buttons += `<button type="button" data-page="${p}" class="w-9 h-9 rounded-lg text-sm font-semibold transition ${active ? 'bg-matte-black text-muted-gold border border-matte-black' : 'bg-white text-on-surface border border-outline-variant hover:border-matte-black'}">${p}</button>`;
    }

    containerEl.innerHTML = `
      <div class="flex flex-col sm:flex-row items-center justify-between gap-4 pt-6 border-t border-outline-variant/60">
        <p class="text-sm text-on-surface-variant">
          Hiển thị <span class="font-semibold text-on-surface tabular-nums">${start}–${end}</span> trong tổng số <span class="font-semibold text-on-surface tabular-nums">${totalItems}</span> kết quả
        </p>
        <div class="flex items-center gap-1.5">
          <button type="button" data-page="${safePage - 1}" ${safePage <= 1 ? 'disabled' : ''} class="px-3 h-9 rounded-lg text-sm font-semibold border border-outline-variant bg-white text-on-surface hover:border-matte-black disabled:opacity-40 disabled:cursor-not-allowed transition inline-flex items-center gap-1">
            <span class="material-symbols-outlined text-[16px]">chevron_left</span> Trước
          </button>
          ${buttons}
          <button type="button" data-page="${safePage + 1}" ${safePage >= totalPages ? 'disabled' : ''} class="px-3 h-9 rounded-lg text-sm font-semibold border border-outline-variant bg-white text-on-surface hover:border-matte-black disabled:opacity-40 disabled:cursor-not-allowed transition inline-flex items-center gap-1">
            Sau <span class="material-symbols-outlined text-[16px]">chevron_right</span>
          </button>
        </div>
      </div>
    `;

    containerEl.querySelectorAll('button[data-page]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const target = Number(btn.getAttribute('data-page'));
        if (target >= 1 && target <= totalPages && target !== safePage) {
          onPageChange(target);
        }
      });
    });
  }

  window.BarberDB = {
    loadDB,
    saveDB,
    formatDateISO,
    formatVnd,
    timeToMinutes,
    minutesToTime,
    getAppointmentTotals,
    isBarberWorking,
    checkSlotConflict,
    createAppointment,
    updateAppointmentStatus,
    showToast,
    renderPagination
  };
})();
