/*
 * App de marcación — Podología Loayza.
 * Flujo: SEDE → NOMBRE → FOTO → ENVIAR. Desde la segunda vez: FOTO → ENVIAR.
 *
 * El celular sólo CAPTURA y ENVÍA. Todo lo que importa (hora, ubicación, frescura de la
 * foto, firma del celular) lo verifica el servidor: el cliente nunca es confiable.
 */
(() => {
  'use strict';

  const $ = sel => document.querySelector(sel);
  const $$ = sel => Array.from(document.querySelectorAll(sel));

  // ------------------------------------------------------------ memoria del celular
  const memoria = {
    leer(clave, def) { try { const v = localStorage.getItem('loayza.' + clave); return v === null ? def : JSON.parse(v); } catch { return def; } },
    guardar(clave, v) { try { localStorage.setItem('loayza.' + clave, JSON.stringify(v)); } catch { /* modo privado */ } },
  };

  const estado = {
    sedes: [], trabajadoras: [],
    sedeId: memoria.leer('sede', null),
    trabajadoraId: memoria.leer('trabajadora', null),
    recientes: memoria.leer('recientes', []),
    foto: null, token: null, tipo: null, ubicacion: null, stream: null, enviando: false,
  };

  const sede = () => estado.sedes.find(s => s.id === estado.sedeId);
  const trabajadora = () => estado.trabajadoras.find(t => t.id === estado.trabajadoraId);
  const sinTildes = s => s.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();

  // ------------------------------------------------------------ navegación
  function ir(id) {
    $$('.pantalla').forEach(p => p.classList.toggle('activa', p.id === id));
    window.scrollTo(0, 0);
    if (id === 's-foto') iniciarCamara(); else detenerCamara();
    if (id === 's-sede') pintarSedes();
    if (id === 's-nombre') { $('#buscador').value = ''; pintarNombres(); }
    pintarTextos();
  }
  $$('[data-ir]').forEach(b => b.addEventListener('click', () => ir(b.dataset.ir)));

  function pintarTextos() {
    const s = sede(), t = trabajadora();
    $$('.txt-sede').forEach(e => e.textContent = s ? s.nombre : '');
    $$('.txt-nombre').forEach(e => e.textContent = t ? t.nombre : '');
  }

  // ------------------------------------------------------------ red
  async function api(url, opciones = {}) {
    const r = await fetch(url, opciones);
    let cuerpo = null;
    try { cuerpo = await r.json(); } catch { /* sin cuerpo */ }
    if (!r.ok) {
      const e = new Error((cuerpo && cuerpo.mensaje) || 'Error ' + r.status);
      e.status = r.status;
      throw e;
    }
    return cuerpo;
  }

  // ------------------------------------------------------------ 1. sede
  function pintarSedes() {
    const cont = $('#lista-sedes');
    cont.innerHTML = '';
    estado.sedes.forEach(s => {
      const b = document.createElement('button');
      b.textContent = s.nombre;
      if (s.id === estado.sedeId) b.classList.add('ultima');
      b.addEventListener('click', () => {
        estado.sedeId = s.id;
        memoria.guardar('sede', s.id);
        ir(trabajadora() ? 's-foto' : 's-nombre');
      });
      cont.appendChild(b);
    });
  }

  // ------------------------------------------------------------ 2. nombre (lista + buscador)
  function botonNombre(t, clase) {
    const b = document.createElement('button');
    if (clase) b.classList.add(clase);
    const otraSede = t.sedeId !== estado.sedeId ? (estado.sedes.find(s => s.id === t.sedeId) || {}).nombre : '';
    b.innerHTML = `<span></span><small></small>`;
    b.querySelector('span').textContent = t.nombre;
    b.querySelector('small').textContent = otraSede ? otraSede : t.rol;
    b.addEventListener('click', () => elegirTrabajadora(t.id));
    return b;
  }

  function titulo(texto) {
    const d = document.createElement('div');
    d.className = 'titulo';
    d.textContent = texto;
    return d;
  }

  function pintarNombres() {
    const cont = $('#lista-nombres');
    const q = sinTildes($('#buscador').value.trim());
    cont.innerHTML = '';
    if (!q) {
      const recientes = estado.recientes.map(id => estado.trabajadoras.find(t => t.id === id)).filter(Boolean);
      if (recientes.length) {
        cont.appendChild(titulo('En este celular'));
        recientes.forEach(t => cont.appendChild(botonNombre(t, 'reciente')));
      }
      const deSede = estado.trabajadoras.filter(t => t.sedeId === estado.sedeId && !estado.recientes.includes(t.id));
      if (deSede.length) {
        cont.appendChild(titulo('Sede ' + (sede() ? sede().nombre : '')));
        deSede.forEach(t => cont.appendChild(botonNombre(t)));
      }
      if (!recientes.length && !deSede.length) {
        cont.innerHTML = '<p class="nada">Escribe tu nombre en el buscador.</p>';
      }
      return;
    }
    // Con texto: se busca en TODAS las sedes (rotación), primero las de esta sede.
    const coinciden = estado.trabajadoras
      .filter(t => sinTildes(t.nombre).includes(q))
      .sort((a, b) => (a.sedeId === estado.sedeId ? 0 : 1) - (b.sedeId === estado.sedeId ? 0 : 1));
    if (!coinciden.length) {
      cont.innerHTML = '<p class="nada">No aparece. Toca «＋ No estoy en la lista».</p>';
      return;
    }
    coinciden.slice(0, 30).forEach(t => cont.appendChild(botonNombre(t)));
  }
  $('#buscador').addEventListener('input', pintarNombres);

  function elegirTrabajadora(id) {
    estado.trabajadoraId = id;
    memoria.guardar('trabajadora', id);
    estado.recientes = [id, ...estado.recientes.filter(x => x !== id)].slice(0, 4);
    memoria.guardar('recientes', estado.recientes);
    ir('s-foto');
  }

  // 2b. registrarse (botón +)
  $('#btn-registrarme').addEventListener('click', async () => {
    const nombres = $('#nueva-nombres').value.trim();
    const apellidos = $('#nueva-apellidos').value.trim();
    if (!nombres || !apellidos) { alert('Escribe tu nombre y tu apellido'); return; }
    const btn = $('#btn-registrarme');
    btn.disabled = true;
    try {
      const r = await api('/api/trabajadoras', {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ nombres, apellidos, sedeId: estado.sedeId }),
      });
      if (!estado.trabajadoras.some(t => t.id === r.id)) {
        estado.trabajadoras.push({ id: r.id, nombre: r.nombre, sedeId: estado.sedeId, rol: 'Podóloga' });
      }
      $('#nueva-nombres').value = '';
      $('#nueva-apellidos').value = '';
      elegirTrabajadora(r.id);
    } catch (e) {
      alert(e.message);
    } finally {
      btn.disabled = false;
    }
  });

  // ------------------------------------------------------------ 3. foto
  async function iniciarCamara() {
    pedirUbicacion();
    if (estado.stream) return;
    const alterno = $('#btn-alterno'), obturador = $('#btn-disparar');
    try {
      estado.stream = await navigator.mediaDevices.getUserMedia({
        video: { facingMode: 'user', width: { ideal: 1280 }, height: { ideal: 960 } }, audio: false,
      });
      $('#video').srcObject = estado.stream;
      obturador.classList.remove('oculto');
      alterno.classList.add('oculto');
    } catch (e) {
      // Sin cámara en vivo (permiso negado o navegador antiguo): cámara del sistema.
      obturador.classList.add('oculto');
      alterno.classList.remove('oculto');
    }
  }

  function detenerCamara() {
    if (estado.stream) {
      estado.stream.getTracks().forEach(t => t.stop());
      estado.stream = null;
    }
  }

  function pedirUbicacion() {
    if (!navigator.geolocation) return;
    navigator.geolocation.getCurrentPosition(
      p => { estado.ubicacion = { lat: p.coords.latitude, lon: p.coords.longitude, precision: p.coords.accuracy }; },
      () => { /* sin permiso: el servidor lo manda a revisión, no se bloquea */ },
      { enableHighAccuracy: true, timeout: 15000, maximumAge: 60000 }
    );
  }

  /** Reduce la foto a ~900 px y JPEG: sube rápido aun con datos móviles. */
  function aJpeg(fuente, ancho, alto) {
    const max = 900, escala = Math.min(1, max / Math.max(ancho, alto));
    const c = $('#lienzo');
    c.width = Math.round(ancho * escala);
    c.height = Math.round(alto * escala);
    c.getContext('2d').drawImage(fuente, 0, 0, c.width, c.height);
    return new Promise(res => c.toBlob(res, 'image/jpeg', 0.75));
  }

  const botonesTipo = () => $$('.boton.tipo');

  /** Resalta la opción que sugiere el historial; ella puede tocar cualquiera de las dos. */
  function sugerir(tipo) {
    botonesTipo().forEach(b => b.classList.toggle('sugerido', b.dataset.tipo === tipo));
  }

  async function despuesDeCapturar(blob) {
    estado.foto = blob;
    estado.token = null;
    $('#vista-previa').src = URL.createObjectURL(blob);
    sugerir(null);
    ir('s-enviar');
    // Token de frescura en el instante de la foto + sugerencia de entrada/salida.
    api('/api/captura/token', { method: 'POST' }).then(t => { estado.token = t.token; }).catch(() => {});
    api(`/api/siguiente?trabajadora=${estado.trabajadoraId}&sede=${estado.sedeId}`)
      .then(s => sugerir(s.tipo)).catch(() => {});
  }

  $('#btn-disparar').addEventListener('click', async () => {
    const v = $('#video');
    if (!v.videoWidth) return;
    const blob = await aJpeg(v, v.videoWidth, v.videoHeight);
    despuesDeCapturar(blob);
  });

  $('#archivo').addEventListener('change', async ev => {
    const archivo = ev.target.files && ev.target.files[0];
    if (!archivo) return;
    const img = await createImageBitmap(archivo).catch(() => null);
    const blob = img ? await aJpeg(img, img.width, img.height) : archivo;
    ev.target.value = '';
    despuesDeCapturar(blob);
  });

  $('#btn-repetir').addEventListener('click', () => ir('s-foto'));

  // ------------------------------------------------------------ 4. enviar
  async function enviar(tipo) {
    if (estado.enviando || !estado.foto || !tipo) return;
    estado.enviando = true;
    estado.tipo = tipo;
    const btn = botonesTipo().find(b => b.dataset.tipo === tipo);
    botonesTipo().forEach(b => { b.disabled = true; });
    btn.textContent = 'Enviando…';
    try {
      if (!estado.token) {
        estado.token = (await api('/api/captura/token', { method: 'POST' })).token;
      }
      const datos = new FormData();
      datos.append('foto', estado.foto, 'foto.jpg');
      datos.append('trabajadoraId', estado.trabajadoraId);
      datos.append('sedeId', estado.sedeId);
      datos.append('tipo', tipo);
      datos.append('token', estado.token);
      datos.append('horaDispositivo', Date.now());
      datos.append('nota', $('#nota').value.trim());
      if (estado.ubicacion) {
        datos.append('latitud', estado.ubicacion.lat);
        datos.append('longitud', estado.ubicacion.lon);
        datos.append('precision', estado.ubicacion.precision);
      }
      const firma = await firmar(estado.token);
      if (firma) {
        datos.append('dispositivoId', firma.dispositivoId);
        datos.append('firma', firma.firma);
      }
      const r = await api('/api/marcaciones', { method: 'POST', body: datos });
      estado.token = null;
      estado.foto = null;
      $('#nota').value = '';
      $('#listo-titulo').textContent = '¡Listo, ' + r.nombre + '!';
      $('#listo-detalle').textContent = r.tipoLegible + ' registrada a las ' + r.hora;
      $('#listo-sede').textContent = 'Sede ' + r.sede;
      ir('s-listo');
      clearTimeout(estado.temporizador);
      estado.temporizador = setTimeout(() => { if ($('#s-listo').classList.contains('activa')) ir('s-foto'); }, 8000);
    } catch (e) {
      estado.token = null; // un token no se reutiliza
      if (e.status === 409) {
        mostrarMensaje('No se registró', e.message, false);
      } else if (e.status) {
        mostrarMensaje('No se pudo enviar', e.message, true);
      } else {
        mostrarMensaje('Sin señal', 'Revisa tu conexión a internet e inténtalo otra vez. Tu foto sigue aquí.', true);
      }
    } finally {
      estado.enviando = false;
      botonesTipo().forEach(b => { b.disabled = false; b.textContent = b.dataset.tipo; });
    }
  }
  botonesTipo().forEach(b => b.addEventListener('click', () => enviar(b.dataset.tipo)));
  $('#btn-volver').addEventListener('click', () => ir('s-foto'));

  function mostrarMensaje(titulo, texto, reintentable) {
    $('#msg-titulo').textContent = titulo;
    $('#msg-texto').textContent = texto;
    $('#btn-reintentar').classList.toggle('oculto', !reintentable || !estado.foto);
    ir('s-mensaje');
  }
  $('#btn-reintentar').addEventListener('click', () => { ir('s-enviar'); enviar(estado.tipo); });

  // ------------------------------------------------------------ llave del celular (sin IMEI)
  // Par de llaves ECDSA generado con WebCrypto como NO EXPORTABLE: la llave privada no se
  // puede leer ni copiar a otro teléfono. Se guarda en IndexedDB.
  function bd() {
    return new Promise((res, rej) => {
      const r = indexedDB.open('loayza', 1);
      r.onupgradeneeded = () => r.result.createObjectStore('kv');
      r.onsuccess = () => res(r.result);
      r.onerror = () => rej(r.error);
    });
  }
  async function bdLeer(clave) {
    const db = await bd();
    return new Promise(res => {
      const q = db.transaction('kv').objectStore('kv').get(clave);
      q.onsuccess = () => res(q.result);
      q.onerror = () => res(undefined);
    });
  }
  async function bdGuardar(clave, valor) {
    const db = await bd();
    return new Promise((res, rej) => {
      const tx = db.transaction('kv', 'readwrite');
      tx.objectStore('kv').put(valor, clave);
      tx.oncomplete = res;
      tx.onerror = () => rej(tx.error);
    });
  }
  const aBase64 = buf => btoa(String.fromCharCode(...new Uint8Array(buf)));

  async function firmar(texto) {
    try {
      const d = await bdLeer('dispositivo');
      if (!d || !d.llave) return null;
      const firma = await crypto.subtle.sign({ name: 'ECDSA', hash: 'SHA-256' }, d.llave, new TextEncoder().encode(texto));
      return { dispositivoId: d.id, firma: aBase64(firma) };
    } catch {
      return null;
    }
  }

  async function activar(codigo) {
    const par = await crypto.subtle.generateKey({ name: 'ECDSA', namedCurve: 'P-256' }, false, ['sign', 'verify']);
    const publica = aBase64(await crypto.subtle.exportKey('spki', par.publicKey));
    const r = await api('/api/dispositivos/activar', {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ codigo, clavePublica: publica }),
    });
    await bdGuardar('dispositivo', { id: r.dispositivoId, llave: par.privateKey });
    return r.dispositivoId;
  }

  $('#btn-activar').addEventListener('click', async () => {
    const codigo = $('#codigo').value.replace(/\D/g, '');
    const estadoTxt = $('#activar-estado');
    if (codigo.length !== 6) { estadoTxt.textContent = 'El código tiene 6 números.'; return; }
    estadoTxt.textContent = 'Activando…';
    try {
      await activar(codigo);
      estadoTxt.textContent = '✓ Celular activado';
      setTimeout(() => ir(estado.sedeId ? (trabajadora() ? 's-foto' : 's-nombre') : 's-sede'), 1200);
    } catch (e) {
      estadoTxt.textContent = e.message;
    }
  });

  // ------------------------------------------------------------ arranque
  async function arrancar() {
    const params = new URLSearchParams(location.search);
    const codigo = params.get('activar');
    if (codigo) history.replaceState(null, '', '/');

    try {
      [estado.sedes, estado.trabajadoras] = await Promise.all([api('/api/sedes'), api('/api/trabajadoras')]);
    } catch (e) {
      $('#s-cargando p').textContent = 'Sin conexión. Revisa tu internet y vuelve a abrir.';
      return;
    }
    if (!sede()) estado.sedeId = null;
    if (!trabajadora()) estado.trabajadoraId = null;

    if (codigo) {
      ir('s-activar');
      $('#codigo').value = codigo;
      $('#btn-activar').click();
      return;
    }
    if (estado.sedeId && estado.trabajadoraId) ir('s-foto');
    else if (estado.sedeId) ir('s-nombre');
    else ir('s-sede');
  }

  document.addEventListener('visibilitychange', () => {
    if (document.hidden) detenerCamara();
    else if ($('#s-foto').classList.contains('activa')) iniciarCamara();
  });

  arrancar();
})();
