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
  function node(tag, text, cls) { const n=document.createElement(tag); if(text!=null)n.textContent=text; if(cls)n.className=cls; return n; }
  function notice(message, error=false) { $('feedback').hidden=false; $('feedback').textContent=message; $('feedback').classList.toggle('error',error); }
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
  function setFilters() {
    if ($('branch-select')) options($('branch-select'),catalog.branches.map(b=>({...b,name:b.name+(b.status==='INACTIVE'?' (ngừng hoạt động)':'')})),'Chưa có chi nhánh');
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
      if(b)for(const [key,value] of Object.entries(b))if($('branch-form').elements.namedItem(key))$('branch-form').elements.namedItem(key).value=value??'';
      $('branch-status').textContent=b?(b.status==='ACTIVE'?'Đang hoạt động':'Ngừng hoạt động'):'';
      $('toggle-branch').disabled=!b;
      $('toggle-branch').textContent=b?.status==='INACTIVE'?'Kích hoạt lại':'Ngừng hoạt động';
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
  function button(text, action) { const b=node('button',text); b.type='button'; b.addEventListener('click',()=>run(action,b)); return b; }
  function row(title, detail) {
    const r=node('div',null,'list-row'), grow=node('div',null,'grow');
    grow.append(node('strong',title),node('small',detail)); r.append(grow); return r;
  }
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
      work.push(request(`/admin/weekly-hours?branchId=${b.id}`).then(data=>{if(version===refreshVersion)renderWeeklyHours(data);}));
      work.push(request(`/admin/hours?branchId=${b.id}&from=${from}&to=${to}`).then(data=>{if(version===refreshVersion)renderHours(data);}));
      if(barberId)work.push(request(`/admin/rosters?barberId=${barberId}`).then(data=>{if(version===refreshVersion){templates=data;renderTemplates();}}));
    }
    const results=await Promise.allSettled(work);
    const failed=results.find(x=>x.status==='rejected');if(failed)throw failed.reason;
  }
  function renderCalendar(entries) {
    const target=$('calendar');target.replaceChildren();
    if(!entries.length){empty(target,'Không có lịch trong khoảng đã chọn.');return;}
    for(const e of entries) {
      const r=row(`${format(e.start)} → ${format(e.end)}`,e.customerName?`Khách: ${e.customerName} · Phân công #${e.detailId}`:e.note||'');
      r.prepend(node('span',types[e.type]||e.type,`badge ${e.type==='WORKING'?'working':e.type==='BOOKING'?'booking':'break'}`));
      if(mode==='BARBER'&&e.type==='BOOKING'&&e.detailId) {
        const link=node('a','Xem công việc');link.href=document.body.dataset.taskUrl+e.detailId;r.append(link);
      }
      if(mode==='ADMIN'&&e.type==='PERSONAL')r.append(button('Hủy lịch bận',async()=>{await request(`/admin/personal/${e.id}`,'DELETE');notice('Đã hủy lịch bận.');await refresh();}));
      target.append(r);
    }
  }
  function renderWeeklyHours(entries) {
    const target=$('weekly-hours-list');target.replaceChildren();
    const today=localDate(new Date());
    const current=entries.filter(e=>e.status==='ACTIVE'&&(!e.effectiveTo||e.effectiveTo>=today));
    if(!current.length){empty(target,'Chưa có giờ mở cửa định kỳ.');return;}
    for(const e of current) {
      const item=row(`${weekdays[e.dayOfWeek]} · ${e.opensAt.slice(0,5)}–${e.closesAt.slice(0,5)}`,
        `Từ ${e.effectiveFrom}${e.effectiveTo?' đến '+e.effectiveTo:' · Lặp hằng tuần'}`);
      item.append(button('Dùng để chỉnh',async()=>{
        const form=$('weekly-hours-form');
        form.querySelectorAll('[name=daysOfWeek]').forEach(x=>x.checked=Number(x.value)===e.dayOfWeek);
        form.elements.opensAt.value=e.opensAt;form.elements.closesAt.value=e.closesAt;
        const tomorrow=localDate(new Date(Date.now()+86400000));
        form.elements.effectiveFrom.value=e.effectiveFrom>tomorrow?e.effectiveFrom:tomorrow;
        form.scrollIntoView({block:'center'});
      }));target.append(item);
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
    if(!entries.length){empty(target,'Chưa cấu hình giờ trong khoảng ngày đang xem.');return;}
    for(const e of entries) {
      const r=row(types[e.type],`${format(e.start)} → ${format(e.end)}${e.note?' · '+e.note:''}`);
      r.append(button('Sửa',async()=>{const f=$('hours-form');for(const k of ['id','type','note'])f.elements.namedItem(k).value=e[k]??'';f.elements.start.value=localInput(e.start);f.elements.end.value=localInput(e.end);f.scrollIntoView({block:'center'});}));
      r.append(button('Hủy khoảng',async()=>{await request(`/admin/hours/${e.id}`,'DELETE');notice('Đã hủy khoảng giờ.');await refresh();}));target.append(r);
    }
  }
  function renderTemplates() {
    const target=$('template-history');target.replaceChildren();
    if(!templates.length){empty(target,'Chưa có mẫu ca.');return;}
    for(const t of templates)target.append(row(`${weekdays[t.dayOfWeek]} · ${types[t.type]} ${t.start}–${t.end}`,`${t.effectiveFrom} → ${t.effectiveTo||'Chưa kết thúc'} · ${statuses[t.status]||t.status}`));
  }
  function renderLeaves(entries) {
    const target=$('leaves');target.replaceChildren();
    if(!entries.length){empty(target,'Chưa có đơn xin nghỉ.');return;}
    for(const e of entries) {
      const r=row(`${e.barberName} · ${statuses[e.status]||e.status}`,`${format(e.start,e.timezone)} → ${format(e.end,e.timezone)} (${e.timezone})\n${e.reason}${e.decisionNote?'\nQuyết định: '+e.decisionNote:''}`);
      if(mode==='ADMIN'&&['PENDING','APPROVED'].includes(e.status)) {
        const note=node('input');note.placeholder='Ghi chú quyết định';note.maxLength=1000;note.setAttribute('aria-label',`Ghi chú cho đơn #${e.id}`);r.append(note);
        const decide=async status=>{await request(`/admin/leaves/${e.id}/decision`,'POST',{status,note:note.value});notice('Đã cập nhật đơn nghỉ.');await refresh();};
        if(e.status==='PENDING')r.append(button('Duyệt',()=>decide('APPROVED')),button('Từ chối',()=>decide('REJECTED')));
        r.append(button('Thu hồi',()=>decide('CANCELLED')));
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
    const r=node('div',null,'shift-row');
    for(const key of ['dayOfWeek','type','start','end']) {
      const label=node('label',({dayOfWeek:'Thứ',type:'Loại',start:'Từ giờ',end:'Đến giờ'})[key]);
      const input=node(['dayOfWeek','type'].includes(key)?'select':'input');input.dataset.field=key;input.required=true;
      if(key==='dayOfWeek')for(let i=1;i<=7;i++){const o=node('option',weekdays[i]);o.value=i;input.append(o);}
      else if(key==='type')for(const type of ['WORKING','BREAK']){const o=node('option',types[type]);o.value=type;input.append(o);}
      else input.type='time';
      input.value=value[key];label.append(input);r.append(label);
    }
    const remove=button('Xóa',async()=>r.remove());remove.setAttribute('aria-label','Xóa khoảng ca này');r.append(remove);$('shift-rows').append(r);
  }
  function bindForm(id,action) {
    const f=$(id);if(!f)return;
    f.addEventListener('submit',event=>{event.preventDefault();run(async()=>{await action(formData(f),f);},event.submitter);});
  }
  bindForm('hours-form',async(data,f)=>{if(!branch())throw new Error('Chọn chi nhánh.');const id=data.id;delete data.id;await request('/admin/hours'+(id?'/'+id:''),id?'PUT':'POST',{...data,branchId:branch().id});f.reset();notice('Đã lưu giờ chi nhánh.');await refresh();});
  async function loadCatalog() {
    catalog=await request('/catalog');
    if(mode==='ADMIN')catalog.branches=await request('/admin/branches');
  }
  bindForm('branch-form',async(data)=>{const id=data.id;delete data.id;data.cancellationNoticeMinutes=Number(data.cancellationNoticeMinutes);const saved=await request('/admin/branches'+(id?'/'+id:''),id?'PUT':'POST',data);await loadCatalog();setFilters();$('branch-select').value=saved.id;updateBranch();notice('Đã lưu chi nhánh.');await refresh();});
  bindForm('roster-form',async data=>{
    const barberId=Number($('barber-select').value);if(!barberId)throw new Error('Chọn thợ cần phân ca.');
    const shifts=[...$('shift-rows').children].map(r=>{const result={};r.querySelectorAll('[data-field]').forEach(x=>result[x.dataset.field]=x.value);result.dayOfWeek=Number(result.dayOfWeek);return result;});
    await request('/admin/rosters','POST',{...data,barberId,shifts});$('conflicts').hidden=true;notice('Đã áp dụng mẫu mới và giữ lịch sử cũ.');await refresh();
  });
  bindForm('personal-form',async(data,f)=>{const barberId=Number($('barber-select').value);if(!barberId)throw new Error('Chọn thợ.');await request('/admin/personal','POST',{...data,barberId});f.reset();notice('Đã thêm lịch bận.');await refresh();});
  bindForm('leave-form',async(data,f)=>{await request('/barber/leaves','POST',data);f.reset();notice('Đã gửi đơn. Lịch chưa bị khóa khi đơn đang chờ duyệt.');await refresh();});
  $('add-shift')?.addEventListener('click',()=>addShift());
  $('load-roster')?.addEventListener('click',()=>{
    const date=$('roster-form').elements.effectiveFrom.value;
    const current=templates.filter(t=>t.status==='ACTIVE'&&t.effectiveFrom<=date&&(!t.effectiveTo||t.effectiveTo>=date));
    $('shift-rows').replaceChildren();current.forEach(addShift);
    if(!current.length)notice('Không có mẫu hiệu lực tại ngày đã chọn. Bạn có thể thêm khoảng mới.');
  });
  $('hours-reset')?.addEventListener('click',()=>$('hours-form').reset());
  $('new-branch')?.addEventListener('click',()=>{
    $('branch-form').reset();$('branch-form').elements.id.value='';
    $('branch-status').textContent='Đang nhập chi nhánh mới';$('toggle-branch').disabled=true;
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
    if(mode==='ADMIN')addShift();
    await refresh();
  });
})();
