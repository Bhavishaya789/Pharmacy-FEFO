// Pharmacy FEFO front end: plain JavaScript, talks to the servlets with fetch().
// URLs have no leading slash, so the app works under any context path.

// `$` is a short helper that finds an HTML element by its id.
const $ = (id) => document.getElementById(id);
// `esc` makes text safe for HTML by replacing & < > " ' with codes (prevents broken pages and
// script injection).
const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
// `inr` formats a number as rupees with the rupee sign, Indian digit grouping and 2 decimals.
const inr = (n) => '\u20B9' + Number(n).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
// `state` is the app's memory: loaded medicines and batches, the chosen filter and the cart.
const state = { medicines: [], batches: [], filter: 'ALL', cart: [] };

// ---------- talking to the servlets ----------
// `api(url, body)`: the one function used for every request to the servlets.
async function api(url, body) {
  // If a `body` is given, build a POST request with form-style data; otherwise use a normal GET.
  const options = body ? { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' }, body: new URLSearchParams(body) } : {};
  // Sends the request and waits for the reply.
  const res = await fetch(url, options);
  // Reads the reply as JSON.
  const data = await res.json();
  // If the server answered with an error status, throw an Error using the servlet's "error"
  // message.
  if (!res.ok) throw new Error(data.error || 'Request failed');
  // Returns the data to the caller.
  return data;
}

// `toast(text, isError)`: shows a small pop-up message.
function toast(text, isError) {
  // Creates a new `div` element.
  const t = document.createElement('div');
  // Gives it the class `toast` (plus `err` for errors, which gives a red border).
  t.className = 'toast' + (isError ? ' err' : '');
  // Sets the message text.
  t.textContent = text;
  // Adds the toast to the `#toasts` area on the page.
  $('toasts').appendChild(t);
  // After 4.2 seconds, starts the fade-out and removes the toast 0.4 seconds later.
  setTimeout(() => { t.classList.add('out'); setTimeout(() => t.remove(), 400); }, 4200);
}

// run an async action and show any error as a toast
// `safe(fn)`: runs an action and shows any error as a toast instead of breaking the page.
async function safe(fn) {
  // Tries the action; on error calls `toast` with the error message.
  try { return await fn(); } catch (e) { toast(e.message, true); }
}

// ---------- small render helpers ----------
// `table(el, columns, rows, emptyText)`: fills a table element with data.
function table(el, columns, rows, emptyText) {
  // If there are no rows, shows one "empty" row with a message and stops.
  if (!rows.length) { el.innerHTML = `<tbody><tr><td class="empty">${emptyText || 'Nothing to show'}</td></tr></tbody>`; return; }
  // Builds the table header: one `th` per column (right-aligned if it is a number column).
  el.innerHTML = '<thead><tr>' + columns.map((c) => `<th class="${c.num ? 'num' : ''}">${c.title}</th>`).join('') + '</tr></thead><tbody>'
    // Builds the body: one `tr` per row (with an animation delay) and one `td` per column, using
    // the column's `fmt` function or the plain value (escaped).
    + rows.map((r, i) => `<tr style="--i:${Math.min(i, 20)}">` + columns.map((c) => `<td class="${c.num ? 'num' : ''}">${c.fmt ? c.fmt(r) : esc(r[c.key])}</td>`).join('') + '</tr>').join('')
    // Closes the table body.
    + '</tbody>';
}
// `fillSelect(el, rows, valueKey, labelFn)`: fills a dropdown with options.
function fillSelect(el, rows, valueKey, labelFn) {
  // Creates one `option` per row: its value is the id and its label comes from `labelFn`.
  el.innerHTML = rows.map((r) => `<option value="${esc(r[valueKey])}">${esc(labelFn(r))}</option>`).join('');
}
// `countUp(el, target, isMoney)`: animates a number counting up from 0.
function countUp(el, target, isMoney) {
  // Remembers the start time and a duration of 1.1 seconds.
  const start = performance.now(), dur = 1100;
  // `tick` runs on every animation frame.
  const tick = (now) => {
    // Calculates progress `p` (0 to 1) and eases the value `v` so it slows down at the end.
    const p = Math.min((now - start) / dur, 1), v = target * (1 - Math.pow(1 - p, 3));
    // Writes the current number into the element (as rupees if it is money).
    el.textContent = isMoney ? inr(v) : Math.round(v).toLocaleString('en-IN');
    // If not finished, asks the browser for the next frame.
    if (p < 1) requestAnimationFrame(tick);
  };
  // Starts the animation.
  requestAnimationFrame(tick);
}
// `badge(status)`: returns the HTML of a coloured status label (the class name equals the status).
const badge = (status) => `<span class="badge ${status}">${status}</span>`;

// ---------- navigation ----------
// `loaders` links each page name to the function that loads that page's data.
const loaders = { dashboard: loadDashboard, inventory: loadInventory, dispense: loadDispense, expiry: loadExpiry, receive: loadReceive, reports: loadReports };

// `moveIndicator()`: moves the sliding amber highlight under the active tab.
function moveIndicator() {
  // Finds the active tab button and the indicator element.
  const on = document.querySelector('.tabs button.on'), ind = $('tabInd');
  // Makes the indicator as wide as the active tab.
  ind.style.width = on.offsetWidth + 'px';
  // Moves it horizontally to the tab's position.
  ind.style.transform = `translateX(${on.offsetLeft}px)`;
}
// `show(name)`: switches to a page.
function show(name) {
  // If the name is unknown, falls back to the dashboard.
  if (!loaders[name]) name = 'dashboard';
  // Marks only the matching tab button as active (`on`).
  document.querySelectorAll('.tabs button').forEach((b) => b.classList.toggle('on', b.dataset.view === name));
  // Shows only the matching section (`active`) and hides the others.
  document.querySelectorAll('.view').forEach((v) => v.classList.toggle('active', v.id === 'view-' + name));
  // Moves the indicator under the new tab.
  moveIndicator();
  // Scrolls smoothly to the top of the page.
  window.scrollTo({ top: 0, behavior: 'smooth' });
  // Loads the data for that page (errors shown by `safe`).
  safe(loaders[name]);
}
// When a tab is clicked, puts its name in the URL hash (for example `#inventory`).
document.querySelectorAll('.tabs button').forEach((b) => b.addEventListener('click', () => { location.hash = b.dataset.view; }));
// When the hash changes, shows the matching page (this also makes the browser Back button work).
window.addEventListener('hashchange', () => show(location.hash.slice(1)));
// When the window is resized, moves the indicator again so it stays aligned.
window.addEventListener('resize', moveIndicator);

// ---------- dashboard ----------
// `loadDashboard()`: loads and draws the dashboard.
async function loadDashboard() {
  // Asks the dashboard and medicines servlets at the same time and waits for both.
  const [s, meds] = await Promise.all([api('api/dashboard'), api('api/medicines')]);
  // Counts medicines whose usable stock is below their reorder level.
  const reorder = meds.filter((m) => Number(m.usable_stock) < Number(m.reorder_level)).length;
  // Starts the list of six statistic cards.
  const cards = [
    // Cards 1 and 2: medicines and usable units (green).
    ['Medicines', s.medicines, '', 'good'], ['Usable units', s.usable_units, '', 'good'],
    // Cards 3 and 4: expiring in 30 days (amber) and expired batches (red).
    ['Expiring in 30 days', s.expiring_soon, '', 'warn'], ['Expired batches', s.expired_batches, '', 'bad'],
    // Cards 5 and 6: needs reorder (amber) and revenue (green, shown as money).
    ['Needs reorder', reorder, '', 'warn'], ['Revenue', s.revenue, 'money', 'good'],
  ];
  // Writes the six stat cards into the page, each with a label and a value starting at 0.
  $('stats').innerHTML = cards.map((c, i) => `<div class="stat ${c[3]}" style="--i:${i}"><div class="label">${c[0]}</div><div class="value" data-to="${c[1]}" data-money="${c[2]}">0</div></div>`).join('');
  // Starts the count-up animation for every value.
  document.querySelectorAll('#stats .value').forEach((el) => countUp(el, Number(el.dataset.to), el.dataset.money === 'money'));

  // the stock board is drawn on the server by board.jsp; fetch it again so it always shows the latest stock
  // Fetches board.jsp (the server-built HTML rows of the Stock board); the date makes the URL new
  // each time and no-store stops the browser from reusing an old copy.
  const boardHtml = await (await fetch('board.jsp?t=' + Date.now(), { cache: 'no-store' })).text();
  // Puts those rows into the Stock board, so it always shows the latest stock.
  $('board').innerHTML = boardHtml;
  // After a short delay sets each bar's width so the CSS transition animates it.
  requestAnimationFrame(() => setTimeout(() => document.querySelectorAll('.tank i').forEach((i) => { i.style.width = i.dataset.w + '%'; }), 80));
}
// When "Reset demo data" is clicked...
$('resetBtn').addEventListener('click', () => safe(async () => {
  // ...asks for confirmation and stops if the user cancels.
  if (!confirm('Delete all sales and restore the original demo data?')) return;
  // ...calls the reset servlet.
  await api('api/reset', {});
  // ...shows a success toast.
  toast('Demo data restored');
  // ...reloads the dashboard.
  loadDashboard();
}));

// ---------- inventory ----------
// `loadInventory()`: loads the data for the Inventory page.
async function loadInventory() {
  // Loads medicines and batches at the same time and stores them in `state`.
  [state.medicines, state.batches] = await Promise.all([api('api/medicines'), api('api/batches')]);
  // Remembers the currently chosen medicine in the dropdown.
  const sel = $('invMedicine'), keep = sel.value;
  // Fills the dropdown with "All medicines" plus every medicine.
  sel.innerHTML = '<option value="">All medicines</option>' + state.medicines.map((m) => `<option value="${m.medicine_id}">${esc(m.medicine_name)}</option>`).join('');
  // Restores the earlier selection.
  sel.value = keep;
  // Draws the table.
  drawInventory();
}
// `drawInventory()`: draws the batch table with the current filters.
function drawInventory() {
  // Reads the medicine chosen in the dropdown.
  const med = $('invMedicine').value;
  // Keeps only batches that match the chosen medicine and the chosen status chip.
  const rows = state.batches.filter((b) => (!med || String(b.medicine_id) === med) && (state.filter === 'ALL' || b.expiry_status === state.filter));
  // Calls `table()` with the columns below.
  table($('invTable'), [
    // Columns: Batch, Medicine, Supplier.
    { title: 'Batch', fmt: (r) => `<b>${esc(r.batch_no)}</b>` }, { title: 'Medicine', key: 'medicine_name' }, { title: 'Supplier', key: 'supplier_name' },
    // Column: Expiry date.
    { title: 'Expiry', key: 'expiry_date' },
    // Column: Life left, with a coloured bar (days left out of 365) and the text "expired" or "N
    // d".
    { title: 'Life left', fmt: (r) => `<span class="life ${r.expiry_status}"><i style="width:${Math.max(4, Math.min(100, (r.days_left / 365) * 100))}%"></i></span>${r.days_left < 0 ? 'expired' : r.days_left + ' d'}` },
    // Columns: Available (available / received) and Status (badge).
    { title: 'Available', num: true, fmt: (r) => `${r.qty_available} / ${r.qty_received}` }, { title: 'Status', fmt: (r) => badge(r.expiry_status) },
  // Passes the filtered rows and the empty-table message.
  ], rows, 'No batches match this filter');
}
// When another medicine is chosen, redraw the table.
$('invMedicine').addEventListener('change', drawInventory);
// When a filter chip is clicked...
$('invChips').addEventListener('click', (e) => {
  // ...ignore clicks that were not on a chip.
  if (!e.target.dataset.f) return;
  // ...remember the chosen filter.
  state.filter = e.target.dataset.f;
  // ...highlight the clicked chip and un-highlight the others.
  document.querySelectorAll('#invChips .chip').forEach((c) => c.classList.toggle('on', c === e.target));
  // ...redraw the table.
  drawInventory();
});

// ---------- dispense ----------
// `loadDispense()`: loads data for the Dispense page.
async function loadDispense() {
  // Loads customers and medicines at the same time.
  const [customers, meds] = await Promise.all([api('api/customers'), api('api/medicines')]);
  // Stores the medicines in `state` (used when adding to the cart).
  state.medicines = meds;
  // Remembers the customer currently selected.
  const keep = $('dCustomer').value;
  // Fills the customer dropdown ("Name (phone)").
  fillSelect($('dCustomer'), customers, 'customer_id', (c) => `${c.customer_name} (${c.phone})`);
  // Restores the earlier selection if there was one.
  if (keep) $('dCustomer').value = keep;
  // Fills the medicine dropdown (name, stock and price).
  fillSelect($('dMedicine'), meds, 'medicine_id', (m) => `${m.medicine_name}  |  ${m.usable_stock} in stock  |  ${inr(m.unit_price)}`);
  // Shows the FEFO batch order for the selected medicine.
  showFefoOrder();
  // Draws the cart.
  drawCart();
}
// `showFefoOrder()`: shows which batch will be sold first.
async function showFefoOrder() {
  // Reads the selected medicine id.
  const id = $('dMedicine').value;
  // Stops if there is none.
  if (!id) return;
  // Asks the dispense servlet (GET) for the usable batches in FEFO order.
  const rows = await api('api/dispense?medicine_id=' + id);
  // Writes the chips into the page: if there are rows...
  $('fefoPreview').innerHTML = rows.length
    // ...one chip per batch; the first one has the "SOLD FIRST" tag; each shows batch number,
    // units and days left.
    ? rows.map((r, i) => `<div class="fefo-chip" style="--i:${i}">${i === 0 ? '<span class="tag">SOLD FIRST</span>' : ''}<b>${esc(r.batch_no)}</b><span>${r.qty_available} units</span><small>${r.days_left} days left</small></div>`).join('')
    // ...otherwise a message that there are no usable batches.
    : '<span class="muted small">No usable batches for this medicine.</span>';
}
// When the medicine changes, update the FEFO chips.
$('dMedicine').addEventListener('change', () => safe(showFefoOrder));
// When "+ New" is clicked, show or hide the new-customer mini form.
$('newCustToggle').addEventListener('click', () => { $('newCust').hidden = !$('newCust').hidden; });
// When "Save customer" is clicked...
$('ncSave').addEventListener('click', () => safe(async () => {
  // ...sends the new customer to the servlet and keeps the returned id.
  const r = await api('api/customers', { customer_name: $('ncName').value, phone: $('ncPhone').value });
  // ...shows a success toast.
  toast('Customer added');
  // ...clears the inputs and hides the mini form.
  $('ncName').value = ''; $('ncPhone').value = ''; $('newCust').hidden = true;
  // ...reloads the customer list.
  await loadDispense();
  // ...selects the new customer in the dropdown.
  $('dCustomer').value = r.customer_id;
}));

// `drawCart()`: draws the cart and the total.
function drawCart() {
  // Writes the cart list: if the cart has items...
  $('cartList').innerHTML = state.cart.length
    // ...one row per item with name, quantity, price and a remove (x) button.
    ? state.cart.map((c, i) => `<li><span><b>${esc(c.name)}</b> &times; ${c.qty}</span><span>${inr(c.qty * c.price)} <button data-i="${i}" title="Remove">&times;</button></span></li>`).join('')
    // ...otherwise "The cart is empty."
    : '<li class="muted">The cart is empty.</li>';
  // Calculates the estimated total (quantity x price) and shows it.
  $('cartTotal').textContent = inr(state.cart.reduce((sum, c) => sum + c.qty * c.price, 0));
}
// When "Add to cart" is clicked...
$('addCart').addEventListener('click', () => {
  // ...finds the selected medicine in `state.medicines`.
  const m = state.medicines.find((x) => String(x.medicine_id) === $('dMedicine').value);
  // ...reads the quantity as a whole number.
  const qty = parseInt($('dQty').value, 10);
  // ...shows an error toast and stops if there is no medicine or the quantity is not above 0.
  if (!m || !(qty > 0)) return toast('Choose a medicine and a quantity above zero', true);
  // ...checks if the medicine is already in the cart.
  const same = state.cart.find((c) => c.id === m.medicine_id);
  // ...if yes, adds to its quantity; otherwise adds a new cart item.
  if (same) same.qty += qty; else state.cart.push({ id: m.medicine_id, name: m.medicine_name, price: Number(m.unit_price), qty });
  // ...redraws the cart.
  drawCart();
});
// When something inside the cart list is clicked...
$('cartList').addEventListener('click', (e) => {
  // ...ignore it unless it was a remove button.
  if (e.target.dataset.i === undefined) return;
  // ...remove that item from the cart.
  state.cart.splice(Number(e.target.dataset.i), 1);
  // ...redraw the cart.
  drawCart();
});
// When "Dispense (FEFO)" is clicked...
$('dispenseBtn').addEventListener('click', () => safe(async () => {
  // ...shows an error toast and stops if the cart is empty.
  if (!state.cart.length) return toast('Add something to the cart first', true);
  // ...sends the sale to the dispense servlet (POST) and waits for the bill.
  const bill = await api('api/dispense', {
    // ...sends the selected customer id.
    customer_id: $('dCustomer').value,
    // ...sends the cart as text "medicineId:quantity,medicineId:quantity" (what DispenseServlet
    // expects).
    items: state.cart.map((c) => c.id + ':' + c.qty).join(','),
  });
  // Empties the cart.
  state.cart = [];
  // Finds the bill box.
  const box = $('bill');
  // Makes it visible.
  box.hidden = false;
  // Writes the bill heading and an empty table into it...
  // ...and the grand total row...
  // ...and a link that opens the printable bill (receipt.jsp) for this sale in a new tab.
  box.innerHTML = `<h3>Bill #${bill.sale_id}: dispensed in FEFO order</h3><div class="table-card"><table id="billTable"></table></div>
    <div class="grand"><span>Total</span><strong>${inr(bill.total)}</strong></div>
    <p class="center"><a class="btn ghost small" href="receipt.jsp?sale_id=${bill.sale_id}" target="_blank">Open printable bill (JSP)</a></p>`;
  // Fills the bill table...
  table($('billTable'), [
    // ...Medicine and Batch used columns...
    { title: 'Medicine', key: 'medicine_name' }, { title: 'Batch used', fmt: (r) => `<b>${esc(r.batch_no)}</b>` },
    // ...Expiry and Qty columns...
    { title: 'Expiry', key: 'expiry_date' }, { title: 'Qty', num: true, key: 'quantity' },
    // ...Price and Line total columns...
    { title: 'Price', num: true, fmt: (r) => inr(r.unit_price) }, { title: 'Line total', num: true, fmt: (r) => inr(r.line_total) },
  // ...using the lines returned by the servlet.
  ], bill.lines);
  // Scrolls smoothly to the bill.
  box.scrollIntoView({ behavior: 'smooth', block: 'center' });
  // Shows a "Sale completed" toast.
  toast('Sale completed');
  // Reloads the page data so stock numbers are up to date.
  loadDispense();
}));

// ---------- expiry ----------
// `loadExpiry()`: loads the Expiry page.
async function loadExpiry() {
  // Asks the expiry servlet for both lists.
  const d = await api('api/expiry');
  // Draws the "expiring" table.
  table($('expiringTable'), [
    // Columns: Batch, Medicine, Supplier.
    { title: 'Batch', fmt: (r) => `<b>${esc(r.batch_no)}</b>` }, { title: 'Medicine', key: 'medicine_name' }, { title: 'Supplier', key: 'supplier_name' },
    // Columns: Expiry and Days left (amber badge).
    { title: 'Expiry', key: 'expiry_date' }, { title: 'Days left', num: true, fmt: (r) => `<span class="badge EXPIRING">${r.days_left} d</span>` },
    // Columns: Units and Value at risk.
    { title: 'Units', num: true, key: 'qty_available' }, { title: 'Value at risk', num: true, fmt: (r) => inr(r.value_at_risk) },
  // Uses the `expiring` list and a message for an empty list.
  ], d.expiring, 'Nothing is about to expire');
  // Draws the "expired" table.
  table($('expiredTable'), [
    // Columns: Batch, Medicine, Expired on.
    { title: 'Batch', fmt: (r) => `<b>${esc(r.batch_no)}</b>` }, { title: 'Medicine', key: 'medicine_name' }, { title: 'Expired on', key: 'expiry_date' },
    // Columns: Days ago, Units, Loss.
    { title: 'Days ago', num: true, key: 'days_expired' }, { title: 'Units', num: true, key: 'qty_available' }, { title: 'Loss', num: true, fmt: (r) => inr(r.loss_value) },
  // Uses the `expired` list and a message for an empty list.
  ], d.expired, 'No expired stock on the shelf');
}
// When "Write off expired stock" is clicked...
$('writeOff').addEventListener('click', () => safe(async () => {
  // ...asks for confirmation and stops if cancelled.
  if (!confirm('Set the quantity of every expired batch to zero?')) return;
  // ...calls the expiry servlet (POST) to set expired stock to zero.
  const r = await api('api/expiry', {});
  // ...shows how many batches were written off.
  toast(r.written_off + ' expired batch(es) written off');
  // ...reloads the tables.
  loadExpiry();
}));

// ---------- receive ----------
// `loadReceive()`: loads the dropdowns of the Receive page.
async function loadReceive() {
  // Loads medicines and suppliers at the same time.
  const [meds, suppliers] = await Promise.all([api('api/medicines'), api('api/suppliers')]);
  // Fills the medicine dropdown.
  fillSelect($('rMedicine'), meds, 'medicine_id', (m) => m.medicine_name);
  // Fills the supplier dropdown ("Name (city)").
  fillSelect($('rSupplier'), suppliers, 'supplier_id', (s) => `${s.supplier_name} (${s.city})`);
  // Sets the date rules of the New batch form every time the Receive page opens or after the form
  // is cleared.
  setBatchDates();
}
// Date rules of the "New batch" form: received today, expiry at least 10 days later
// isoDate(): turns a date into the text YYYY-MM-DD in the local time zone (the format a date input
// understands).
function isoDate(d) { return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10); }
// setBatchDates(): applies the date rules of the New batch form.
function setBatchDates() {
  // Gets today and a second date that will become today + 10 days.
  const f = $('receiveForm'), today = new Date(), minExpiry = new Date();
  // Moves the second date forward by 10 days.
  minExpiry.setDate(today.getDate() + 10);
  // Selects today automatically in the Manufactured field.
  f.mfg_date.value = isoDate(today);       // today is selected automatically
  // Does not allow a manufacturing date after today.
  f.mfg_date.max = isoDate(today);         // cannot be manufactured in the future
  // Does not allow an expiry date before today + 10 days.
  f.expiry_date.min = isoDate(minExpiry);  // earliest allowed expiry: today + 10 days
  // If an expiry date typed earlier is now too early, clear it.
  if (f.expiry_date.value && f.expiry_date.value < f.expiry_date.min) f.expiry_date.value = '';
}
// `formData(form)`: turns the form's fields into a simple object.
function formData(form) { return Object.fromEntries(new FormData(form)); }
// When the "New batch" form is submitted...
$('receiveForm').addEventListener('submit', (e) => {
  // ...stops the browser's normal page reload.
  e.preventDefault();
  // ...sends the form to the batch servlet, shows a toast, clears the form and reloads the
  // dropdowns.
  safe(async () => { await api('api/batches', formData(e.target)); toast('Batch received'); e.target.reset(); loadReceive(); });
});
// When the "New medicine" form is submitted...
$('medicineForm').addEventListener('submit', (e) => {
  // ...stops the browser's normal page reload.
  e.preventDefault();
  // ...sends the form to the medicine servlet, shows a toast, clears the form and reloads the
  // dropdowns.
  safe(async () => { await api('api/medicines', formData(e.target)); toast('Medicine added'); e.target.reset(); loadReceive(); });
});

