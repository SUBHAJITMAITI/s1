const list = document.getElementById('list');
fetch('/api/projects')
  .then(r => { if (!r.ok) throw new Error(); return r.json(); })
  .then(items => {
    list.replaceChildren(...items.map(p => {
      const el = document.createElement('article');
      const h = document.createElement('h3'), d = document.createElement('p');
      h.textContent = p.name; d.textContent = p.about;
      el.append(h, d);
      return el;
    }));
  })
  .catch(() => list.textContent = 'Could not load projects. Start the Java server and refresh.');

const form = document.getElementById('form'), status = document.getElementById('status');
form.addEventListener('submit', async e => {
  e.preventDefault();
  status.textContent = 'Sending…';
  try {
    const r = await fetch('/api/contact', { method: 'POST', body: new URLSearchParams(new FormData(form)) });
    status.textContent = await r.text();
    if (r.ok) form.reset();
  } catch {
    status.textContent = 'Could not send. Check your connection and try again.';
  }
});
