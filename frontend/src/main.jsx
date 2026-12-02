import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { request, setCredentials, clearCredentials, prepararConexion } from './api.js';
import './styles.css';

const etiquetas = { PENDIENTE_REVISION: 'Pendiente de revisión', LISTO: 'Listo para entregar', NO_LISTO: 'No listo', BODEGA: 'En bodega', CLIENTE: 'En alquiler', SALIDA: 'Salida a alquiler', DEVOLUCION: 'Devolución', REGISTRO: 'Registro de equipo', REVISION: 'Revisión técnica', CAMBIO_FICHA: 'Actualización de ficha', PENDIENTE_ABIERTO: 'Pendiente abierto', PENDIENTE_CERRADO: 'Pendiente cerrado', BAJA: 'Baja del inventario' };
const fecha = value => new Intl.DateTimeFormat('es-CO', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'America/Bogota' }).format(new Date(value));
const nuevoEquipo = { idRubitec: '', serial: '', tipo: 'Portátil', marca: '', modelo: '', procesador: '', graficos: '', ramGb: '', almacenamiento: '', sistemaOperativo: '' };
const AvisosContext = React.createContext(null);

function Icon({ name, size = 20 }) {
  const paths = {
    inventario: <><rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/></>,
    movimientos: <><path d="M4 7h16m-4-4 4 4-4 4M20 17H4m4-4-4 4 4 4"/></>,
    revisiones: <><path d="m9 12 2 2 5-5"/><rect x="5" y="4" width="14" height="17" rx="2"/><path d="M9 4V2h6v2"/></>,
    buscar: <><circle cx="10.5" cy="10.5" r="6.5"/><path d="m16 16 5 5"/></>,
    equipo: <><rect x="3" y="3" width="18" height="13" rx="2"/><path d="M8 21h8m-4-5v5"/></>,
  };
  return <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{paths[name] || paths.equipo}</svg>;
}
function Estado({ value }) { return <span className={`badge ${value.toLowerCase()}`}>{etiquetas[value] || value}</span>; }
function Campo({ label, children, className = '' }) { return <label className={`campo ${className}`}><span>{label}</span>{children}</label>; }
function Aviso({ aviso, onClose }) { return aviso && <div className={`aviso ${aviso.error ? 'error' : 'exito'}`} role={aviso.error ? 'alert' : 'status'}><span>{aviso.texto}</span><button aria-label="Cerrar aviso" onClick={onClose}>×</button></div>; }

function Login({ onLogin }) {
  const [user, setUser] = useState(''); const [password, setPassword] = useState('');
  const [progreso, setProgreso] = useState(''); const [error, setError] = useState('');
  useEffect(() => { prepararConexion()?.catch(() => {}); }, []);
  async function submit(e) {
    e.preventDefault();
    if (progreso) return;
    setError('');
    try {
      const conexion = prepararConexion();
      if (conexion) { setProgreso('Conectando con el servidor…'); await conexion; }
      setProgreso('Ingresando…');
      setCredentials(user.trim(), password);
      const sesion = await request('/sesion');
      setPassword(''); onLogin(sesion);
    }
    catch (ex) { clearCredentials(); setError(ex.message); }
    finally { setProgreso(''); }
  }
  return <main className="login"><section className="login-marca"><span className="marca">RUBITEC<span>INVENTARIO TÉCNICO</span></span><h1>Gestión de equipos</h1><p>Consulta el inventario, registra movimientos y comprueba la disponibilidad antes de cada entrega.</p></section><section className="login-form"><form onSubmit={submit}><span className="eyebrow">ACCESO DEL PERSONAL</span><h2>Iniciar sesión</h2><p className="muted">Ingresa con tu cuenta de administración o de técnico.</p><Campo label="Usuario"><input autoComplete="username" value={user} onChange={e => setUser(e.target.value)} required maxLength={100}/></Campo><Campo label="Contraseña"><input type="password" autoComplete="current-password" value={password} onChange={e => setPassword(e.target.value)} required maxLength={200}/></Campo>{error && <p role="alert" className="texto-error">{error}</p>}<button className="primary full" disabled={Boolean(progreso)}>{progreso || 'Ingresar'}</button><p className="nota">La sesión se cierra al recargar o cerrar esta página.</p></form></section></main>;
}

