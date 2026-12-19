(() => {
  'use strict';
  const $=id=>document.getElementById(id);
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
  // Edit portfolio modal
  document.querySelectorAll('.open-edit-photo').forEach(btn => {
    btn.addEventListener('click', () => {
      $('edit-photo-id').value = btn.dataset.id || '';
      $('edit-photo-title').value = btn.dataset.title || '';
      $('edit-photo-caption').value = btn.dataset.caption || '';
      $('edit-portfolio-modal')?.showModal();
    });
  });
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
    if (!pendingRemoveId) return;
    const form = $('remove-photo');
    form.elements.namedItem('id').value = pendingRemoveId;
    form.requestSubmit();
  });
  $('portfolio-list')?.addEventListener('click', event => {
    const button = event.target.closest('button[data-action]');
    if (!button) return;
    const item = button.closest('.portfolio-item');
    const ids = [...$('portfolio-list').children].map(x => x.dataset.id);
    const index = ids.indexOf(item.dataset.id);
    const next = index + (button.dataset.action === 'up' ? -1 : 1);
    if (index < 0 || next < 0 || next >= ids.length) return;
    [ids[index], ids[next]] = [ids[next], ids[index]];
    const form = $('order-photos');
    form.elements.ids.value = ids.join(',');
    form.requestSubmit();
  });
})();
