(() => {
  const dialog = document.getElementById('barber-appointment-dialog');
  if (!dialog?.showModal) return;

  const appointments = Array.from(dialog.querySelectorAll('[data-appointment-source] li'));
  const dialogLinks = dialog.querySelector('[data-appointment-dialog-links]');
  const title = document.getElementById('barber-appointment-dialog-title');
  const message = document.getElementById('barber-appointment-dialog-message');
  const leave = dialog.querySelector('[data-dismiss]');
  const approveDelete = dialog.querySelector('[data-approve-delete]');
  let deleteForm;

  function showDialog(heading, description, blockingAppointments, form) {
    title.textContent = heading;
    message.textContent = description;
    dialogLinks.replaceChildren(...blockingAppointments.map(item => item.cloneNode(true)));
    dialogLinks.hidden = blockingAppointments.length === 0;
    deleteForm = form;
    approveDelete.hidden = !form;
    leave.textContent = form ? 'Hủy' : 'Đóng';
    dialog.showModal();
  }

  leave.addEventListener('click', () => dialog.close());
  approveDelete.addEventListener('click', () => {
    if (deleteForm) deleteForm.submit();
  });

  for (const form of document.querySelectorAll('[data-certification-delete]')) {
    form.addEventListener('submit', event => {
      event.preventDefault();
      if (form.dataset.verified === 'true' && appointments.length) {
        showDialog('Chưa thể xóa chứng nhận',
          'Chứng nhận đã duyệt đang được bảo vệ vì thợ còn ' + appointments.length + ' đơn chưa kết thúc.',
          appointments, null);
        return;
      }
      showDialog('Xóa chứng nhận?',
        'Bạn sắp xóa chứng nhận “' + form.dataset.certificateName + '” khỏi hồ sơ thợ.',
        [], form);
    });
  }

  const certificateConflict = document.querySelector('[data-certificate-conflict-title]');
  if (certificateConflict) {
    const conflicts = Array.from(certificateConflict.querySelectorAll('.barber-appointment-links li'));
    const summary = certificateConflict.querySelector('.barber-appointment-title').textContent;
    showDialog(certificateConflict.dataset.certificateConflictTitle,
      summary + ' Thợ còn ' + conflicts.length + ' đơn chưa kết thúc.', conflicts, null);
    dialog.addEventListener('close', () => certificateConflict.focus(), {once: true});
  }

  const profileForm = document.querySelector('[data-barber-edit]');
  profileForm?.addEventListener('submit', event => {
    const removals = Array.from(profileForm.querySelectorAll('input[data-assigned]:not(:checked)'));
    if (!removals.length) return;

    const removingSpecialty = removals.some(input => input.dataset.assigned === 'specialty');
    const removedServices = new Set(removals.filter(input => input.dataset.assigned === 'service').map(input => input.value));
    const conflicts = removingSpecialty ? appointments : appointments.filter(item =>
      item.dataset.serviceIds.split(',').some(id => removedServices.has(id)));
    if (!conflicts.length) return;

    event.preventDefault();
    showDialog(removingSpecialty ? 'Chưa thể gỡ chuyên môn' : 'Chưa thể gỡ dịch vụ',
      'Thợ còn ' + conflicts.length + ' đơn chưa kết thúc. Mở mã đơn để xem phân công hiện tại.',
      conflicts, null);
  });
})();