function App() {
  const [sesion, setSesion] = useState(null);
  function salir() { clearCredentials(); setSesion(null); }
  return sesion ? <Inventario sesion={sesion} salir={salir}/> : <Login onLogin={setSesion}/>;
}

// Los movimientos y el historial se consultan cuando su pantalla los necesita.
function useLista(ruta, catalogo) {
  const [lectura, setLectura] = useState(null);
  useEffect(() => {
    setLectura(null);
    if (!ruta) return;
    let vigente = true;
    request(ruta).then(
      datos => { if (vigente) setLectura({ ruta, catalogo, datos }); },
      error => { if (vigente) setLectura({ ruta, catalogo, error: error.message }); },
    );
    return () => { vigente = false; };
  }, [ruta, catalogo]);
  const actual = lectura?.ruta === ruta && lectura?.catalogo === catalogo ? lectura : null;
  return { datos: actual?.datos ?? [], cargando: Boolean(ruta && !actual), error: actual?.error };
}

function Inventario({ sesion, salir }) {
  const [vista, setVista] = useState('inventario');
  const [catalogo, setCatalogo] = useState(null);
  const [cargando, setCargando] = useState(false); const [progreso, setProgreso] = useState(''); const [aviso, setAviso] = useState(null);
  const textoEspera = progreso || (cargando ? 'Actualizando…' : '');
  const ocupado = Boolean(textoEspera);
  const sesionActiva = React.useRef(true);
  const guardando = React.useRef(false);
  const lecturaActual = React.useRef(0);
  const [busqueda, setBusqueda] = useState(''); const [filtro, setFiltro] = useState('todos'); const [bajas, setBajas] = useState(false);
  const [editor, setEditor] = useState(null); const [seleccion, setSeleccion] = useState(null);
  const movimientos = useLista(vista === 'movimientos' ? '/movimientos' : null, catalogo);
  const historial = useLista(seleccion ? `/equipos/${seleccion}/historial` : null, catalogo);
  const tecnico = sesion?.roles.includes('ROLE_TECNICO'); const admin = sesion?.roles.includes('ROLE_ADMIN');

  async function actualizar(confirmacion = '') {
    const lectura = ++lecturaActual.current;
    setCargando(true);
    if (!confirmacion) setAviso(null);
    try {
      const lista = await request('/equipos?incluirBajas=true');
      if (lectura === lecturaActual.current) setCatalogo(lista);
    } catch (e) {
      if (lectura === lecturaActual.current) setAviso({ error: true, texto: confirmacion
        ? `${confirmacion} Falta actualizar la vista. Pulsa Actualizar para consultar el resultado.` : e.message });
    } finally {
      if (lectura === lecturaActual.current) setCargando(false);
    }
  }
  useEffect(() => {
    sesionActiva.current = true;
    void actualizar();
    return () => { sesionActiva.current = false; lecturaActual.current++; };
  }, []);
  async function guardar(action, mensaje) {
    if (guardando.current || ocupado) return false;
    guardando.current = true;
    setAviso(null);
    let enviada = false;
    try {
      const conexion = prepararConexion();
      if (conexion) { setProgreso('Conectando con el servidor…'); await conexion; }
      if (!sesionActiva.current) return false;
      setProgreso('Guardando…');
      enviada = true;
      await action();
    } catch (e) {
      setAviso({ error: true, texto: enviada ? e.message : 'El servidor aún no está disponible. Tus datos siguen en el formulario y puedes volver a intentar el envío.' });
      return false;
    } finally {
      guardando.current = false;
      setProgreso('');
    }
    if (!sesionActiva.current) return false;
    setAviso({ texto: mensaje });
    void actualizar(mensaje);
    return true;
  }
  const equipos = catalogo ?? [];
  const ficha = equipos.find(f => f.equipo.idRubitec === seleccion);
  const visibles = equipos.filter(f => (bajas || f.equipo.activo) && `${f.equipo.idRubitec} ${f.equipo.serial} ${f.equipo.marca} ${f.equipo.modelo}`.toLowerCase().includes(busqueda.toLowerCase()) && (filtro === 'todos' || (filtro === 'disponible' ? f.disponible : f.equipo.estadoTecnico === filtro)));
  const activos = equipos.filter(f => f.equipo.activo);
  const enBodega = activos.filter(f => f.stock === 1);
  const resumen = catalogo && {
    total: activos.length, enBodega: enBodega.length,
    disponibles: activos.filter(f => f.disponible).length,
    alquilados: activos.filter(f => f.equipo.ubicacion === 'CLIENTE').length,
  };
  return <AvisosContext.Provider value={{ aviso, setAviso }}><div className="app-shell"><aside className="sidebar"><div className="marca">RUBITEC<span>INVENTARIO TÉCNICO</span></div><div className="nav-label">ESPACIO DE TRABAJO</div><nav aria-label="Navegación principal">{[['inventario','Inventario'],['movimientos','Movimientos'],['revisiones','Revisión técnica']].map(([id,label]) => <button key={id} className={vista === id ? 'active' : ''} aria-current={vista === id ? 'page' : undefined} onClick={() => setVista(id)}><Icon name={id}/>{label}</button>)}</nav><div className="sidebar-bottom"><div className="avatar">{sesion.usuario.slice(0,1).toUpperCase()}</div><div><strong>{sesion.usuario}</strong><small>{tecnico ? 'Personal técnico' : 'Administración'}</small></div><button className="logout" onClick={salir}>Salir</button></div></aside><main className="workspace"><header className="page-header"><div><span className="eyebrow">GESTIÓN DE EQUIPOS</span><h1>{vista === 'inventario' ? 'Inventario' : vista === 'movimientos' ? 'Movimientos de inventario' : 'Revisión y alistamiento'}</h1><p className="muted">{vista === 'inventario' ? 'Ubicación y condición técnica, en un solo lugar.' : vista === 'movimientos' ? 'Registra cada entrega y devolución con sus responsables.' : 'Una revisión registrada respalda cada decisión de entrega.'}</p></div><button onClick={() => actualizar()} disabled={ocupado}>{cargando ? 'Actualizando…' : 'Actualizar'}</button></header><Aviso aviso={aviso} onClose={() => setAviso(null)}/><section className="stats" aria-label="Resumen de inventario">{[['total','Equipos activos'],['enBodega','En bodega'],['disponibles','Listos para entregar'],['alquilados','En alquiler']].map(([key,label]) => <article key={key}><span>{label}</span><strong>{resumen ? resumen[key] : '—'}</strong><small>{key === 'enBodega' ? 'Incluye equipos por revisar' : key === 'disponibles' ? 'En bodega y sin pendientes' : key === 'alquilados' ? 'En poder del cliente' : 'Identificados por ID Rubitec'}</small></article>)}</section>
    {vista === 'inventario' && <section className="panel"><div className="panel-header"><div><h2>Equipos registrados</h2><p className="muted">Consulta una ficha para ver especificaciones e historial.</p></div>{tecnico && <button className="primary" onClick={() => setEditor({ ...nuevoEquipo })} disabled={ocupado}>Registrar equipo</button>}</div><div className="toolbar"><label className="search"><Icon name="buscar"/><input aria-label="Buscar por ID Rubitec, serial, marca o modelo" placeholder="Buscar por ID, serial, marca o modelo" value={busqueda} onChange={e => setBusqueda(e.target.value)}/></label><select aria-label="Filtrar por estado" value={filtro} onChange={e => setFiltro(e.target.value)}><option value="todos">Todos los estados</option><option value="disponible">Disponibles para entregar</option><option value="PENDIENTE_REVISION">Pendiente de revisión</option><option value="NO_LISTO">No listo</option></select><label className="checkbox"><input type="checkbox" checked={bajas} onChange={e => setBajas(e.target.checked)}/>Incluir bajas</label></div><div className="table-wrap"><table><thead><tr><th>Equipo</th><th>Serial</th><th>Ubicación</th><th>Condición técnica</th><th>Disponibilidad</th><th><span className="sr-only">Acciones</span></th></tr></thead><tbody>{visibles.map(f => <tr key={f.equipo.idRubitec}><td><strong>{f.equipo.idRubitec}</strong><small>{f.equipo.marca} {f.equipo.modelo}</small></td><td className="mono">{f.equipo.serial}</td><td><Estado value={f.equipo.ubicacion}/>{f.equipo.empresaActual && <small>{f.equipo.empresaActual}</small>}</td><td><Estado value={f.equipo.estadoTecnico}/></td><td>{!f.equipo.activo ? <span className="muted">Dado de baja</span> : f.disponible ? <span className="disponible-text">Disponible</span> : <span className="muted">No disponible</span>}</td><td><button className="text-button" onClick={() => setSeleccion(f.equipo.idRubitec)}>Ver ficha</button></td></tr>)}</tbody></table>{!visibles.length && <div className="empty">{cargando ? 'Cargando equipos…' : catalogo === null ? 'Pulsa Actualizar para cargar el inventario.' : 'No hay equipos que coincidan con esta consulta.'}</div>}</div><footer className="table-footer">{visibles.length} equipo(s) · Una unidad por ID Rubitec</footer></section>}
    {vista === 'movimientos' && <><div className="two-columns"><section className="panel form-panel"><span className="eyebrow">ENTRADAS Y SALIDAS</span><h2>Registrar movimiento</h2>{admin ? <MovimientoForm equipos={equipos} textoEspera={textoEspera} guardar={guardar}/> : <p className="muted">Tu perfil técnico puede consultar los movimientos. Administración registra las entregas y devoluciones.</p>}</section><section className="panel guide-panel"><Icon name="movimientos" size={32}/><h2>Recibir también es revisar</h2><p>Una devolución deja el equipo en bodega y pendiente de revisión técnica.</p><p>Para una salida, debe estar listo y sin pendientes abiertos.</p><div className="callout"><strong>Existencias en bodega: {resumen?.enBodega ?? '—'}</strong><span>Disponibles para entregar: {resumen?.disponibles ?? '—'}</span></div><p className="nota">No se permite devolver dos veces el mismo equipo ni registrar cantidades negativas.</p></section></div><section className="panel"><div className="panel-header"><div><h2>Últimos movimientos</h2><p className="muted">Hasta 200 movimientos recientes. El historial de cada ficha conserva todos sus eventos.</p></div></div><div className="table-wrap"><table><thead><tr><th>Fecha</th><th>Equipo</th><th>Movimiento</th><th>Empresa</th><th>Entrega / recibe</th><th>Soporte</th></tr></thead><tbody>{movimientos.datos.map(m => <tr key={m.idEvento}><td>{fecha(m.fecha)}</td><td><button className="text-button" onClick={() => setSeleccion(m.idRubitec)}>{m.idRubitec}</button></td><td><Estado value={m.tipo}/></td><td>{m.empresa}</td><td>{m.entrega}<small>{m.recibe}</small></td><td>{m.documento || 'Sin referencia'}</td></tr>)}</tbody></table>{!movimientos.datos.length && <div className="empty" role={movimientos.error ? 'alert' : 'status'}>{movimientos.error || (movimientos.cargando ? 'Cargando movimientos…' : 'Todavía no hay movimientos registrados.')}</div>}</div></section></>}
    {vista === 'revisiones' && <div className="two-columns"><section className="panel form-panel"><span className="eyebrow">CONTROL TÉCNICO</span><h2>Registrar revisión</h2>{tecnico ? <RevisionForm equipos={enBodega} textoEspera={textoEspera} guardar={guardar}/> : <p className="muted">El personal técnico registra las pruebas. Puedes consultar sus resultados desde la ficha del equipo.</p>}</section><section className="panel"><div className="panel-header"><div><h2>Equipos por alistar</h2><p className="muted">Pendientes y fallas registrados en bodega.</p></div></div><div className="queue">{enBodega.filter(f => !f.disponible).map(f => <button key={f.equipo.idRubitec} className="queue-item" onClick={() => setSeleccion(f.equipo.idRubitec)}><span><strong>{f.equipo.idRubitec}</strong><small>{f.equipo.marca} {f.equipo.modelo}</small></span><Estado value={f.equipo.estadoTecnico}/></button>)}{!enBodega.some(f => !f.disponible) && <p className="empty">No hay equipos pendientes de alistamiento.</p>}</div></section></div>}
    <footer className="page-footer">RUBITEC · Inventario técnico</footer>
  </main>{editor && <EditorEquipo inicial={editor} textoEspera={textoEspera} guardar={guardar} onClose={() => setEditor(null)}/>} {ficha && <Ficha ficha={ficha} historial={historial} tecnico={tecnico} textoEspera={textoEspera} guardar={guardar} onEdit={() => { setSeleccion(null); setEditor({ ...ficha.equipo }); }} onClose={() => setSeleccion(null)}/>}</div></AvisosContext.Provider>;
}

