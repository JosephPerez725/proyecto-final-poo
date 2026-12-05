(function () {
  'use strict';
  const byId = id => document.getElementById(id);
  const data = window.RutaRentData;
  const money = new Intl.NumberFormat('es-BO', { style: 'currency', currency: 'BOB', maximumFractionDigits: 2 });
  const statusNames = { RESERVED: 'Reservado', ACTIVE: 'Activo', CLOSED: 'Cerrado' };
  const client = data.createApiClient();
  let records = { customers: [], vehicles: [], rentals: [] };
  let statusFilter = 'ALL';
  let currentView = 'rentals';
  let pendingAction = null;
  let busy = false;
  let toastTimer;

  function escapeHtml(value) {
    return String(value ?? '').replace(/[&<>"']/g, character => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[character]));
  }

  function displayDate(value) {
    return new Date(value + 'T12:00:00Z').toLocaleDateString('es-BO', { day: '2-digit', month: 'short', year: 'numeric', timeZone: 'UTC' });
  }

  function initials(name) {
    return name.trim().split(/\s+/).slice(0, 2).map(part => part[0]).join('').toUpperCase();
  }

  function showError(id, message = '') {
    byId(id).textContent = message;
    byId(id).hidden = !message;
  }

  function toast(message) {
    clearTimeout(toastTimer);
    byId('toast').textContent = message;
    byId('toast').hidden = false;
    toastTimer = setTimeout(() => { byId('toast').hidden = true; }, 5000);
  }

  function setBusy(value) {
    busy = value;
    document.querySelectorAll('#save-reservation, #save-customer, #save-vehicle, #check-availability, #confirm-action, #refresh, #new-rental, [data-action]').forEach(button => { button.disabled = value; });
    document.querySelectorAll('[data-close]').forEach(button => { button.disabled = value; });
    document.querySelectorAll('dialog[open]').forEach(dialog => dialog.setAttribute('aria-busy', String(value)));
  }

  function renderRentals() {
    const customers = new Map(records.customers.map(item => [item.id, item]));
    const vehicles = new Map(records.vehicles.map(item => [item.id, item]));
    const query = byId('search').value.trim().toLocaleLowerCase('es');
    const list = records.rentals.filter(rental => {
      const customer = customers.get(rental.customerId);
      const vehicle = vehicles.get(rental.vehicleId);
      const text = [rental.id, customer?.name, vehicle?.name, vehicle?.plate, vehicle?.id].join(' ').toLocaleLowerCase('es');
      return (statusFilter === 'ALL' || rental.status === statusFilter) && text.includes(query);
    });
    byId('rental-rows').innerHTML = list.map(rental => {
      const customer = customers.get(rental.customerId);
      const vehicle = vehicles.get(rental.vehicleId);
      const late = rental.status === 'ACTIVE' && rental.endDate < data.today();
      const action = rental.status === 'RESERVED' ? 'deliver' : 'close';
      const actionLabel = action === 'deliver' ? 'Entregar' : 'Devolver';
      const button = rental.status === 'CLOSED' ? '<span class="muted">Finalizado</span>'
        : '<button type="button" class="row-action" data-action="' + action + '" data-id="' + escapeHtml(rental.id) + '" aria-label="' + actionLabel + ' ' + escapeHtml(rental.id) + '">' + actionLabel + '</button>';
      return '<tr><td><div class="customer-cell"><span class="avatar" aria-hidden="true">' + escapeHtml(initials(customer.name)) + '</span><span><strong>' + escapeHtml(customer.name) + '</strong><small>' + escapeHtml(rental.id) + '</small></span></div></td>'
        + '<td><strong>' + escapeHtml(vehicle.name || vehicle.id) + '</strong><small>' + escapeHtml(vehicle.id + (vehicle.plate ? ' · ' + vehicle.plate : '')) + '</small></td>'
        + '<td>' + displayDate(rental.startDate) + ' - ' + displayDate(rental.endDate) + '<small class="' + (late ? 'late' : '') + '">' + (late ? 'Devolución pendiente' : rental.status === 'CLOSED' ? 'Devuelto el ' + displayDate(rental.returnDate) : data.daysBetween(rental.startDate, rental.endDate) + ' días contratados') + '</small></td>'
        + '<td>' + (rental.plan === 'WEEKLY' ? 'Semanal' : 'Diario') + '</td><td><span class="status status-' + rental.status + '">' + statusNames[rental.status] + '</span></td>'
        + '<td class="numeric"><strong>' + money.format(rental.amount) + '</strong><small>' + (rental.status === 'CLOSED' ? 'Importe final' : 'Importe previsto') + '</small></td><td>' + button + '</td></tr>';
    }).join('');
    byId('result-count').textContent = list.length + ' de ' + records.rentals.length + ' alquileres';
    byId('empty-state').hidden = list.length > 0;
  }

  function render() {
    const rentals = records.rentals;
    const currentDate = data.today();
    byId('active-count').textContent = rentals.filter(item => item.status === 'ACTIVE').length;
    byId('reserved-count').textContent = rentals.filter(item => item.status === 'RESERVED').length;
    byId('closed-count').textContent = rentals.filter(item => item.status === 'CLOSED').length;
    byId('due-count').textContent = rentals.filter(item => item.status === 'ACTIVE' && item.endDate === currentDate).length;
    byId('overdue-count').textContent = rentals.filter(item => item.status === 'ACTIVE' && item.endDate < currentDate).length + ' fuera de plazo';
    renderRentals();
    byId('vehicle-cards').innerHTML = records.vehicles.map(vehicle => {
      const count = rentals.filter(item => item.vehicleId === vehicle.id && item.status !== 'CLOSED').length;
      return '<article class="directory-card"><div class="vehicle-symbol" aria-hidden="true">▱</div><h2>' + escapeHtml(vehicle.name || vehicle.id) + '</h2><p>' + escapeHtml(vehicle.id + (vehicle.plate ? ' · Placa ' + vehicle.plate : '')) + '</p><p>' + count + ' alquileres pendientes o activos</p><button type="button" class="button secondary" data-book-vehicle="' + escapeHtml(vehicle.id) + '">Reservar este vehículo</button></article>';
    }).join('') || '<p>No hay vehículos registrados en la API.</p>';
    byId('customer-rows').innerHTML = records.customers.map(customer => '<tr><td><strong>' + escapeHtml(customer.name) + '</strong></td><td>' + escapeHtml(customer.id) + '</td><td>' + rentals.filter(item => item.customerId === customer.id).length + '</td></tr>').join('') || '<tr><td colspan="3">No hay clientes registrados en la API.</td></tr>';
  }

  async function reload() {
    records = await client.load();
    render();
  }

  function resetFilters() {
    byId('search').value = '';
    statusFilter = 'ALL';
    document.querySelectorAll('[data-status]').forEach(button => {
      const selected = button.dataset.status === 'ALL';
      button.classList.toggle('selected', selected);
      button.setAttribute('aria-pressed', String(selected));
    });
  }

  function renderEstimate() {
    showError('availability-result');
    delete byId('availability-result').dataset.available;
    const form = byId('reservation-form');
    const start = byId('start-date').value;
    const end = byId('end-date').value;
    byId('rate-label').textContent = form.elements.plan.value === 'WEEKLY' ? 'Tarifa semanal (Bs)' : 'Tarifa diaria (Bs)';
    byId('end-date').setCustomValidity('');
    byId('end-date').removeAttribute('aria-invalid');
    byId('date-error').hidden = true;
    byId('period-summary').textContent = 'Selecciona las fechas';
    byId('amount-summary').textContent = '—';
    if (!start || !end) return;
    try {
      const days = data.daysBetween(start, end);
      byId('period-summary').textContent = days + ' días de alquiler';
      byId('amount-summary').textContent = 'Lo calculará Java';
    } catch (error) {
      if (end <= start) {
        byId('end-date').setCustomValidity(error.message);
        byId('end-date').setAttribute('aria-invalid', 'true');
        byId('date-error').textContent = error.message;
        byId('date-error').hidden = false;
      }
    }
  }

  function openReservation(vehicleId = '') {
    if (busy) return;
    if (!records.customers.length || !records.vehicles.length) {
      showError('page-error', 'Registra primero un cliente en Clientes y un vehículo en Vehículos.');
      return;
    }
    const form = byId('reservation-form');
    form.reset();
    byId('customer').innerHTML = '<option value="">Seleccionar cliente</option>' + records.customers.map(item => '<option value="' + escapeHtml(item.id) + '">' + escapeHtml(item.name + ' · ' + item.id) + '</option>').join('');
    byId('vehicle').innerHTML = '<option value="">Seleccionar vehículo</option>' + records.vehicles.map(item => '<option value="' + escapeHtml(item.id) + '">' + escapeHtml((item.name || item.id) + ' · ' + item.id) + '</option>').join('');
    byId('vehicle').value = vehicleId;
    byId('start-date').value = data.today();
    byId('end-date').value = data.offsetDate(data.today(), 3);
    showError('reservation-error');
    renderEstimate();
    byId('reservation-dialog').showModal();
    byId('customer').focus();
  }

  function openCatalogForm(kind) {
    if (busy) return;
    const form = byId(kind + '-form');
    form.reset();
    showError(kind + '-error');
    byId(kind + '-dialog').showModal();
    form.elements.id.focus();
  }

  document.querySelectorAll('[data-view]').forEach(button => button.addEventListener('click', () => {
    const view = button.dataset.view;
    currentView = view;
    document.querySelectorAll('[data-view]').forEach(item => {
      item.classList.toggle('selected', item === button);
      if (item === button) item.setAttribute('aria-current', 'page'); else item.removeAttribute('aria-current');
    });
    byId('rental-view').hidden = view !== 'rentals';
    byId('vehicle-view').hidden = view !== 'vehicles';
    byId('customer-view').hidden = view !== 'customers';
    const names = { rentals: 'Control de alquileres', vehicles: 'Vehículos', customers: 'Clientes' };
    byId('page-title').textContent = names[view];
    byId('new-rental').innerHTML = '<span aria-hidden="true">+</span> ' + ({ rentals: 'Nueva reserva', vehicles: 'Nuevo vehículo', customers: 'Nuevo cliente' }[view]);
    byId('breadcrumb').textContent = 'Operaciones / ' + button.textContent.trim().replace(/^[^\p{L}]+/u, '');
    document.title = 'RutaRent · ' + names[view];
  }));

  document.querySelectorAll('[data-status]').forEach(button => button.addEventListener('click', () => {
    statusFilter = button.dataset.status;
    document.querySelectorAll('[data-status]').forEach(item => {
      item.classList.toggle('selected', item === button);
      item.setAttribute('aria-pressed', String(item === button));
    });
    renderRentals();
  }));

  document.querySelectorAll('[data-close]').forEach(button => button.addEventListener('click', () => { if (!busy) byId(button.dataset.close).close(); }));
  document.querySelectorAll('dialog').forEach(dialog => dialog.addEventListener('cancel', event => { if (busy) event.preventDefault(); }));
  byId('search').addEventListener('input', renderRentals);
  byId('clear-filters').addEventListener('click', () => { resetFilters(); renderRentals(); });
  byId('new-rental').addEventListener('click', () => {
    if (currentView === 'customers') openCatalogForm('customer');
    else if (currentView === 'vehicles') openCatalogForm('vehicle');
    else openReservation();
  });
  byId('vehicle-cards').addEventListener('click', event => {
    const button = event.target.closest('[data-book-vehicle]');
    if (button) openReservation(button.dataset.bookVehicle);
  });
  byId('reservation-form').addEventListener('input', renderEstimate);
  byId('check-availability').addEventListener('click', async () => {
    if (busy) return;
    const id = byId('vehicle').value;
    const start = byId('start-date').value;
    const end = byId('end-date').value;
    if (!id || !start || !end) {
      showError('availability-result', 'Selecciona vehículo y fechas para consultar.');
      delete byId('availability-result').dataset.available;
      return;
    }
    try {
      data.daysBetween(start, end);
      setBusy(true);
      const result = await client.availability(id, start, end);
      if (typeof result?.available !== 'boolean') throw new Error('La API no devolvió la disponibilidad.');
      if (byId('vehicle').value !== id || byId('start-date').value !== start || byId('end-date').value !== end) return;
      showError('availability-result', result.available
        ? 'Vehículo disponible para estas fechas.'
        : 'Vehículo ocupado en estas fechas. Elige otras fechas.');
      byId('availability-result').dataset.available = String(result.available);
    } catch (error) {
      showError('availability-result', error.message);
      delete byId('availability-result').dataset.available;
    } finally { setBusy(false); }
  });

  for (const kind of ['customer', 'vehicle']) {
    byId(kind + '-form').addEventListener('submit', async event => {
      event.preventDefault();
      if (busy || !event.target.reportValidity()) return;
      setBusy(true);
      showError(kind + '-error');
      let saved = false;
      try {
        const form = new FormData(event.target);
        const input = Object.fromEntries([...form.entries()].map(([key, value]) => [key, value.trim()]));
        if (kind === 'customer') await client.addCustomer(input);
        else await client.addVehicle(input);
        saved = true;
        byId(kind + '-dialog').close();
        await reload();
        showError('page-error');
        toast(kind === 'customer' ? 'Cliente registrado.' : 'Vehículo registrado.');
      } catch (error) {
        showError(saved ? 'page-error' : kind + '-error',
          (saved ? 'Se guardó, pero no se pudo actualizar la lista. Pulsa Actualizar datos. ' : '') + error.message);
      } finally { setBusy(false); }
    });
  }

  byId('reservation-form').addEventListener('submit', async event => {
    event.preventDefault();
    if (busy || !event.target.reportValidity()) return;
    setBusy(true);
    showError('reservation-error');
    let saved = false;
    try {
      const form = new FormData(event.target);
      await client.reserve({ customerId: form.get('customerId'), vehicleId: form.get('vehicleId'), startDate: form.get('startDate'), endDate: form.get('endDate'), plan: form.get('plan'), rate: Number(form.get('rate')) });
      saved = true;
      byId('reservation-dialog').close();
      resetFilters();
      await reload();
      showError('page-error');
      toast('Reserva registrada por Java.');
    } catch (error) {
      showError(saved ? 'page-error' : 'reservation-error', (saved ? 'La reserva se creó, pero no se pudo actualizar la lista. Pulsa Actualizar datos. ' : '') + error.message);
    } finally { setBusy(false); }
  });

  byId('rental-rows').addEventListener('click', event => {
    const button = event.target.closest('[data-action]');
    if (!button || busy) return;
    const rental = records.rentals.find(item => item.id === button.dataset.id);
    if (!rental) return;
    pendingAction = { id: rental.id, action: button.dataset.action };
    const returning = pendingAction.action === 'close';
    const vehicle = records.vehicles.find(item => item.id === rental.vehicleId);
    byId('action-title').textContent = returning ? 'Registrar devolución' : 'Entregar vehículo';
    byId('action-description').textContent = rental.id + ' · ' + (vehicle.name || vehicle.id) + '. ' + (returning ? 'Se cerrará el alquiler y se registrará el importe final.' : 'El alquiler pasará de reservado a activo.');
    byId('return-date-field').hidden = !returning;
    byId('return-note').hidden = !returning;
    const returnDate = byId('return-date');
    returnDate.disabled = !returning;
    returnDate.required = returning;
    returnDate.min = data.offsetDate(rental.startDate, 1);
    returnDate.value = returning && data.today() >= returnDate.min ? data.today() : '';
    returnDate.removeAttribute('max');
    byId('confirm-action').textContent = returning ? 'Confirmar devolución' : 'Confirmar entrega';
    showError('action-error');
    byId('action-dialog').showModal();
  });

  byId('action-form').addEventListener('submit', async event => {
    event.preventDefault();
    if (busy || !pendingAction || !event.target.reportValidity()) return;
    setBusy(true);
    showError('action-error');
    let saved = false;
    try {
      if (pendingAction.action === 'deliver') await client.deliver(pendingAction.id);
      else await client.close(pendingAction.id, byId('return-date').value);
      saved = true;
      byId('action-dialog').close();
      await reload();
      showError('page-error');
      toast('Operación registrada por Java.');
    } catch (error) {
      showError(saved ? 'page-error' : 'action-error', (saved ? 'La operación se registró, pero no se pudo actualizar la lista. Pulsa Actualizar datos. ' : '') + error.message);
    } finally { pendingAction = saved ? null : pendingAction; setBusy(false); }
  });

  byId('refresh').addEventListener('click', async () => {
    if (busy) return;
    setBusy(true);
    try { await reload(); showError('page-error'); toast('Datos actualizados.'); }
    catch (error) { showError('page-error', error.message); }
    finally { setBusy(false); }
  });

  byId('page-date').textContent = new Date().toLocaleDateString('es-BO', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
  setBusy(true);
  reload().catch(error => showError('page-error', error.message)).finally(() => setBusy(false));
}());
