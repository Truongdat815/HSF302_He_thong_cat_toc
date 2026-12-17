(() => {
  'use strict';
  const api=document.body.dataset.api;
  if (!api) return;
  const $=id=>document.getElementById(id);
  const csrf=document.querySelector('meta[name="csrf-token"]')?.content;
  const csrfHeader=document.querySelector('meta[name="csrf-header"]')?.content;
  let busy=false;
  function notice(message,error=false) {
    if (typeof window.showToast === 'function') {
      window.showToast(message, error ? 'error' : 'success');
      return;
    }
    const target=$('portal-feedback');
    if (!target) return;
    target.hidden=false; target.textContent=message;
    target.classList.toggle('error',error); target.scrollIntoView({block:'nearest'});
  }
  async function request(path,method,body) {
    const multipart=body instanceof FormData;
    const headers=multipart?{}:{'Content-Type':'application/json'};
    if(csrf && csrfHeader) headers[csrfHeader]=csrf;
    const response=await fetch(api+path,{method,credentials:'same-origin',headers,
      body:body===undefined?undefined:multipart?body:JSON.stringify(body)});
    const text=await response.text(); let data=null;
    try {data=text?JSON.parse(text):null;} catch { /* Handle non-JSON errors without rendering server HTML. */ }
    if(!response.ok) throw new Error(data?.message || (response.status===401?'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.':response.status===403?'Phiên làm việc không hợp lệ hoặc bạn không có quyền. Hãy tải lại trang.':response.status===413?'Ảnh không được vượt quá 5 MB.':'Không thể lưu thay đổi. Vui lòng thử lại.'));
    return data;
  }
  async function run(action) {
    if(busy)return;
    busy=true;
    const buttons=[...document.querySelectorAll('button')].map(button=>({button,disabled:button.disabled}));
    buttons.forEach(x=>x.button.disabled=true);
    try {await action();} catch(error) {notice(error.message,true);} finally {
      busy=false;buttons.forEach(x=>x.button.disabled=x.disabled);
    }
  }
  function bind(form,action) {form?.addEventListener('submit',event=>{event.preventDefault();run(()=>action(new FormData(form),form));});}
  function checkedImage(data) {
    const image=data.get('image');
    if(!(image instanceof File)||!image.size)throw new Error('Vui lòng chọn ảnh.');
    if(image.size>5*1024*1024)throw new Error('Ảnh không được vượt quá 5 MB.');
    if(!['image/jpeg','image/png','image/webp'].includes(image.type))throw new Error('Chọn ảnh JPG, PNG hoặc WebP.');
    return image;
  }
  function reload(message) {sessionStorage.setItem('barberPortalMessage',message);window.location.reload();}

  // Modal helpers
  document.querySelectorAll('[data-close-modal]').forEach(btn => {
    btn.addEventListener('click', () => $(btn.dataset.closeModal)?.close());
  });
  document.querySelectorAll('dialog').forEach(dlg => {
    dlg.addEventListener('click', e => { if (e.target === dlg) dlg.close(); });
  });
  $('open-edit-profile')?.addEventListener('click', () => $('edit-profile-modal')?.showModal());
  $('open-edit-avatar')?.addEventListener('click', () => $('edit-avatar-modal')?.showModal());
  $('open-upload-portfolio')?.addEventListener('click', () => $('upload-portfolio-modal')?.showModal());

  $('open-cancel-overdue')?.addEventListener('click', () => $('cancel-overdue').showModal());

  // Use the server's remaining time so a tab left open switches to cancellation at the deadline.
  const endWait = Number($('task-actions')?.dataset.endWaitMs);
  if (endWait >= 0 && endWait <= 2147483647) {
    const deadline = Date.now() + endWait;
    window.setTimeout(() => window.location.reload(), endWait);
    window.addEventListener('pageshow', event => {
      if (event.persisted && Date.now() >= deadline) window.location.reload();
    });
  }
  const startForm=$('task-start-form');
  if(startForm) {
    const wait=Number(startForm.dataset.waitMs);
    if(wait>0 && wait<=2147483647) {
      const timer=window.setTimeout(()=>{
        $('task-start-wait').hidden=true;
        if(startForm.dataset.paymentBlocked!=='true') startForm.querySelector('button').disabled=false;
      },wait);
      window.addEventListener('pagehide',()=>window.clearTimeout(timer),{once:true});
    }
  }
  bind(startForm,async(data,form)=>{
    await request('/appointments/'+form.dataset.id+'/start','POST');reload('Đã bắt đầu phục vụ.');
  });
  bind($('task-complete-form'),async(data,form)=>{
    await request('/appointments/'+form.dataset.id+'/complete','POST',{note:data.get('note')});reload('Đã hoàn thành công việc.');
  });
  bind($('profile-form'),async data=>{
    await request('/profile','PUT',Object.fromEntries(data));
    $('edit-profile-modal')?.close();
    reload('Đã lưu hồ sơ.');
  });
  bind($('avatar-form'),async(data,form)=>{
    checkedImage(data);const result=await request('/avatar','POST',data);
    $('avatar-image').src=result.avatarUrl;form.reset();
    $('edit-avatar-modal')?.close();
    notice('Đã đổi ảnh đại diện.');
  });
  bind($('portfolio-upload-form'),async data=>{
    const image=checkedImage(data), body=new FormData();
    body.append('metadata',new Blob([JSON.stringify({title:data.get('title'),caption:data.get('caption')})],{type:'application/json'}));
    body.append('image',image);await request('/portfolio','POST',body);
    $('upload-portfolio-modal')?.close();
    reload('Đã thêm ảnh. Quản lý sẽ duyệt trước khi khách thấy.');
  });

  // Edit portfolio modal
  document.querySelectorAll('.open-edit-photo').forEach(btn => {
    btn.addEventListener('click', () => {
      $('edit-photo-id').value = btn.dataset.id || '';
      $('edit-photo-title').value = btn.dataset.title || '';
      $('edit-photo-caption').value = btn.dataset.caption || '';
      $('edit-portfolio-modal')?.showModal();
    });
  });
  bind($('portfolio-edit-modal-form'), async data => {
    const id = data.get('id');
    await request('/portfolio/' + id, 'PUT', { title: data.get('title'), caption: data.get('caption') });
    $('edit-portfolio-modal')?.close();
    reload('Đã lưu thay đổi.');
  });

  // Legacy inline portfolio edit support (if any)
  document.querySelectorAll('.portfolio-edit').forEach(form=>bind(form,async data=>{
    const result=await request('/portfolio/'+form.dataset.id,'PUT',Object.fromEntries(data));
    form.closest('.portfolio-item').querySelector('img').alt=result.title;notice('Đã lưu nội dung ảnh.');
  }));

  // Confirm remove photo modal
  let pendingRemoveId = null;
  document.querySelectorAll('.open-remove-photo').forEach(btn => {
    btn.addEventListener('click', () => {
      pendingRemoveId = btn.dataset.id;
      const title = btn.dataset.title || 'này';
      $('confirm-remove-photo-message').textContent = 'Khách sẽ không còn thấy ảnh "' + title + '" trên trang của bạn.';
      $('confirm-remove-photo-modal')?.showModal();
    });
  });
  $('confirm-remove-photo-submit')?.addEventListener('click', () => {
    if (!pendingRemoveId || busy) return;
    const idToDelete = pendingRemoveId;
    $('confirm-remove-photo-modal')?.close();
    run(async () => {
      await request('/portfolio/' + idToDelete, 'DELETE');
      reload('Đã gỡ ảnh.');
    });
  });

  // Reorder portfolio items
  $('portfolio-list')?.addEventListener('click',event=>{
    const button=event.target.closest('button[data-action]');if(!button||busy)return;
    const item=button.closest('.portfolio-item');
    if(button.dataset.action==='remove'&&!window.confirm('Gỡ ảnh này khỏi trang của bạn?'))return;
    run(async()=>{
      if(button.dataset.action==='remove') {
        await request('/portfolio/'+item.dataset.id,'DELETE');reload('Đã gỡ ảnh.');return;
      }
      const ids=[...$('portfolio-list').children].map(x=>Number(x.dataset.id));
      const index=ids.indexOf(Number(item.dataset.id)), next=index+(button.dataset.action==='up'?-1:1);
      if(next<0||next>=ids.length)return;
      [ids[index],ids[next]]=[ids[next],ids[index]];
      await request('/portfolio/order','PUT',{ids});reload('Đã sắp xếp lại ảnh.');
    });
  });
  const message=sessionStorage.getItem('barberPortalMessage');
  if(message){sessionStorage.removeItem('barberPortalMessage');notice(message);}
})();