function MovimientoForm({ equipos, textoEspera, guardar }) {
  const [d, setD] = useState({ idRubitec: '', tipo: 'DEVOLUCION', empresa: '', entrega: '', recibe: '', documento: '', observaciones: '' });
  const opciones = equipos.filter(f => f.equipo.activo && (d.tipo === 'SALIDA' ? f.disponible : f.equipo.ubicacion === 'CLIENTE'));
  const elegido = opciones.find(f => f.equipo.idRubitec === d.idRubitec);
  const cambiar = e => setD({ ...d, [e.target.name]: e.target.value });
  async function submit(e) { e.preventDefault(); if (await guardar(() => request('/movimientos', { method: 'POST', body: { ...d, cantidad: 1 } }), 'Movimiento registrado. Se actualizaron las existencias.')) setD({ ...d, idRubitec: '', empresa: '', documento: '', observaciones: '' }); }
  return <form onSubmit={submit}><Campo label="Tipo de movimiento"><select name="tipo" value={d.tipo} onChange={e => setD({ ...d, tipo: e.target.value, idRubitec: '', empresa: '' })}><option value="DEVOLUCION">Entrada por devolución</option><option value="SALIDA">Salida a alquiler</option></select></Campo><Campo label="Equipo"><select required name="idRubitec" value={d.idRubitec} onChange={e => { const f = opciones.find(f => f.equipo.idRubitec === e.target.value); setD({ ...d, idRubitec: e.target.value, empresa: d.tipo === 'DEVOLUCION' ? f?.equipo.empresaActual || '' : d.empresa }); }}><option value="">Selecciona un equipo</option>{opciones.map(f => <option key={f.equipo.idRubitec} value={f.equipo.idRubitec}>{f.equipo.idRubitec} · {f.equipo.marca} {f.equipo.modelo}</option>)}</select></Campo>{!opciones.length && <p className="nota">No hay equipos elegibles para este movimiento.</p>}{elegido && <div className="inline-summary">Stock físico en bodega: <strong>{elegido.stock}</strong> · Cantidad del movimiento: <strong>1</strong></div>}<Campo label="Empresa cliente"><input name="empresa" value={d.empresa} onChange={cambiar} required maxLength={120} readOnly={d.tipo === 'DEVOLUCION'}/></Campo><div className="form-grid"><Campo label="Quién entrega"><input name="entrega" value={d.entrega} onChange={cambiar} required maxLength={120}/></Campo><Campo label="Quién recibe"><input name="recibe" value={d.recibe} onChange={cambiar} required maxLength={120}/></Campo></div><Campo label="Consecutivo de acta o memorando (opcional)"><input name="documento" value={d.documento} onChange={cambiar} maxLength={120}/></Campo><Campo label="Observaciones (opcional)"><textarea name="observaciones" value={d.observaciones} onChange={cambiar} maxLength={1000} rows={3}/></Campo><button className="primary full" disabled={Boolean(textoEspera) || !elegido}>{textoEspera || 'Guardar movimiento'}</button></form>;
}
function RevisionForm({ equipos, textoEspera, guardar }) {
  const [d, setD] = useState({ id: '', estado: 'NO_LISTO', pruebas: '', hallazgos: '' });
  const cambiar = e => setD({ ...d, [e.target.name]: e.target.value });
  async function submit(e) { e.preventDefault(); const { id, ...body } = d; if (await guardar(() => request(`/equipos/${id}/revisiones`, { method: 'POST', body }), 'Revisión técnica guardada.')) setD({ ...d, pruebas: '', hallazgos: '' }); }
  return <form onSubmit={submit}><Campo label="Equipo en bodega"><select required name="id" value={d.id} onChange={cambiar}><option value="">Selecciona un equipo</option>{equipos.map(f => <option key={f.equipo.idRubitec} value={f.equipo.idRubitec}>{f.equipo.idRubitec} · {f.equipo.marca} {f.equipo.modelo}</option>)}</select></Campo><Campo label="Pruebas realizadas"><textarea required name="pruebas" value={d.pruebas} onChange={cambiar} maxLength={1800} rows={4} placeholder="Describe las pruebas de batería, pantalla, teclado, red…"/></Campo><Campo label="Hallazgos"><textarea required name="hallazgos" value={d.hallazgos} onChange={cambiar} maxLength={1000} rows={3}/></Campo><Campo label="Resultado de alistamiento"><select name="estado" value={d.estado} onChange={cambiar}><option value="NO_LISTO">No listo para entregar</option><option value="LISTO">Listo para entregar</option></select></Campo><p className="nota">Antes de marcar Listo, cierra los pendientes en la ficha y registra las pruebas que respaldan el resultado.</p><button className="primary full" disabled={Boolean(textoEspera) || !d.id}>{textoEspera || 'Guardar revisión'}</button></form>;
}

