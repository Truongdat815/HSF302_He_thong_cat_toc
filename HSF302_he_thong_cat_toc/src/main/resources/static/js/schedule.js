(() => {
  'use strict';
  const mode = document.body.dataset.mode;
  const api = document.body.dataset.api;
  const accountId = Number(document.body.dataset.accountId) || null;
  const $ = id => document.getElementById(id);
  const csrf = document.querySelector('meta[name="csrf-token"]')?.content;
  const csrfHeader = document.querySelector('meta[name="csrf-header"]')?.content;
  let catalog = {branches: [], barbers: [], stages: []}, templates = [];
  let refreshVersion = 0;
  const types = {WORKING:'Ca làm', BREAK:'Giờ nghỉ', BOOKING:'Phục vụ khách', LEAVE:'Nghỉ đã duyệt', PERSONAL:'Bận cá nhân', OPEN:'Mở cửa', CLOSED:'Đóng cửa'};
  const statuses = {PENDING:'Chờ duyệt', APPROVED:'Đã duyệt', REJECTED:'Từ chối', CANCELLED:'Đã thu hồi', ACTIVE:'Đang áp dụng', INACTIVE:'Đã thay thế'};
  const weekdays = ['','Thứ hai','Thứ ba','Thứ tư','Thứ năm','Thứ sáu','Thứ bảy','Chủ nhật'];
  const shortDays = ['','T2','T3','T4','T5','T6','T7','CN'];

  function node(tag, text, cls) { const n=document.createElement(tag); if(text!=null)n.textContent=text; if(cls)n.className=cls; return n; }
  function notice(message, error=false) { const f=$('feedback'); f.hidden=false; f.textContent=message; f.classList.toggle('error',error); }
  function empty(target, message) { target.replaceChildren(node('div',message,'empty')); }

  async function request(path, method='GET', body) {
    const response = await fetch(api+path,{method, credentials:'same-origin', headers:{'Content-Type':'application/json',...(csrf && csrfHeader ? {[csrfHeader]:csrf} : {})},body:body===undefined?undefined:JSON.stringify(body)});
    const text=await response.text(); let data;
    try { data=text?JSON.parse(text):null; } catch { data=null; }
    if (!response.ok) {
      if (data?.affectedDetailIds?.length) await showConflicts(data.affectedDetailIds);
      throw new Error(data?.message || (response.status===401?'Vui lòng đăng nhập.':response.status===403?'Bạn không có quyền hoặc phiên làm việc đã hết hạn. Tải lại trang.':'Không thể xử lý yêu cầu. Vui lòng thử lại.'));
    }
    return data;
  }
  async function run(action, button) {
    if(button)button.disabled=true;
    try { await action(); } catch(error) { notice(error.message,true); }
    finally { if(button)button.disabled=false; }
  }
  function formData(form) { return Object.fromEntries(new FormData(form)); }
  function branch() {
    if(mode==='BARBER')return catalog.branches.find(b=>b.id===catalog.barbers.find(x=>x.id===accountId)?.branchId);
    return catalog.branches.find(b=>b.id===Number($('branch-select')?.value));
  }
  function zone() { return branch()?.timezone || document.body.dataset.timezone || 'Asia/Ho_Chi_Minh'; }
  function localDate(date=new Date()) {
    const p=new Intl.DateTimeFormat('en-CA',{timeZone:zone(),year:'numeric',month:'2-digit',day:'2-digit'}).formatToParts(date);
    return ['year','month','day'].map(k=>p.find(x=>x.type===k).value).join('-');
  }
  function dayKey(value) { return localDate(new Date(value)); }
  function dayHeading(dateStr) {
    const [y,m,d] = dateStr.split('-').map(Number);
    const dt = new Date(Date.UTC(y, m - 1, d, 12, 0, 0));
    const wd = new Intl.DateTimeFormat('vi-VN', {timeZone:'UTC', weekday:'long'}).format(dt);
    return `${wd.charAt(0).toUpperCase() + wd.slice(1)} · ${String(d).padStart(2,'0')}/${String(m).padStart(2,'0')}/${y}`;
  }
  function timeOnly(value, tz=zone()) {
    return new Intl.DateTimeFormat('vi-VN',{timeZone:tz,hour:'2-digit',minute:'2-digit',hourCycle:'h23'}).format(new Date(value));
  }
  function format(value, tz=zone()) { return new Intl.DateTimeFormat('vi-VN',{timeZone:tz,dateStyle:'short',timeStyle:'short'}).format(new Date(value)); }
  function localInput(value) {
    const p=new Intl.DateTimeFormat('en-CA',{timeZone:zone(),year:'numeric',month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',hourCycle:'h23'}).formatToParts(new Date(value));
    const get=k=>p.find(x=>x.type===k).value;
    return `${get('year')}-${get('month')}-${get('day')}T${get('hour')}:${get('minute')}`;
  }
  function options(select, entries, placeholder) {
    const previous=select.value;
    select.replaceChildren(...entries.map(x=>{const o=node('option',x.name);o.value=x.id;return o;}));
    if (!entries.length) {const o=node('option',placeholder);o.value='';select.append(o);}
    if(entries.some(x=>String(x.id)===previous))select.value=previous;
  }
  function setFilters(selectedId) {
    if ($('branch-select')) options($('branch-select'),catalog.branches.map(b=>({...b,name:b.name+(b.status==='INACTIVE'?' (ngừng hoạt động)':'')})),'Chưa có chi nhánh');
    if (selectedId != null) $('branch-select').value = selectedId;
    updateBranch();
  }
  function updateBranch() {
    const b=branch();
    $('zone-label').textContent=b||mode==='BARBER'?`Múi giờ: ${zone()}`:'Chưa có chi nhánh hoạt động.';
    updateBarbers();
    const today=localDate(new Date(catalog.now));
    if(!$('from-date').value)$('from-date').value=today;
    if($('to-date')&&!$('to-date').value)$('to-date').value=localDate(new Date(new Date(catalog.now).getTime()+7*86400000));
    if(mode==='ADMIN') {
      showBranchForm(b);
      const weekly=$('weekly-hours-form');
      if(!weekly.elements.effectiveFrom.value)weekly.elements.effectiveFrom.value=localDate(new Date(new Date(catalog.now).getTime()+86400000));
      weekly.elements.effectiveFrom.min=today;
      const f=$('roster-form');
      if(!f.elements.effectiveFrom.value)f.elements.effectiveFrom.value=today;
      if(!f.elements.effectiveTo.value)f.elements.effectiveTo.value=localDate(new Date(new Date(catalog.now).getTime()+14*86400000));
    }
  }
  function updateBarbers() {
    if(!$('barber-select'))return;
    let people=catalog.barbers.filter(b=>b.branchId===branch()?.id);
    options($('barber-select'),people,'Chưa có thợ phù hợp');
  }
  function button(text, action, cls='') { const b=node('button',text,cls); b.type='button'; b.addEventListener('click',()=>run(action,b)); return b; }
  function row(title, detail) {
    const r=node('div',null,'list-row'), grow=node('div',null,'grow');
    grow.append(node('strong',title),node('small',detail)); r.append(grow); return r;
  }

  // Admin workspace tabs
  const tabBtns = document.querySelectorAll('[data-schedule-tab]');
  const tabPanels = document.querySelectorAll('[data-schedule-panel]');
  tabBtns.forEach(btn => {
    btn.addEventListener('click', () => {
      const target = btn.dataset.scheduleTab;
      tabBtns.forEach(b => {
        const active = b === btn;
        b.classList.toggle('is-active', active);
        b.setAttribute('aria-selected', String(active));
      });
      tabPanels.forEach(p => { p.hidden = p.dataset.schedulePanel !== target; });
    });
  });

  async function refresh() {
    const version=++refreshVersion;
    const b=branch(), barberId=mode==='BARBER'?accountId:Number($('barber-select').value);
    const from=$('from-date').value, to=$('to-date')?.value||from;
    if(!from||!to||to<from)throw new Error('Chọn khoảng ngày hợp lệ.');
    const base=mode==='ADMIN'?'/admin':'/barber';
    const work=[];
    if(barberId)work.push(request(`${base}/calendar?${mode==='ADMIN'?`barberId=${barberId}&`:''}from=${from}&to=${to}`).then(data=>{if(version===refreshVersion)renderCalendar(data);}));
    else empty($('calendar'),'Chọn thợ để xem lịch.');
    work.push(request(`${base}/leaves`).then(data=>{if(version===refreshVersion)renderLeaves(data);}));
    if(mode==='ADMIN'&&b) {
      work.push(request(`/admin/daily-rosters?branchId=${b.id}&from=${from}&to=${to}`).then(data=>{
        if(version!==refreshVersion)return;
        const target=$('daily-roster-list');
        $('replace-duty-form').hidden=true;
        if(!data.length)empty(target,'Chưa phân trực trong khoảng ngày này.');
        else target.replaceChildren(...data.map(item=>{
          const card=row(dayHeading(item.date),item.barbers.join(' · '));
          const actions=node('div',null,'actions');
          const view=node('a','Xem lịch hẹn','ui-button');
          view.href='/admin/appointments?'+new URLSearchParams({branchId:b.id,date:item.date});
          actions.append(view);
          if(item.date>=localDate(new Date(catalog.now))) {
            const change=node('button','Thay thợ trực');
            change.type='button';
            change.addEventListener('click',()=>{
              const form=$('replace-duty-form');
              const people=catalog.barbers.filter(person=>person.branchId===b.id);
              form.reset();
              form.elements.date.value=item.date;
              $('replace-duty-date').textContent=dayHeading(item.date);
              options(form.elements.outgoingBarberId,[{id:'',name:'Chọn thợ rời ca'},...people.filter(person=>item.barberIds.includes(person.id))],'');
              options(form.elements.replacementBarberId,[{id:'',name:'Chọn thợ thay thế'},...people.filter(person=>!item.barberIds.includes(person.id))],'');
              form.hidden=false;
              form.elements.outgoingBarberId.focus();
              form.scrollIntoView({block:'nearest'});
            });
            actions.append(change);
          }
          card.append(actions);
          return card;
        }));
      }));
      work.push(request(`/admin/weekly-hours?branchId=${b.id}`).then(data=>{if(version===refreshVersion)renderWeeklyHours(data);}));
      work.push(request(`/admin/hours?branchId=${b.id}&from=${from}&to=${to}`).then(data=>{if(version===refreshVersion)renderHours(data);}));
      if(barberId)work.push(request(`/admin/rosters?barberId=${barberId}`).then(data=>{if(version===refreshVersion){templates=data;renderTemplates();}}));
    }
    const results=await Promise.allSettled(work);
    const failed=results.find(x=>x.status==='rejected');if(failed)throw failed.reason;
  }

  function renderCalendar(entries) {
    const target=$('calendar');target.replaceChildren();
    if(!entries.length){empty(target,'Không có ca làm hoặc lịch hẹn trong khoảng ngày đã chọn.');return;}
    const byDay = new Map();
    for (const e of entries) {
      const key = dayKey(e.start);
      if (!byDay.has(key)) byDay.set(key, []);
      byDay.get(key).push(e);
    }
    for (const [dateStr, items] of [...byDay.entries()].sort((a,b)=>a[0].localeCompare(b[0]))) {
      const card = node('article', null, 'calendar-day-card');
      const header = node('div', null, 'calendar-day-header');
      header.append(node('span', dayHeading(dateStr)), node('span', `${items.length} mục`, 'badge'));
      const list = node('div', null, 'calendar-day-items');
      for (const e of items) {
        const entry = node('div', null, 'calendar-entry');
        const top = node('div', null, 'calendar-entry-top');
        const badgeCls = e.type==='WORKING'?'working':e.type==='BOOKING'?'booking':'break';
        top.append(
          node('span', types[e.type]||e.type, `badge ${badgeCls}`),
          node('span', `${timeOnly(e.start)} – ${timeOnly(e.end)}`, 'calendar-entry-time')
        );
        entry.append(top);
        const detailText = e.customerName ? `Khách: ${e.customerName} · Phân công #${e.detailId}` : (e.note || '');
        if (detailText) entry.append(node('div', detailText, 'calendar-entry-note'));
        if (mode==='BARBER' && e.type==='BOOKING' && e.detailId) {
          const link=node('a','Xem công việc');link.href=document.body.dataset.taskUrl+e.detailId;
          entry.append(link);
        }
        if (mode==='ADMIN' && e.type==='PERSONAL') {
          const actions = node('div', null, 'actions');
          actions.append(button('Hủy lịch bận', async()=>{await request(`/admin/personal/${e.id}`,'DELETE');notice('Đã hủy lịch bận.');await refresh();}, 'btn-sm btn-danger'));
          entry.append(actions);
        }
        list.append(entry);
      }
      card.append(header, list);
      target.append(card);
    }
  }

  function renderWeeklyHours(entries) {
    const target=$('weekly-hours-list');target.replaceChildren();
    const today=localDate(new Date());
    const current=entries.filter(e=>e.status==='ACTIVE'&&(!e.effectiveTo||e.effectiveTo>=today));
    if(!current.length){empty(target,'Chưa có giờ mở cửa định kỳ.');return;}
    for(const e of current) {
      const item=row(`${weekdays[e.dayOfWeek]} · ${e.opensAt.slice(0,5)} – ${e.closesAt.slice(0,5)}`,
        `Từ ${e.effectiveFrom}${e.effectiveTo?' đến '+e.effectiveTo:' · Lặp hằng tuần'}`);
      item.prepend(node('span', 'Mở cửa', 'badge working'));
      item.append(button('Dùng để chỉnh',async()=>{
        const form=$('weekly-hours-form');
        form.querySelectorAll('[name=daysOfWeek]').forEach(x=>x.checked=Number(x.value)===e.dayOfWeek);
        form.elements.opensAt.value=e.opensAt;form.elements.closesAt.value=e.closesAt;
        const tomorrow=localDate(new Date(Date.now()+86400000));
        form.elements.effectiveFrom.value=e.effectiveFrom>tomorrow?e.effectiveFrom:tomorrow;
        form.scrollIntoView({block:'center'});
      }, 'btn-sm'));target.append(item);
    }
  }

  for(const [id,days] of [['opening-all',[1,2,3,4,5,6,7]],['opening-weekdays',[1,2,3,4,5]],['opening-clear',[]]])
    $(id)?.addEventListener('click',()=>$('opening-days').querySelectorAll('input').forEach(x=>x.checked=days.includes(Number(x.value))));

  bindForm('weekly-hours-form',async(data,form)=>{
    if(!branch())throw new Error('Chọn chi nhánh.');
    const daysOfWeek=new FormData(form).getAll('daysOfWeek').map(Number);
    if(!daysOfWeek.length)throw new Error('Chọn ít nhất một thứ trong tuần.');
    if(data.opensAt>=data.closesAt)throw new Error('Giờ mở cửa phải trước giờ đóng cửa.');
    await request('/admin/weekly-hours','POST',{branchId:branch().id,daysOfWeek,opensAt:data.opensAt,closesAt:data.closesAt,effectiveFrom:data.effectiveFrom});
    $('conflicts').hidden=true;notice('Đã lưu giờ mở cửa định kỳ cho các thứ đã chọn.');await refresh();
  });

  function renderHours(entries) {
    const target=$('hours-list');target.replaceChildren();
    if(!entries.length){empty(target,'Chưa có ngoại lệ nào trong khoảng ngày đang xem.');return;}
    for(const e of entries) {
      const r=row(types[e.type],`${format(e.start)} → ${format(e.end)}${e.note?' · '+e.note:''}`);
      r.prepend(node('span', e.type==='CLOSED'?'Đóng':'Mở', `badge ${e.type==='CLOSED'?'rejected':'working'}`));
      r.append(button('Sửa',async()=>{const f=$('hours-form');for(const k of ['id','type','note'])f.elements.namedItem(k).value=e[k]??'';f.elements.start.value=localInput(e.start);f.elements.end.value=localInput(e.end);f.scrollIntoView({block:'center'});}, 'btn-sm'));
      r.append(button('Hủy khoảng',async()=>{await request(`/admin/hours/${e.id}`,'DELETE');notice('Đã hủy khoảng giờ.');await refresh();}, 'btn-sm btn-danger'));
      target.append(r);
    }
  }

  function renderTemplates() {
    const target=$('template-history');target.replaceChildren();
    const today = localDate(new Date());
    const activeWorking = templates.filter(t => t.status === 'ACTIVE' && t.type === 'WORKING' && (!t.effectiveTo || t.effectiveTo >= today));
    const badge = $('roster-active-badge');
    if (badge) {
      const activeDays = [...new Set(activeWorking.map(t => Number(t.dayOfWeek)))].sort((a,b)=>a-b);
      if (activeDays.length === 0) {
        badge.textContent = 'Thợ đang chọn: Chưa có ca làm đang hiệu lực';
        badge.className = 'badge rejected';
      } else {
        badge.textContent = `Ca đang áp dụng (${activeDays.length}/7 ngày): ${activeDays.map(d => shortDays[d]).join(', ')}`;
        badge.className = activeDays.length >= 5 ? 'badge working' : 'badge pending';
      }
    }
    if(!templates.length){empty(target,'Chưa có mẫu ca.');return;}
    for(const t of templates) {
      const r = row(`${weekdays[t.dayOfWeek]} · ${types[t.type]} ${t.start} – ${t.end}`,`${t.effectiveFrom} → ${t.effectiveTo||'Chưa kết thúc'} · ${statuses[t.status]||t.status}`);
      r.prepend(node('span', statuses[t.status]||t.status, `badge ${t.status==='ACTIVE'?'working':''}`));
      target.append(r);
    }
  }

  function renderLeaves(entries) {
    const target=$('leaves');target.replaceChildren();
    const pendingBadge = $('pending-leave-badge');
    if (pendingBadge) {
      const pendingCount = entries.filter(e => e.status === 'PENDING').length;
      pendingBadge.textContent = String(pendingCount);
    }
    if(!entries.length){empty(target,'Chưa có đơn xin nghỉ.');return;}
    for(const e of entries) {
      const r=row(`${e.barberName} · ${format(e.start,e.timezone)} → ${format(e.end,e.timezone)}`,`Lý do: ${e.reason}${e.decisionNote?'\nGhi chú duyệt: '+e.decisionNote:''}`);
      const stCls = e.status==='APPROVED'?'working':e.status==='PENDING'?'pending':e.status==='REJECTED'?'rejected':'';
      r.prepend(node('span', statuses[e.status]||e.status, `badge ${stCls}`));
      if(mode==='ADMIN'&&['PENDING','APPROVED'].includes(e.status)) {
        const note=node('input');note.placeholder='Ghi chú quyết định (tùy chọn)';note.maxLength=1000;note.style.maxWidth='240px';
        note.setAttribute('aria-label',`Ghi chú cho đơn #${e.id}`);r.append(note);
        const decide=async status=>{await request(`/admin/leaves/${e.id}/decision`,'POST',{status,note:note.value});notice('Đã cập nhật đơn nghỉ.');await refresh();};
        if(e.status==='PENDING')r.append(button('Duyệt',()=>decide('APPROVED'), 'btn-sm btn-approve'),button('Từ chối',()=>decide('REJECTED'), 'btn-sm btn-danger'));
        r.append(button('Thu hồi',()=>decide('CANCELLED'), 'btn-sm'));
      } else if(mode==='BARBER'&&e.status==='PENDING') {
        r.append(button('Hủy đơn', async()=>{
          await request(`/barber/leaves/${e.id}`,'DELETE');
          notice('Đã hủy đơn xin nghỉ.');
          await refresh();
        }, 'btn-sm btn-danger'));
      }
      target.append(r);
    }
  }

  async function showConflicts(ids) {
    const target=$('conflict-list');$('conflicts').hidden=false;
    target.replaceChildren(node('p',`Phân công bị ảnh hưởng: ${ids.join(', ')}`));
    try {
      const data=await request('/admin/conflicts?ids='+ids.join(','));
      target.replaceChildren(...data.map(d=>{
        const item=row(`${d.code} · ${d.customer}`,`Phân công #${d.detailId} · ${d.barber} · ${format(d.start)} → ${format(d.end)} · ${d.status}`);
        const link=node('a','Mở điều phối lịch hẹn');
        const url=new URL(document.body.dataset.appointmentsUrl,location.origin);url.searchParams.set('keyword',d.code);
        link.href=url.toString();item.append(link);return item;
      }));
    } catch { /* IDs remain visible if the detail query fails. */ }
    $('conflicts').scrollIntoView({block:'center'});
  }

  function addShift(value={dayOfWeek:1,type:'WORKING',start:'09:00',end:'17:00'}) {
    const r=node('div',null,'shift-row' + (value.type==='BREAK' ? ' is-break' : ''));
    for(const key of ['dayOfWeek','type','start','end']) {
      const label=node('label',({dayOfWeek:'Thứ',type:'Loại',start:'Từ giờ',end:'Đến giờ'})[key]);
      const input=node(['dayOfWeek','type'].includes(key)?'select':'input');input.dataset.field=key;input.required=true;
      if(key==='dayOfWeek')for(let i=1;i<=7;i++){const o=node('option',weekdays[i]);o.value=i;input.append(o);}
      else if(key==='type'){
        for(const type of ['WORKING','BREAK']){const o=node('option',types[type]);o.value=type;input.append(o);}
        input.addEventListener('change',()=>r.classList.toggle('is-break', input.value==='BREAK'));
      }
      else input.type='time';
      input.value=value[key];label.append(input);r.append(label);
    }
    const remove=button('Xóa',async()=>r.remove(), 'btn-sm btn-danger');remove.setAttribute('aria-label','Xóa khoảng ca này');r.append(remove);$('shift-rows').append(r);
  }

  // Quick weekly builder actions
  for (const [id, days] of [['qb-all',[1,2,3,4,5,6,7]],['qb-mon-sat',[1,2,3,4,5,6]],['qb-weekdays',[1,2,3,4,5]],['qb-clear',[]]]) {
    $(id)?.addEventListener('click', () => {
      $('qb-days').querySelectorAll('input').forEach(x => { x.checked = days.includes(Number(x.value)); });
    });
  }
  $('qb-apply')?.addEventListener('click', () => {
    const selectedDays = [...$('qb-days').querySelectorAll('input:checked')].map(x => Number(x.value));
    const workStart = $('qb-work-start')?.value || '09:00';
    const workEnd = $('qb-work-end')?.value || '19:00';
    const breakVal = $('qb-break-preset')?.value || '';
    if (!selectedDays.length) { notice('Hãy chọn ít nhất 1 thứ trong tuần để điền ca.', true); return; }
    if (workStart >= workEnd) { notice('Giờ bắt đầu ca phải trước giờ kết thúc ca.', true); return; }
    $('shift-rows').replaceChildren();
    for (const d of selectedDays) {
      addShift({dayOfWeek: d, type: 'WORKING', start: workStart, end: workEnd});
      if (breakVal && breakVal.includes('-')) {
        const [bStart, bEnd] = breakVal.split('-');
        if (bStart >= workStart && bEnd <= workEnd) {
          addShift({dayOfWeek: d, type: 'BREAK', start: bStart, end: bEnd});
        }
      }
    }
    notice(`Đã điền ${selectedDays.length} ngày (${selectedDays.map(d => shortDays[d]).join(', ')}) vào danh sách. Bấm "Áp dụng mẫu ca" để lưu.`);
  });

  function bindForm(id,action) {
    const f=$(id);if(!f)return;
    f.addEventListener('submit',event=>{event.preventDefault();run(async()=>{await action(formData(f),f);},event.submitter);});
  }
  bindForm('hours-form',async(data,f)=>{if(!branch())throw new Error('Chọn chi nhánh.');const id=data.id;delete data.id;await request('/admin/hours'+(id?'/'+id:''),id?'PUT':'POST',{...data,branchId:branch().id});f.reset();notice('Đã lưu giờ chi nhánh.');await refresh();});
  async function loadCatalog() {
    catalog=await request('/catalog');
    if(mode==='ADMIN')catalog.branches=await request('/admin/branches');
  }
  function showBranchForm(selected) {
    const form = $('branch-form');
    form.reset();
    // Hidden controls retain their previous value across form.reset().
    form.elements.namedItem('id').value = selected?.id ?? '';
    $('branch-hours').hidden = !selected;
    for (const field of form.querySelectorAll('input')) {
      if (selected) field.value = selected[field.name] ?? '';
    }
    const active = selected?.status === 'ACTIVE';
    $('branch-title').textContent = selected ? 'Chỉnh sửa chi nhánh' : 'Tạo chi nhánh mới';
    $('branch-hint').textContent = selected
      ? 'Múi giờ được giữ cố định để bảo toàn lịch hẹn đã ghi nhận.'
      : 'Sau khi tạo chi nhánh, hãy thiết lập giờ mở cửa cho chi nhánh mới.';
    $('branch-status').textContent = selected ? (active ? 'Đang hoạt động' : 'Ngừng hoạt động') : 'Đang tạo mới';
    $('branch-status').className = 'badge ' + (selected ? (active ? 'working' : 'rejected') : 'pending');
    form.elements.timezone.readOnly = Boolean(selected);
    $('new-branch').hidden = !selected;
    $('cancel-branch').hidden = !branch();
    $('save-branch').disabled = false;
    $('save-branch').textContent = selected ? 'Cập nhật chi nhánh' : 'Tạo chi nhánh';
    $('toggle-branch').hidden = !selected;
    $('toggle-branch').textContent = active ? 'Ngừng hoạt động' : 'Kích hoạt lại';
    $('branch-feedback').hidden = true;
  }

  $('branch-form')?.addEventListener('submit', async event => {
    event.preventDefault();
    const form = event.currentTarget;
    if (form.getAttribute('aria-busy') === 'true') return;
    const data = formData(form);
    const id = data.id;
    if (id && String(branch()?.id) !== id) {
      notice('Chi nhánh đã thay đổi. Hãy chọn lại trước khi lưu.', true);
      return;
    }
    delete data.id;
    for (const key of Object.keys(data)) data[key] = data[key].trim();
    data.cancellationNoticeMinutes = Number(data.cancellationNoticeMinutes);
    const feedback = $('branch-feedback');
    try {
      new Intl.DateTimeFormat('vi-VN', {timeZone: data.timezone});
    } catch {
      feedback.hidden = false;
      feedback.textContent = 'Múi giờ không hợp lệ. Ví dụ: Asia/Ho_Chi_Minh.';
      form.elements.timezone.focus();
      return;
    }
    const controls = [...form.querySelectorAll('input, button'), $('branch-select'), $('new-branch')];
    form.setAttribute('aria-busy', 'true');
    controls.forEach(control => control.disabled = true);
    feedback.hidden = false;
    feedback.textContent = 'Đang lưu…';
    try {
      const saved = await request('/admin/branches' + (id ? '/' + id : ''), id ? 'PUT' : 'POST', data);
      const index = catalog.branches.findIndex(item => item.id === saved.id);
      if (index < 0) catalog.branches.push(saved);
      else catalog.branches[index] = saved;
      setFilters(saved.id);
      feedback.hidden = false;
      feedback.textContent = (id ? 'Đã cập nhật ' : 'Đã tạo ') + saved.name + '.';
      await run(refresh);
    } catch (error) {
      feedback.textContent = error.message;
      feedback.hidden = false;
    } finally {
      form.removeAttribute('aria-busy');
      controls.forEach(control => control.disabled = false);
    }
  });
  bindForm('roster-form',async data=>{
    const barberId=Number($('barber-select').value);if(!barberId)throw new Error('Chọn thợ cần phân ca.');
    const shifts=[...$('shift-rows').children].map(r=>{const result={};r.querySelectorAll('[data-field]').forEach(x=>result[x.dataset.field]=x.value);result.dayOfWeek=Number(result.dayOfWeek);return result;});
    await request('/admin/rosters','POST',{...data,barberId,shifts});$('conflicts').hidden=true;notice('Đã áp dụng mẫu ca mới và giữ lịch sử cũ.');await refresh();
  });
  $('assign-daily-rosters')?.addEventListener('click',event=>run(async()=>{
    if(!branch())throw new Error('Chọn chi nhánh cần phân trực.');
    const from=$('from-date').value,to=$('to-date').value||from;
    const saved=await request('/admin/daily-rosters','POST',{branchId:branch().id,from,to});
    $('conflicts').hidden=true;
    await refresh();
    notice(`Đã phân 2 thợ trực mỗi ngày cho ${saved.length} ngày.`);
  },event.currentTarget));
  bindForm('replace-duty-form',async data=>{
    if(!branch())throw new Error('Chọn chi nhánh cần thay trực.');
    await request('/admin/daily-rosters','PUT',{
      branchId:branch().id,date:data.date,
      outgoingBarberId:Number(data.outgoingBarberId),replacementBarberId:Number(data.replacementBarberId)
    });
    $('conflicts').hidden=true;
    await refresh();
    notice('Đã cập nhật hai thợ trực trong ngày.');
  });
  bindForm('personal-form',async(data,f)=>{const barberId=Number($('barber-select').value);if(!barberId)throw new Error('Chọn thợ.');await request('/admin/personal','POST',{...data,barberId});f.reset();notice('Đã thêm lịch bận.');await refresh();});
  bindForm('leave-form',async(data,f)=>{await request('/barber/leaves','POST',data);f.reset();notice('Đã gửi đơn. Lịch chưa bị khóa khi đơn đang chờ duyệt.');await refresh();});
  $('add-shift')?.addEventListener('click',()=>addShift());
  $('load-roster')?.addEventListener('click',()=>{
    const date=$('roster-form').elements.effectiveFrom.value;
    const current=templates.filter(t=>t.status==='ACTIVE'&&t.effectiveFrom<=date&&(!t.effectiveTo||t.effectiveTo>=date));
    $('shift-rows').replaceChildren();current.forEach(addShift);
    if(!current.length)notice('Không có mẫu hiệu lực tại ngày đã chọn. Bạn có thể dùng "Điền nhanh ca nhiều ngày" hoặc thêm khoảng lẻ.');
  });
  $('hours-reset')?.addEventListener('click',()=>$('hours-form').reset());
  $('new-branch')?.addEventListener('click',()=>{
    showBranchForm(null);
    $('branch-form').elements.namedItem('name').focus();
  });
  $('cancel-branch')?.addEventListener('click',()=>{
    showBranchForm(branch());
    $('branch-form').elements.namedItem('name').focus();
  });
  $('toggle-branch')?.addEventListener('click',()=>run(async()=>{
    const selected=branch();if(!selected)return;
    const status=selected.status==='ACTIVE'?'INACTIVE':'ACTIVE';
    if(!window.confirm(status==='INACTIVE'?'Ngừng hoạt động chi nhánh này? Hệ thống sẽ kiểm tra các booking bị ảnh hưởng.':'Kích hoạt lại chi nhánh này?'))return;
    await request(`/admin/branches/${selected.id}/status`,'PUT',{status});
    await loadCatalog();setFilters();notice('Đã cập nhật trạng thái chi nhánh.');await refresh();
  },$('toggle-branch')));
  $('branch-select')?.addEventListener('change',()=>{updateBranch();run(refresh);});
  $('barber-select')?.addEventListener('change',()=>run(refresh));
  $('reload')?.addEventListener('click',()=>run(refresh,$('reload')));
  run(async()=>{
    await loadCatalog();
    setFilters();
    if(mode==='ADMIN') {
      const context=new URLSearchParams(location.search);
      if(catalog.branches.some(item=>String(item.id)===context.get('branchId'))) {
        $('branch-select').value=context.get('branchId');
        updateBranch();
      }
      for(const [key,field] of [['from','from-date'],['to','to-date']]) {
        if(/^\d{4}-\d{2}-\d{2}$/.test(context.get(key)??'')) $(field).value=context.get(key);
      }
      // Prefill Mon-Sat working shifts cleanly so Admin doesn't accidentally assign Monday-only
      for (const d of [1, 2, 3, 4, 5, 6]) {
        addShift({dayOfWeek: d, type: 'WORKING', start: '09:00', end: '19:00'});
      }
    }
    await refresh();
  });
})();
