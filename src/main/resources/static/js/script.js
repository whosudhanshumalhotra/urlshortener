const $ = id => document.getElementById(id);
const load = () => { try { return JSON.parse(localStorage.getItem('links')) || []; } catch { return []; } };
const save = links => localStorage.setItem('links', JSON.stringify(links));

// textContent everywhere: user data is never parsed as HTML (prevents XSS)
function el(tag, text, props = {}) {
  return Object.assign(document.createElement(tag), { textContent: text }, props);
}

function show(text, isError, href) {
  $('message').className = isError ? 'error' : '';
  $('message').replaceChildren(text);
  if (!href) return;

  const copy = el('button', 'Copy', { type: 'button', onclick: async () => {
      try {
        await navigator.clipboard.writeText(href);
        copy.textContent = 'Copied!';
      } catch {
        copy.textContent = 'Copy failed';
      }
    } });
  $('message').append(el('a', href, { href, target: '_blank' }), ' ', copy);

  if (navigator.share) {
    const share = el('button', 'Share', { type: 'button',
      onclick: () => navigator.share({ url: href }).catch(() => {}) });
    $('message').append(' ', share);
  }
}

$('form').addEventListener('submit', async event => {
  event.preventDefault();
  const expires = $('expires').value;
  try {
    const response = await fetch('/api/v1/urls/shorten', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        originalUrl: $('url').value,
        customAlias: $('alias').value,
        expiresAt: expires ? new Date(expires).toISOString() : null
      })
    });
    const data = await response.json();
    if (!response.ok) return show(data.detail || 'Could not shorten that URL', true);
    save([{ code: data.code, token: data.deleteToken }, ...load()]);
    show('Created: ', false, data.shortUrl);
    $('form').reset();
    render();
  } catch {
    show('Cannot reach the server', true);
  }
});

async function remove(link) {
  if (!confirm('Delete this link?')) return;
  const response = await fetch(`/api/v1/urls/${link.code}`, {
    method: 'DELETE', headers: { 'X-Delete-Token': link.token }
  });
  if (!response.ok && response.status !== 404) return show('Delete failed', true);
  save(load().filter(l => l.code !== link.code));
  render();
}

let latest = 0;
async function render() {
  const run = ++latest;
  const rows = await Promise.all(load().map(async link => {
    const response = await fetch(`/api/v1/urls/analytics/${link.code}`).catch(() => null);
    if (!response?.ok) return null;
    const s = await response.json();
    const expiry = !s.expiresAt ? 'Never'
      : new Date(s.expiresAt) < new Date() ? 'Expired' : new Date(s.expiresAt).toLocaleString();
    const short = el('td', '');
    short.append(el('a', s.code, { href: `/${s.code}`, target: '_blank' }));
    const action = el('td', '');
    action.append(el('button', 'Delete', { type: 'button', onclick: () => remove(link) }));
    const row = el('tr', '');
    row.append(short, el('td', s.originalUrl, { title: s.originalUrl }), el('td', s.clickCount), el('td', expiry), action);
    return row;
  }));
  if (run === latest) $('rows').replaceChildren(...rows.filter(Boolean));
}

$('refresh').addEventListener('click', render);
render();