function Modal({ titulo, children, onClose, ocupado }) {
  const dialogRef = React.useRef(null);
  const { aviso, setAviso } = React.useContext(AvisosContext);
  useEffect(() => { const dialog = dialogRef.current; dialog.showModal(); return () => dialog.close(); }, []);
  return <dialog ref={dialogRef} className="modal" onCancel={e => { e.preventDefault(); if (!ocupado) onClose(); }} aria-label={titulo}><header className="modal-header"><h2>{titulo}</h2><button onClick={onClose} disabled={ocupado} aria-label="Cerrar ventana">×</button></header><div className="modal-body"><Aviso aviso={aviso} onClose={() => setAviso(null)}/>{children}</div></dialog>;
}
function EditorEquipo({ inicial, textoEspera, guardar, onClose }) {
  const ocupado = Boolean(textoEspera);
  const [d, setD] = useState(inicial); const edicion = inicial.version !== undefined;
  const cambiar = e => setD({ ...d, [e.target.name]: e.target.value });
  async function submit(e) {
    e.preventDefault();
    const campos = Object.fromEntries(Object.keys(nuevoEquipo).map(k => [k, d[k] ?? '']));
    campos.ramGb = d.ramGb === '' || d.ramGb == null ? null : Number(d.ramGb);
    if (edicion) { delete campos.idRubitec; campos.version = inicial.version; }
    if (await guardar(() => request(edicion ? `/equipos/${inicial.idRubitec}` : '/equipos', { method: edicion ? 'PUT' : 'POST', body: campos }), edicion ? 'Ficha actualizada. El equipo queda pendiente de revisión.' : 'Equipo registrado en bodega y pendiente de revisión.')) onClose();
  }
  return <Modal titulo={edicion ? `Editar ${inicial.idRubitec}` : 'Registrar equipo'} onClose={onClose} ocupado={ocupado}><form onSubmit={submit}><div className="form-grid"><Campo label="ID Rubitec"><input name="idRubitec" value={d.idRubitec} onChange={cambiar} required readOnly={edicion} pattern="RBT-[0-9]{5,8}" placeholder="RBT-00010" maxLength={12}/></Campo><Campo label="Serial"><input name="serial" value={d.serial} onChange={cambiar} required maxLength={100}/></Campo><Campo label="Tipo"><input name="tipo" value={d.tipo} onChange={cambiar} required maxLength={60}/></Campo><Campo label="Marca"><input name="marca" value={d.marca} onChange={cambiar} required maxLength={80}/></Campo><Campo label="Modelo"><input name="modelo" value={d.modelo} onChange={cambiar} required maxLength={100}/></Campo><Campo label="Procesador"><input name="procesador" value={d.procesador || ''} onChange={cambiar} maxLength={160}/></Campo><Campo label="Gráficos"><input name="graficos" value={d.graficos || ''} onChange={cambiar} maxLength={160} placeholder="Por verificar, si no se conoce"/></Campo><Campo label="RAM instalada (GB)"><input type="number" name="ramGb" value={d.ramGb ?? ''} onChange={cambiar} min={0} max={2048} step={1}/></Campo><Campo label="Almacenamiento"><input name="almacenamiento" value={d.almacenamiento || ''} onChange={cambiar} maxLength={160}/></Campo><Campo label="Sistema operativo"><input name="sistemaOperativo" value={d.sistemaOperativo || ''} onChange={cambiar} maxLength={100}/></Campo></div><p className="nota">El ID es permanente. Los cambios de configuración quedan registrados en el historial.</p><button className="primary full" disabled={ocupado}>{textoEspera || 'Guardar ficha'}</button></form></Modal>;
}
function Ficha({ ficha, historial, tecnico, textoEspera, guardar, onEdit, onClose }) {
  const ocupado = Boolean(textoEspera);
  const e = ficha.equipo; const [apertura, setApertura] = useState(false); const [baja, setBaja] = useState(false);
  const [pendiente, setPendiente] = useState({ falla: '', accion: '', responsable: '' }); const [cierres, setCierres] = useState({});
  const puedeEditar = tecnico && e.activo && e.ubicacion === 'BODEGA';
  async function abrir(event) { event.preventDefault(); if (await guardar(() => request(`/equipos/${e.idRubitec}/pendientes`, { method: 'POST', body: pendiente }), 'Pendiente abierto. El equipo no está listo para entregar.')) { setApertura(false); setPendiente({ falla: '', accion: '', responsable: '' }); } }
  return <Modal titulo={`Ficha · ${e.idRubitec}`} onClose={onClose} ocupado={ocupado}><div className="ficha-top"><div><h3>{e.marca} {e.modelo}</h3><p className="mono muted">{e.serial}</p></div><Estado value={e.estadoTecnico}/></div><div className="ficha-location"><Estado value={e.ubicacion}/><span>{e.empresaActual || 'Bodega RUBITEC'}</span><strong>{!e.activo ? 'Dado de baja' : ficha.disponible ? 'Disponible para entregar' : 'No disponible para entregar'}</strong></div><dl className="specs">{[['Tipo',e.tipo],['Procesador',e.procesador],['Gráficos',e.graficos],['RAM instalada',e.ramGb != null ? `${e.ramGb} GB` : null],['Almacenamiento',e.almacenamiento],['Sistema operativo',e.sistemaOperativo]].map(([label,value]) => <div key={label}><dt>{label}</dt><dd>{value || 'Por verificar'}</dd></div>)}</dl>{puedeEditar && <div className="actions"><button onClick={onEdit} disabled={ocupado}>Editar ficha</button><button onClick={() => setApertura(!apertura)} disabled={ocupado}>Abrir pendiente</button><button className="danger-text" onClick={() => setBaja(true)} disabled={ocupado}>Dar de baja</button></div>}{baja && <div className="confirm-box"><p>¿Dar de baja a {e.idRubitec}? Dejará de estar disponible. Su ficha e historial se conservarán.</p><button className="danger" disabled={ocupado} onClick={async () => { if (await guardar(() => request(`/equipos/${e.idRubitec}`, { method: 'DELETE' }), 'Equipo dado de baja. Se conserva su historial.')) setBaja(false); }}>{textoEspera || 'Confirmar baja'}</button><button onClick={() => setBaja(false)} disabled={ocupado}>Cancelar</button></div>}{apertura && <form className="subform" onSubmit={abrir}><h3>Nuevo pendiente</h3>{[['falla','Falla o novedad'],['accion','Acción requerida'],['responsable','Responsable']].map(([name,label]) => <Campo label={label} key={name}><input required value={pendiente[name]} onChange={ev => setPendiente({ ...pendiente, [name]: ev.target.value })} maxLength={name === 'responsable' ? 100 : 500}/></Campo>)}<button className="primary" disabled={ocupado}>{textoEspera || 'Guardar pendiente'}</button></form>}<h3 className="section-title">Pendientes <span className="count">{ficha.pendientesAbiertos} abiertos</span></h3>{!ficha.pendientes.length && <p className="muted">Sin pendientes registrados.</p>}{ficha.pendientes.map(p => <article className="pending-card" key={p.idPendiente}><div className="pending-header"><strong>{p.falla}</strong><span className={`badge ${p.cerrado ? 'listo' : 'no_listo'}`}>{p.cerrado ? 'Cerrado' : 'Abierto'}</span></div><p>{p.accion}</p><small className="muted">Responsable: {p.responsable}</small>{p.cerrado ? <p className="resolution">{p.accionRealizada} · {fecha(p.fechaCierre)}</p> : puedeEditar && <form className="close-pending" onSubmit={async ev => { ev.preventDefault(); await guardar(() => request(`/pendientes/${p.idPendiente}`, { method: 'PATCH', body: { accionRealizada: cierres[p.idPendiente] || '' } }), 'Pendiente cerrado. Registra una revisión antes de entregar el equipo.'); }}><Campo label="Acción realizada para cerrar"><input required maxLength={1000} value={cierres[p.idPendiente] || ''} onChange={ev => setCierres({ ...cierres, [p.idPendiente]: ev.target.value })}/></Campo><button disabled={ocupado}>{textoEspera || 'Cerrar pendiente'}</button></form>}</article>)}<h3 className="section-title">Historial del equipo</h3>{historial.error ? <p className="texto-error" role="alert">{historial.error}</p> : historial.cargando ? <p role="status">Cargando historial…</p> : <ol className="timeline">{historial.datos.map(h => <li key={h.idEvento}><div className="timeline-heading"><strong>{etiquetas[h.tipo] || h.tipo}</strong><time dateTime={h.fecha}>{fecha(h.fecha)}</time></div><p>{h.detalle}</p>{h.empresa && <p>Empresa: {h.empresa} · Entrega: {h.entrega} · Recibe: {h.recibe}</p>}{h.documento && <p>Soporte: {h.documento}</p>}<small>{h.usuario} · <span className="mono">{h.idEvento}</span></small></li>)}</ol>}</Modal>;
}

createRoot(document.getElementById('root')).render(<React.StrictMode><App/></React.StrictMode>);
