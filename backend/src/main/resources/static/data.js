/* Acceso a la API Spring Boot del mismo origen. */
(function () {
  'use strict';

  const DAY_MS = 86400000;

  function dateNumber(value) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value || '')) {
      throw new Error('Selecciona una fecha válida.');
    }
    const date = new Date(value + 'T00:00:00Z');
    if (!Number.isFinite(date.getTime()) || date.toISOString().slice(0, 10) !== value) {
      throw new Error('Selecciona una fecha válida.');
    }
    return date.getTime();
  }

  function daysBetween(start, end) {
    const days = (dateNumber(end) - dateNumber(start)) / DAY_MS;
    if (days <= 0) throw new Error('La devolución debe ser posterior al retiro.');
    return days;
  }

  function today() {
    const date = new Date();
    return [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-');
  }

  function offsetDate(value, days) {
    return new Date(dateNumber(value) + days * DAY_MS).toISOString().slice(0, 10);
  }

  function createApiClient() {
    const base = '/api';

    async function request(path, method = 'GET', body) {
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), 10000);
      try {
        const response = await fetch(base + path, {
          method, signal: controller.signal, headers: { Accept: 'application/json', ...(body ? { 'Content-Type': 'application/json' } : {}) },
          ...(body ? { body: JSON.stringify(body) } : {})
        });
        const text = await response.text();
        let data = null;
        if (text) {
          try { data = JSON.parse(text); }
          catch { throw new Error('La API no devolvió JSON válido. Comprueba su URL y el contrato.'); }
        }
        if (!response.ok) throw new Error(data?.message || 'La operación fue rechazada por la API (HTTP ' + response.status + ').');
        return data;
      } catch (error) {
        if (error.name === 'AbortError') throw new Error('La API tardó demasiado. Comprueba el estado antes de repetir la operación.');
        if (error instanceof TypeError) throw new Error('No se pudo conectar con Spring Boot. Comprueba que el servidor esté iniciado.');
        throw error;
      } finally {
        clearTimeout(timer);
      }
    }

    return {
      async load() {
        const [customers, vehicles, rentals, health] = await Promise.all([request('/customers'), request('/vehicles'), request('/rentals'), request('/health')]);
        if (health?.database !== true || health.domainConnected !== true) throw new Error('La API no informa el estado de PostgreSQL y de la lógica POO.');
        if (![customers, vehicles, rentals].every(Array.isArray)) throw new Error('La API debe devolver listas JSON para clientes, vehículos y alquileres.');
        if (!customers.every(item => typeof item.id === 'string' && typeof item.name === 'string')
          || !vehicles.every(item => typeof item.id === 'string')
          || !rentals.every(item => typeof item.id === 'string' && typeof item.customerId === 'string' && typeof item.vehicleId === 'string'
            && ['RESERVED', 'ACTIVE', 'CLOSED'].includes(item.status) && ['DAILY', 'WEEKLY'].includes(item.plan)
            && typeof item.amount === 'number' && Number.isFinite(item.amount) && item.amount >= 0
            && typeof item.rate === 'number' && Number.isFinite(item.rate) && item.rate > 0)) {
          throw new Error('Los datos recibidos no coinciden con el contrato de la API.');
        }
        rentals.forEach(item => {
          daysBetween(item.startDate, item.endDate);
          if (!customers.some(customer => customer.id === item.customerId) || !vehicles.some(vehicle => vehicle.id === item.vehicleId)) {
            throw new Error('Hay un alquiler cuyo cliente o vehículo no se encuentra en la API.');
          }
          if (item.status === 'CLOSED') daysBetween(item.startDate, item.returnDate);
        });
        return { customers, vehicles, rentals };
      },
      reserve: input => request('/rentals', 'POST', input),
      addCustomer: input => request('/customers', 'POST', input),
      addVehicle: input => request('/vehicles', 'POST', input),
      availability: (id, startDate, endDate) => request('/vehicles/' + encodeURIComponent(id)
        + '/availability?startDate=' + encodeURIComponent(startDate) + '&endDate=' + encodeURIComponent(endDate)),
      deliver: id => request('/rentals/' + encodeURIComponent(id) + '/deliver', 'POST', {}),
      close: (id, returnDate) => request('/rentals/' + encodeURIComponent(id) + '/return', 'POST', { returnDate })
    };
  }

  window.RutaRentData = { createApiClient, daysBetween, today, offsetDate };
}());
