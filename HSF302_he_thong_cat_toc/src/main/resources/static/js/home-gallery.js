(() => {
  const team = document.querySelector('#home-team');
  if (!team) return;
  const picker = team.querySelector('.team-picker');
  const buttons = [...picker.querySelectorAll('button')];
  const cards = [...team.querySelectorAll('#home-barbers-grid > article')];
  if (!cards.length || cards.length !== buttons.length) return;

  function select(index) {
    buttons.forEach((button, i) => {
      button.setAttribute('aria-pressed', String(i === index));
      cards[i].inert = i !== index;
      cards[i].classList.toggle('is-current', i === index);
    });
  }

  buttons.forEach((button, i) => button.addEventListener('click', () => select(i)));
  select(0);
  picker.hidden = buttons.length === 1;
  team.classList.add('enhanced');
})();
