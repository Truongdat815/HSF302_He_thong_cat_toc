(() => {
  'use strict';
  const api=document.body.dataset.api;
  if (!api) return;
  const $=id=>document.getElementById(id);
  const csrf=document.querySelector('meta[name="csrf-token"]')?.content;
  const csrfHeader=document.querySelector('meta[name="csrf-header"]')?.content;
  let busy=false;
  function notice(message,error=false) {
    const target=$('portal-feedback'); target.hidden=false; target.textContent=message;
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
  bind($('profile-form'),async data=>{await request('/profile','PUT',Object.fromEntries(data));notice('Đã lưu hồ sơ.');});
  bind($('avatar-form'),async(data,form)=>{
    checkedImage(data);const result=await request('/avatar','POST',data);
    $('avatar-image').src=result.avatarUrl;form.reset();notice('Đã cập nhật ảnh đại diện.');
  });
  bind($('portfolio-upload-form'),async data=>{
    const image=checkedImage(data), body=new FormData();
    body.append('metadata',new Blob([JSON.stringify({title:data.get('title'),caption:data.get('caption')})],{type:'application/json'}));
    body.append('image',image);await request('/portfolio','POST',body);reload('Đã thêm ảnh vào portfolio.');
  });
  document.querySelectorAll('.portfolio-edit').forEach(form=>bind(form,async data=>{
    const result=await request('/portfolio/'+form.dataset.id,'PUT',Object.fromEntries(data));
    form.closest('.portfolio-item').querySelector('img').alt=result.title;notice('Đã lưu nội dung ảnh.');
  }));
  $('portfolio-list')?.addEventListener('click',event=>{
    const button=event.target.closest('button[data-action]');if(!button||busy)return;
    const item=button.closest('.portfolio-item');
    if(button.dataset.action==='remove'&&!window.confirm('Gỡ ảnh này khỏi portfolio của bạn?'))return;
    run(async()=>{
      if(button.dataset.action==='remove') {
        await request('/portfolio/'+item.dataset.id,'DELETE');reload('Đã gỡ ảnh khỏi portfolio.');return;
      }
      const ids=[...$('portfolio-list').children].map(x=>Number(x.dataset.id));
      const index=ids.indexOf(Number(item.dataset.id)), next=index+(button.dataset.action==='up'?-1:1);
      if(next<0||next>=ids.length)return;
      [ids[index],ids[next]]=[ids[next],ids[index]];
      await request('/portfolio/order','PUT',{ids});reload('Đã cập nhật thứ tự ảnh.');
    });
  });
  const message=sessionStorage.getItem('barberPortalMessage');
  if(message){sessionStorage.removeItem('barberPortalMessage');notice(message);}
})();