// ---------- reports ----------
// `loadReports()`: loads and draws the Reports page.
async function loadReports() {
  // Asks the report servlet for all four lists.
  const d = await api('api/reports');
  // Finds the highest revenue (at least 1) so bar widths can be calculated.
  const max = Math.max(1, ...d.revenue.map((r) => Number(r.revenue)));
  // Writes the revenue bars: if there are sales...
  $('revBars').innerHTML = d.revenue.length
    // ...one row per medicine with name, bar (width as a percentage of the maximum) and amount.
    ? '<div class="bars">' + d.revenue.map((r) => `<div class="bar"><span>${esc(r.medicine_name)}</span><div class="track"><i data-w="${(Number(r.revenue) / max) * 100}"></i></div><b>${inr(r.revenue)}</b></div>`).join('') + '</div>'
    // ...otherwise a "No sales yet" message.
    : '<p class="muted">No sales yet. Dispense something first.</p>';
  // After a short delay sets the bar widths so the animation runs.
  setTimeout(() => document.querySelectorAll('.track i').forEach((i) => { i.style.width = i.dataset.w + '%'; }), 80);
  // Draws the supplier stock value table.
  table($('supTable'), [{ title: 'Supplier', key: 'supplier_name' }, { title: 'Batches', num: true, key: 'batches' }, { title: 'Stock value', num: true, fmt: (r) => inr(r.stock_value) }], d.suppliers);
  // Writes the "never sold" tags, or a message that every medicine has been sold.
  $('neverSold').innerHTML = d.never_sold.length ? d.never_sold.map((m) => `<span>${esc(m.medicine_name)}</span>`).join('') : '<span class="muted">Every medicine has been sold at least once</span>';
  // Draws the sales register table.
  table($('salesTable'), [
    // Columns: Bill number, Date, Customer.
    { title: 'Bill', fmt: (r) => '#' + r.sale_id }, { title: 'Date', key: 'sale_date' }, { title: 'Customer', key: 'customer_name' },
    // Columns: Medicine, Batch, Qty, Line total.
    { title: 'Medicine', key: 'medicine_name' }, { title: 'Batch', key: 'batch_no' }, { title: 'Qty', num: true, key: 'quantity' }, { title: 'Line total', num: true, fmt: (r) => inr(r.line_total) },
  // Uses the `sales` list and an empty message.
  ], d.sales, 'No sales yet');
}

// Starts the app: shows the page named in the URL hash, or the dashboard.
show(location.hash.slice(1) || 'dashboard');
