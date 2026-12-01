'use strict';
/* Sesión, navegación y servicios compartidos por los módulos Vanilla. */
const Sesion = (() => {
    let sesion;
    const grupos = [
        ['1. Personas y Roles', [['persona','Personas','♟'],['unidad_persona','Propietarios / Residentes','♙'],['empleado','Empleados','▣'],['proveedor','Proveedores','◆'],['usuario','Usuarios y Roles','⛨']]],
        ['2. Estructura', [['condominio','Condominio','▤'],['bloque','Bloques / Torres','▥'],['unidad','Unidades','▦'],['area_comun','Áreas Comunes','◇']]],
        ['3. Operación', [['limpieza','Ocupación y Limpieza','✧'],['incidencia','Incidencias','⚠'],['bitacora','Bitácora','≡']]],
        ['4. Finanzas', [['periodo','Periodos y Liquidación','▣'],['recibo','Recibos','▤'],['pago','Pagos','▰'],['gasto','Gastos','◈'],['categoria_gasto','Categorías de Gasto','◆'],['reportes','Reportes','▥']]],
        ['5. Sistema', [['configuracion','Configuración','⚙']]]
    ];
    let condominio = localStorage.getItem('condominioPanel');
    let listaCondominios = [];
    let contexto;
    let cambios;
    let estadoEnVivo = false;
    const suscribir = callback => document.addEventListener('condo:cambio', callback);
    const seleccion = () => condominio;
    const condominios = () => listaCondominios;

    /* Incluye condominios vacíos si la cuenta puede leer el catálogo de estructura. */
    function prepararContexto(cuenta, recargar=false) {
        if(!contexto||recargar) contexto=(async()=>{
            const limitado=['PROPIETARIO','RESIDENTE','LIMPIEZA','CONSULTA'].includes(cuenta.rol);
            const visibles=limitado||condominio==null?await pedir('/api/unidades/visibles'):[];
            const lista=!limitado ? await pedir('/api/condominios') :
                [...new Map(visibles.map(u=>[u.idCondominio,{id:u.idCondominio,nombre:u.condominio}])).values()];
            const solicitado=recargar?null:new URLSearchParams(location.search).get('condominio');
            if(solicitado&&lista.some(c=>String(c.id)===solicitado)) condominio=solicitado;
            if(condominio==null) {
                const totales=new Map();
                for(const u of visibles) totales.set(u.idCondominio,(totales.get(u.idCondominio)||0)+1);
                condominio=String([...totales].sort((a,b)=>b[1]-a[1])[0]?.[0]??lista[0]?.id??'');
            }
            if(condominio&&!lista.some(c=>String(c.id)===condominio)) condominio='';
            listaCondominios=lista;
            localStorage.setItem('condominioPanel',condominio);
            return lista;
        })().catch(error=>{contexto=null;throw error;});
        return contexto;
    }
    function evento(nombre, detail) {
        document.dispatchEvent(new CustomEvent('condo:'+nombre,{detail}));
    }
    function conectar(cuenta) {
        if (!cuenta.autenticado || ['PROPIETARIO','RESIDENTE','LIMPIEZA'].includes(cuenta.rol) || cambios) return;
        cambios = new EventSource('/api/cambios');
        const estado = conectado => { estadoEnVivo = conectado; evento('conexion',conectado); };
        cambios.onopen = () => { estado(true); evento('cambio'); };
        cambios.onerror = () => estado(false);
        cambios.addEventListener('cambio', () => evento('cambio'));
    }

    const normalizar = valor => String(valor ?? '').normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
    const coincide = (texto, termino) => normalizar(texto).includes(normalizar(termino).trim());
    function buscar(entrada, pintar) {
        entrada.addEventListener('input', () => pintar(entrada.value));
    }
    async function abrir(pagina) {
        sesion ||= leer();
        const cuenta = await sesion;
        if (pagina === 'index') return cuenta;
        if (!cuenta.autenticado) { location.replace('/login.html'); throw new Error('Inicia sesión'); }
        const autorizada = pagina === 'dashboard' ? !['LIMPIEZA','PROPIETARIO','RESIDENTE'].includes(cuenta.rol) : cuenta.modulos.some(m => m.pagina === pagina);
        if (!autorizada) { location.replace(destino(cuenta.rol)); throw new Error('Tu rol no permite abrir esta página'); }
        return cuenta;
    }
    const destino = rol => rol==='LIMPIEZA' ? '/unidad.html?limpieza=1' : ['PROPIETARIO','RESIDENTE'].includes(rol) ? '/unidad.html' : '/inicio.html';
    function cerrarSesionLocal() {
        sesion=null;
        contexto=null;
        cambios?.close();
        if(document.body.dataset.pagina!=='index') location.replace('/index.html');
    }
    async function leer() { return pedir('/api/acceso/sesion'); }
    async function pedir(url, options = {}) {
        const method = options.method || 'GET';
        const headers = new Headers(options.headers);
        let body = options.body;
        if (!['GET','HEAD'].includes(method)) {
            const actual = await leer();
            headers.set('X-CSRF-Token', actual.csrf);
            if (body != null && !(body instanceof FormData)) { headers.set('Content-Type','application/json'); body = JSON.stringify(body); }
        }
        const response = await fetch(url,{...options,method,headers,body});
        if(response.status===401&&new URL(url,location.href).pathname!=='/api/acceso/login') cerrarSesionLocal();
        if (response.ok && options.archivo) return response;
        const data = response.headers.get('Content-Type')?.includes('json') ? await response.json() : null;
        if (!response.ok) {
            const detalles=data?.detalles ? Object.values(data.detalles).join(' · ') : '';
            const error=new Error(detalles || data?.message || data?.mensaje || 'HTTP '+response.status);
            error.status=response.status;
            throw error;
        }
        if (options.notificar !== false) notificarPeticion(url,method,data);
        return data;
    }
    async function menu() {
        const pagina = document.body.dataset.pagina;
        const caja = document.querySelector('#navbar');
        if (!caja) return;
        try {
            const cuenta = await abrir(pagina);
            conectar(cuenta);
            const pantalla = new URLSearchParams(location.search).get('limpieza')==='1' ? 'limpieza' : pagina;
            const acceso = new Map(cuenta.modulos.map(m => [m.pagina,m]));
            const marca = nodo('div','marca-menu');
            const insignia = nodo('span','insignia-menu','▥');
            insignia.setAttribute('aria-hidden','true');
            const rotulo = nodo('div');
            const residencial = nodo('small','','Gestión Multi-Condominio');
            const nombreMarca=nodo('strong','','Habitad');
            nombreMarca.append(nodo('span','marca-ex','EX'));
            rotulo.append(nombreMarca,residencial);
            marca.append(insignia,rotulo);
            const buscarMenu = nodo('input','buscar-modulos');
            buscarMenu.type = 'search';
            buscarMenu.placeholder = 'Buscar módulos';
            buscarMenu.setAttribute('aria-label','Buscar módulos');
            const nav = nodo('nav');
            nav.setAttribute('aria-label','Módulos');
            let actual = 'Panel general';
            let seccionActual = 'Vista general';
            function vinculo([id,texto,icono], seccion) {
                const enlace = nodo('a');
                enlace.href = id==='limpieza' ? '/unidad.html?limpieza=1' : '/'+id+'.html';
                const figura = nodo('span','icono-menu',icono);
                figura.setAttribute('aria-hidden','true');
                enlace.append(figura,nodo('span','',texto));
                if (pantalla === id) {
                    enlace.setAttribute('aria-current','page');
                    actual=texto;
                    seccionActual=seccion;
                }
                return enlace;
            }
            if (!['LIMPIEZA','PROPIETARIO','RESIDENTE'].includes(cuenta.rol)) nav.append(vinculo(['dashboard','Panel General','◩'],'Vista general'));
            for (const [titulo, orden] of grupos) {
                const enlaces = orden.filter(([id]) => id==='limpieza' ? ['ADMIN','LIMPIEZA'].includes(cuenta.rol)&&cuenta.permisos.includes('LIMPIEZA') :
                    acceso.has(id)&&!(id==='unidad'&&cuenta.rol==='LIMPIEZA'));
                if (!enlaces.length) continue;
                const seccion = nodo('section');
                seccion.append(nodo('h2','',titulo),...enlaces.map(item=>vinculo(item,titulo)));
                nav.append(seccion);
            }
            buscar(buscarMenu, valor => {
                for (const enlace of nav.querySelectorAll('a')) enlace.hidden = !coincide(enlace.textContent,valor);
                for (const seccion of nav.querySelectorAll('section')) seccion.hidden = !seccion.querySelector('a:not([hidden])');
            });
            const salir = nodo('button','cerrar-sesion','Cerrar sesión');
            salir.type='button';
            salir.addEventListener('click', async () => {
                try { await pedir('/api/acceso/salir',{method:'POST'}); location.replace('/login.html'); }
                catch (error) { window.notificarExito('Sesión',error.message,'danger'); }
            });
            caja.append(marca,buscarMenu,nav,salir);

            const arriba = nodo('header','barra-superior');
            const menuMovil = nodo('button','barra-icono menu-movil','☰');
            menuMovil.setAttribute('aria-label','Mostrar menú');
            menuMovil.setAttribute('aria-expanded','false');
            const fondo = nodo('button','fondo-menu');
            fondo.setAttribute('aria-label','Cerrar menú');
            const movil = abrir => {
                caja.classList.toggle('menu-abierto',abrir);
                fondo.hidden=!abrir;
                menuMovil.setAttribute('aria-expanded',String(abrir));
            };
            menuMovil.onclick=()=>movil(!caja.classList.contains('menu-abierto'));
            fondo.onclick=()=>movil(false);
            fondo.hidden=true;
            document.addEventListener('keydown', e=>{ if(e.key==='Escape') movil(false); });
            const ruta = nodo('div','ruta-actual');
            ruta.append(nodo('small','',seccionActual),nodo('strong','',actual));
            const vivo = nodo('span','estado-vivo');
            const verEstado = activo => { vivo.textContent=activo?'● Cambios en vivo':'○ Sin conexión en vivo'; vivo.classList.toggle('en-linea',activo); evento('estado',activo); };
            document.addEventListener('condo:conexion',e=>verEstado(e.detail));
            verEstado(estadoEnVivo);
            if (['PROPIETARIO','RESIDENTE','LIMPIEZA'].includes(cuenta.rol)) vivo.hidden=true;
            const selector = nodo('select','condominio-global');
            selector.setAttribute('aria-label','Condominio');
            selector.hidden=true;
            selector.addEventListener('change', () => {
                condominio=selector.value;
                localStorage.setItem('condominioPanel',condominio);
                residencial.textContent=selector.selectedOptions[0].text;
                evento('condominio',condominio);
            });
            const controles = nodo('div','barra-controles');
            controles.append(vivo,selector);
            if (acceso.has('persona') || acceso.has('empleado')) {
                const whats = nodo('button','boton-whatsapp','WhatsApp');
                whats.onclick=()=>window.abrirModalWhatsapp();
                controles.append(whats);
            }
            const campana = nodo('button','barra-icono campana','🔔');
            campana.hidden=cuenta.rol==='LIMPIEZA';
            campana.setAttribute('aria-label','Notificaciones');
            campana.append(nodo('b','contador-alertas','0'));
            campana.onclick=()=>bandeja(cuenta);
            const usuario = nodo(acceso.has('configuracion')?'a':'span','chip-usuario');
            if (usuario.tagName==='A') usuario.href='/configuracion.html';
            usuario.append(nodo('span','avatar',cuenta.nombre.slice(0,1)),nodo('span','chip-nombre',cuenta.nombre));
            usuario.title=cuenta.nombreRol;
            controles.append(campana,usuario);
            arriba.append(menuMovil,ruta,controles);
            caja.after(fondo,arriba);
            if (acceso.has('condominio') || acceso.has('unidad') || cuenta.rol==='CONSULTA') {
                /* Mantiene la selección cuando se agregan o retiran condominios en otra sesión. */
                const pintarSelector=async(recargar=false)=>{
                    const seleccionAnterior=condominio;
                    const catalogoAnterior=JSON.stringify(listaCondominios.map(c=>[c.id,c.nombre]));
                    const lista=await prepararContexto(cuenta,recargar);
                    selector.replaceChildren(new Option('Todos los condominios',''),...lista.map(c=>new Option(c.nombre,c.id)));
                    selector.value=condominio;
                    selector.hidden=!lista.length;
                    residencial.textContent=condominio ? selector.selectedOptions[0].text : 'Gestión Multi-Condominio';
                    const catalogoNuevo=JSON.stringify(lista.map(c=>[c.id,c.nombre]));
                    if(!recargar||seleccionAnterior!==condominio||catalogoAnterior!==catalogoNuevo) evento('condominio',condominio);
                };
                const errorContexto=error=>window.notificarExito('Condominios',error.message,'danger');
                await pintarSelector().catch(errorContexto);
                suscribir(()=>pintarSelector(true).catch(errorContexto));
            }
            if(cuenta.rol!=='LIMPIEZA') cargarBandeja(cuenta);
        } catch (error) {
            const mensaje=document.querySelector('#mensaje');
            if(mensaje) mensaje.textContent=error.message;
        }
    }

    function nodo(tag, clase, texto) {
        const elemento=document.createElement(tag);
        if(clase) elemento.className=clase;
        if(texto!=null) elemento.textContent=texto;
        return elemento;
    }

    const permitirWhatsApp = cuenta => cuenta.modulos.some(m=>['persona','empleado'].includes(m.pagina));
    const categorias={LIMPIEZA:'Limpieza',INCIDENCIAS:'Incidencias',FINANZAS:'Finanzas',SISTEMA:'Sistema'};
    let bandejaLocal=[], bandejaUsuario, dialogoAlertas, filtroAlerta='', baseAlertas=[];
    const alertaDelAmbito = a=>!condominio||a.idCondominio==null||String(a.idCondominio)===condominio;

    /* La campana y sus acciones siguen el mismo ámbito que las tablas. */
    function actualizarCampana() {
        document.querySelectorAll('.contador-alertas').forEach(n=>{
            const total=bandejaLocal.filter(a=>alertaDelAmbito(a)&&!a.leida).length;
            n.textContent=total;
            n.hidden=total===0;
            n.parentElement.setAttribute('aria-label',total?'Notificaciones ('+total+' sin leer)':'Notificaciones');
        });
        if(dialogoAlertas?.open) pintarAlertas();
    }
    function persistir() {
        localStorage.setItem('notificaciones:'+bandejaUsuario,JSON.stringify({alertas:bandejaLocal,base:baseAlertas}));
        actualizarCampana();
    }
    function registrarAlerta(alerta) {
        if (!bandejaUsuario) return;
        bandejaLocal=[{idCondominio:condominio||null,...alerta,leida:false,hora:Date.now()},...bandejaLocal].slice(0,25);
        persistir();
    }
    async function cargarBandeja(cuenta) {
        bandejaUsuario=cuenta.id;
        try {
            const datos=JSON.parse(localStorage.getItem('notificaciones:'+bandejaUsuario) || '{}');
            bandejaLocal=(datos.alertas||[]).slice(0,25);
            baseAlertas=datos.base||[];
        } catch {}
        actualizarCampana();
        async function sincronizar() {
            const clave=condominio??'';
            const mod=pagina=>cuenta.modulos.some(m=>m.pagina===pagina);
            const [unidades, incidencias]=await Promise.all([
                cuenta.permisos.includes('LIMPIEZA')||mod('recibo')&&mod('condominio')
                    ? pedir('/api/unidades/visibles') : [],
                mod('incidencia') ? pedir('/api/incidencias') : []
            ]);
            const pendientes = [];
            for(const u of unidades.filter(u=>u.estadoLimpieza===2&&alertaDelAmbito(u))) {
                pendientes.push({id:'limpieza-'+u.id,idCondominio:u.idCondominio,titulo:'Unidad '+u.numero+' sucia',mensaje:u.bloque,categoria:'LIMPIEZA',contexto:{idUnidad:u.id,unidad:u.numero,estado:'sucia'}});
            }
            for(const i of incidencias.filter(i=>i.estado!==3&&(!condominio||String(i.condominio.id)===condominio))) {
                pendientes.push({id:'incidencia-'+i.id,idCondominio:i.condominio.id,titulo:i.titulo,mensaje:i.ubicacion,categoria:'INCIDENCIAS',contexto:{idUnidad:i.unidad?.id,unidad:i.ubicacion}});
            }
            if(mod('recibo')&&mod('condominio')) {
                const plano=await pedir('/api/panel/plano');
                for(const u of plano.filter(u=>u.vencida&&(!condominio||String(u.idCondominio)===condominio))) {
                    pendientes.push({id:'deuda-'+u.id,idCondominio:u.idCondominio,titulo:'Recibo vencido · '+u.numero,mensaje:u.bloque,categoria:'FINANZAS',contexto:{idUnidad:u.id,unidad:u.numero}});
                }
            }
            if(clave!==(condominio??'')) return;
            const previas=new Set(baseAlertas.find(e=>e.clave===clave)?.ids||[]);
            const visibles=new Set(bandejaLocal.map(a=>a.id));
            const nuevas=pendientes.filter(a=>!previas.has(a.id)&&!visibles.has(a.id))
                .sort((a,b)=>Number(a.categoria==='LIMPIEZA')-Number(b.categoria==='LIMPIEZA'))
                .map(a=>({...a,hora:Date.now(),leida:false}));
            baseAlertas=[{clave,ids:pendientes.map(a=>a.id)},...baseAlertas.filter(e=>e.clave!==clave)];
            bandejaLocal=[...nuevas,...bandejaLocal].slice(0,25);
            persistir();
        }
        let turno=Promise.resolve();
        const actualizar=()=>{turno=turno.catch(()=>{}).then(sincronizar).catch(()=>{});};
        suscribir(actualizar);
        document.addEventListener('condo:condominio',()=>{actualizarCampana();actualizar();});
        actualizar();
    }
    const hora = new Intl.DateTimeFormat('es-PE',{hour:'2-digit',minute:'2-digit',timeZone:'America/Lima'});
    const money = new Intl.NumberFormat('es-PE',{style:'currency',currency:'PEN'});
    function contextoUnidad(u) {
        return {unidad:u.numero,propietario:u.contacto||u.ocupante,telefono:u.telefono,monto:u.deuda==null?'':money.format(u.deuda),estado:u.estadoLimpieza===2?'sucia':'limpia'};
    }
    function modal(titulo) {
        const dialogo=nodo('dialog','modal-servicio');
        const encabezado=nodo('header','modal-titulo');
        const heading=nodo('h2','',titulo);
        heading.id='modal-'+titulo.toLowerCase().replace(/[^a-z]/g,'');
        const cerrar=nodo('button','boton-discreto','×');
        cerrar.setAttribute('aria-label','Cerrar '+titulo.toLowerCase());
        cerrar.onclick=()=>dialogo.close();
        dialogo.setAttribute('aria-labelledby',heading.id);
        encabezado.append(heading,cerrar);
        dialogo.append(encabezado);
        document.body.append(dialogo);
        return dialogo;
    }
    let cuerpoAlertas, tabsAlertas, accionesAlertas, whatsAlertas;
    function bandeja(cuenta) {
        if(!dialogoAlertas) {
            dialogoAlertas=modal('Notificaciones');
            accionesAlertas=nodo('div','acciones-alertas');
            for(const [texto,accion] of [
                ['✓ Marcar leídas',()=>bandejaLocal.filter(alertaDelAmbito).forEach(a=>a.leida=true)],
                ['🧹 Limpiar leídas',()=>{bandejaLocal=bandejaLocal.filter(a=>!alertaDelAmbito(a)||!a.leida);}],
                ['🗑 Limpiar todo',()=>{bandejaLocal=bandejaLocal.filter(a=>!alertaDelAmbito(a));}]
            ]) {
                const boton=nodo('button','boton-discreto',texto);
                boton.onclick=()=>{accion();persistir();};
                accionesAlertas.append(boton);
            }
            tabsAlertas=nodo('div','filtros-alertas');
            for(const [valor,texto] of [['','Todas'],...Object.entries(categorias).filter(([k])=>k!=='SISTEMA')]) {
                const boton=nodo('button','boton-discreto',texto);
                boton.dataset.categoria=valor;
                boton.onclick=()=>{filtroAlerta=valor;pintarAlertas();};
                tabsAlertas.append(boton);
            }
            cuerpoAlertas=nodo('ul','lista-alertas');
            whatsAlertas=permitirWhatsApp(cuenta);
            dialogoAlertas.append(accionesAlertas,tabsAlertas,cuerpoAlertas);
        }
        dialogoAlertas.showModal();
        pintarAlertas();
    }
    function pintarAlertas() {
        for(const boton of tabsAlertas.children) boton.setAttribute('aria-pressed',String(boton.dataset.categoria===filtroAlerta));
        const locales=bandejaLocal.filter(alertaDelAmbito);
        for(const boton of accionesAlertas.children) boton.disabled=!locales.length;
        const alertas=locales.filter(a=>!filtroAlerta||a.categoria===filtroAlerta);
        cuerpoAlertas.replaceChildren(...alertas.map(a=>{
            const fila=nodo('li',a.leida?'leida':'');
            const datos=nodo('div');
            datos.append(nodo('small','', (categorias[a.categoria]||a.categoria)+' · '+hora.format(a.hora)),nodo('strong','',a.titulo),nodo('p','',a.mensaje));
            fila.append(datos);
            if(whatsAlertas) {
                const whats=nodo('button','boton-whatsapp','💬 Enviar por WhatsApp');
                whats.onclick=()=>window.abrirModalWhatsapp({...a.contexto,categoria:a.categoria});
                fila.append(whats);
            }
            const descartar=nodo('button','boton-discreto','🧹');
            descartar.setAttribute('aria-label','Descartar '+a.titulo);
            descartar.onclick=()=>{bandejaLocal=bandejaLocal.filter(o=>o!==a);persistir();};
            fila.append(descartar);
            return fila;
        }));
        if(!alertas.length) cuerpoAlertas.append(nodo('li','bandeja-vacia','No hay notificaciones.'));
    }

    const toastVisible = [];
    let contenedorToast, limpiezaToast;
    window.notificarExito = function(titulo,mensaje,tipo='success',categoria='SISTEMA',guardar=true) {
        if(!contenedorToast) {
            contenedorToast=nodo('section','');
            contenedorToast.id='toast-container';
            contenedorToast.setAttribute('aria-live','polite');
            limpiezaToast=nodo('button','limpiar-toast');
            limpiezaToast.onclick=()=>[...toastVisible].forEach(cerrarToast);
            contenedorToast.append(limpiezaToast);
            document.body.append(contenedorToast);
        }
        if(toastVisible.length===4) cerrarToast(toastVisible[0]);
        const tarjeta=nodo('article','toast toast-'+tipo);
        const cabecera=nodo('div','toast-cabecera');
        const cerrar=nodo('button','boton-discreto','×');
        cerrar.setAttribute('aria-label','Cerrar alerta');
        cerrar.onclick=()=>cerrarToast(tarjeta);
        cabecera.append(nodo('b','',categoria),nodo('time','',hora.format(Date.now())),cerrar);
        const progreso=nodo('div','toast-progreso');
        progreso.addEventListener('animationend',()=>cerrarToast(tarjeta));
        tarjeta.append(cabecera,nodo('strong','',titulo),nodo('p','',mensaje),progreso);
        toastVisible.push(tarjeta);
        contenedorToast.append(tarjeta);
        contarToast();
        if(guardar&&tipo!=='danger') registrarAlerta({id:'evento-'+Date.now()+'-'+Math.random(),titulo,mensaje,categoria});
    };
    function contarToast() {
        limpiezaToast.textContent='🧹 Limpiar alertas en pantalla ('+toastVisible.length+')';
        limpiezaToast.hidden=toastVisible.length<2;
    }
    function cerrarToast(tarjeta) {
        const i=toastVisible.indexOf(tarjeta);
        if(i>=0) toastVisible.splice(i,1);
        tarjeta.remove();
        contarToast();
    }

    const entidades={'unidades':'Unidad','unidad-personas':'Asignación','personas':'Persona','pagos':'Pago','periodos':'Periodo','incidencias':'Incidencia','condominios':'Condominio','bloques':'Bloque','areas-comunes':'Área común','empleados':'Empleado','proveedores':'Proveedor','gastos':'Gasto','categorias-gasto':'Categoría de gasto','recibos':'Recibo','acceso':'Cuenta','correos':'Correo SMTP','configuracion':'Configuración'};
    function notificarPeticion(url,metodo,data) {
        if(!['POST','PUT','DELETE'].includes(metodo)) return;
        const ruta=new URL(url,location.href);
        if(ruta.origin!==location.origin) return;
        const [,api,entidad,...resto]=ruta.pathname.split('/');
        if(api!=='api'||!entidades[entidad]||['login','salir','registro'].includes(resto[0])) return;
        const operacion=resto.at(-1);
        const especial={limpieza:'Estado de limpieza actualizado',liquidar:'Recibos generados',revertir:'Liquidación revertida',cerrar:'Periodo cerrado',validar:'Pago validado',rechazar:'Pago rechazado',comprobante:'Comprobante guardado',perfil:'Cuenta actualizada',recordatorio:'Recordatorios procesados','actualizar-moras':'Moras actualizadas',whatsapp:'Plantillas WhatsApp guardadas'};
        const categoria=operacion==='limpieza'?'LIMPIEZA':entidad==='incidencias'?'INCIDENCIAS':['pagos','periodos','recibos','gastos'].includes(entidad)?'FINANZAS':'SISTEMA';
        const id=resto.find(x=>/^\d+$/.test(x)) || data?.id;
        const referencia=data?.nroRecibo||data?.numero||data?.titulo||data?.nombre|| (id?'#'+id:'');
        const titulo=especial[operacion]||{POST:'Registro creado',PUT:'Cambios guardados',DELETE:'Registro eliminado'}[metodo];
        window.notificarExito(titulo,[entidades[entidad],referencia].filter(Boolean).join(' · '),'success',categoria,operacion!=='whatsapp-evento');
    }

    const plantillas={
        LIMPIEZA:['Aviso de Unidad Sucia / Limpieza','Hola {propietario}. La unidad {unidad} requiere atención de limpieza.'],
        MORA:['Recordatorio de Recibo Vencido','Hola {propietario}. La unidad {unidad} tiene un saldo pendiente de {monto} del periodo {periodo}.'],
        INCIDENCIAS:['Seguimiento de Incidencia','Hola {propietario}. Te escribimos para dar seguimiento a la incidencia de la unidad {unidad}.'],
        PAGO:['Confirmación de Pago','Hola {propietario}. Confirmamos el pago de {monto} de la unidad {unidad} para el periodo {periodo}.']
    };
    async function leerPlantillas() {
        const cuenta=await abrir(document.body.dataset.pagina);
        if(!cuenta.modulos.some(m=>m.pagina==='configuracion')) return {};
        return pedir('/api/configuracion/whatsapp');
    }
    function telefonoWhatsApp(valor) {
        const digitos=String(valor??'').replace(/\D/g,'');
        return digitos.length===9?'51'+digitos:digitos.length>=10&&digitos.length<=15?digitos:'';
    }
    window.abrirModalWhatsapp = async function(contexto={}) {
        const dialogo=modal('Enviar WhatsApp');
        const form=nodo('form','form-whatsapp');
        const selector=nodo('select');
        selector.required=true;
        const plantilla=nodo('select');
        const mensaje=nodo('textarea');
        mensaje.rows=6;mensaje.required=true;mensaje.maxLength=2000;
        const estado=nodo('p','form-estado');
        estado.setAttribute('role','status');
        const boton=nodo('button','boton-whatsapp','Abrir WhatsApp');
        function campo(texto,entrada) { const l=nodo('label','campo',texto); l.append(entrada); return l; }
        form.append(campo('Destinatario',selector),campo('Plantilla',plantilla),campo('Mensaje',mensaje),estado,boton);
        dialogo.append(form);
        dialogo.addEventListener('close',()=>dialogo.remove(),{once:true});
        dialogo.showModal();
        boton.disabled=true;
        const personas=new Map();
        let textos={};
        function completar() {
            const x={...contexto};
            if(personas.has(selector.value)) x.propietario=personas.get(selector.value).nombre;
            const texto=contexto.texto&&plantilla.value===contexto.plantilla?contexto.texto:textos[plantilla.value]||plantillas[plantilla.value][1];
            mensaje.value=texto.replace(/\{(unidad|propietario|monto|periodo|estado)\}/g,(_,k)=>x[k]||'');
        }
        try {
            const cuenta=await abrir(document.body.dataset.pagina);
            if(!permitirWhatsApp(cuenta)) throw new Error('Tu rol no tiene acceso a los contactos');
            const mod=id=>cuenta.modulos.some(m=>m.pagina===id);
            const cargarContactos = () => pedir('/api/contactos/whatsapp'+(condominio?'?condominio='+encodeURIComponent(condominio):''));
            const [contactos,personal,guardadas,plano]=await Promise.all([
                mod('persona')?cargarContactos():[],
                mod('empleado')?pedir('/api/empleados'):[],
                leerPlantillas().catch(()=>({})),
                contexto.idUnidad ? pedir('/api/panel/plano').catch(()=>[]) : []
            ]);
            if(!dialogo.open) return;
            textos=guardadas;
            const datosUnidad=plano.find(u=>u.id===contexto.idUnidad);
            if(datosUnidad) {
                const propios=Object.fromEntries(Object.entries(contexto).filter(([,v])=>v!=null&&v!==''));
                contexto={...contextoUnidad(datosUnidad),...propios};
            }
            const agregar=(nombre,telefono,rol)=>{
                const numero=telefonoWhatsApp(telefono);
                if(numero&&!personas.has(numero)) personas.set(numero,{nombre,rol});
            };
            agregar(contexto.propietario||'Contacto de la unidad',contexto.telefono,'Unidad '+(contexto.unidad||''));
            for(const p of contactos) agregar(p.nombre,p.telefono,p.rol==='PROPIETARIO'?'Propietario':'Residente');
            for(const e of personal.filter(e=>e.estado!=='INACTIVO'&&/limpieza/i.test(e.cargo)
                &&(!condominio||String(e.condominio?.id)===condominio))) {
                agregar([e.persona?.nombres,e.persona?.apellidos].filter(Boolean).join(' '),e.persona?.telefono,'Limpieza');
            }
            selector.replaceChildren(new Option('Seleccionar destinatario',''),...Array.from(personas,([numero,p])=>new Option(p.nombre+' · '+p.rol,numero)));
            if(telefonoWhatsApp(contexto.telefono)) selector.value=telefonoWhatsApp(contexto.telefono);
            plantilla.replaceChildren(...Object.entries(plantillas).map(([id,p])=>new Option(p[0],id)));
            plantilla.value=contexto.plantilla || ({FINANZAS:'MORA',INCIDENCIAS:'INCIDENCIAS'}[contexto.categoria]) || 'LIMPIEZA';
            selector.onchange=completar;
            plantilla.onchange=completar;
            completar();
            boton.disabled=!personas.size;
            if(!personas.size) estado.textContent='No hay contactos con teléfono móvil válido.';
        } catch(error) { estado.textContent=error.message; }
        form.onsubmit=async e=>{
            e.preventDefault();
            if(!selector.value||!mensaje.value.trim()) return;
            window.open('https://wa.me/'+selector.value+'?text='+encodeURIComponent(mensaje.value.trim()),'_blank','noopener,noreferrer');
            dialogo.close();
            try { await pedir('/api/bitacora/whatsapp-evento',{method:'POST',notificar:false}); }
            catch(error) { window.notificarExito('Bitácora',error.message,'warning','SISTEMA',false); }
            window.notificarExito('WhatsApp abierto','Revisa el mensaje en WhatsApp antes de enviarlo.','whatsapp');
        };
    };

    function buscarSelectores() {
        for (const select of document.querySelectorAll('select')) {
            const entrada = document.createElement('input');
            const etiqueta = select.labels?.[0];
            const nombre = [...(etiqueta?.childNodes ?? [])].filter(n => n.nodeType === Node.TEXT_NODE)
                .map(n => n.textContent.trim()).filter(Boolean).join(' ') || 'opciones';
            entrada.type = 'search';
            entrada.className = 'buscar-opciones';
            entrada.placeholder = 'Buscar opciones';
            entrada.setAttribute('aria-label', 'Buscar en ' + nombre);
            entrada.autocomplete = 'off';
            if (etiqueta?.contains(select)) {
                const grupo = document.createElement('div');
                grupo.className = 'selector-filtrable';
                etiqueta.before(grupo);
                grupo.append(entrada, etiqueta);
            } else {
                select.before(entrada);
            }

            function filtrar() {
                const opciones = Array.from(select.options).filter(o => o.value);
                entrada.hidden = opciones.length <= 1;
                if (entrada.hidden) entrada.value = '';
                for (const opcion of opciones) opcion.hidden = !coincide(opcion.text, entrada.value);
            }
            buscar(entrada, filtrar);
            select.addEventListener('change', () => { entrada.value = ''; filtrar(); });
            select.form?.addEventListener('reset', () => { entrada.value = ''; filtrar(); });
            new MutationObserver(filtrar).observe(select, {childList:true, subtree:true});
            filtrar();
        }
    }

    document.addEventListener('DOMContentLoaded', () => { buscarSelectores(); menu(); });
    return {abrir,pedir,destino,buscar,coincide,suscribir,seleccion,condominios,prepararContexto,nodo,modal,plantillas,contextoUnidad,conectado:()=>estadoEnVivo};
})();


// Tablas y editores que usan plantillas declaradas en su propia vista.
const Tablas = {
    iniciar(API, personalizar = () => {}) {
        const pagina = document.body.dataset.pagina;
        const form = document.querySelector('#formulario');
        const campos = Array.from(form?.elements ?? []).filter(c => c.name);
        const editor = document.querySelector('#editor');
        const mensaje = document.querySelector('#mensaje');
        const buscar = document.querySelector('#buscar');
        const filtro = document.querySelector('#filtro');
        const hooks = {};
        let datos = [], fuentes={}, cuenta, modulo, actual, tipos = new Map(), carga=0, cargado=false;
        const lista = document.querySelector('#filas');
        const tabla=new TablaMDC(lista.closest('.mdc-data-table'),{
            celda:(r,k)=>typeof r[k]==='number'?r[k]:texto(k,r[k]),
            fila:crearFila,
            cambio:ids=>hooks.seleccion?.(ids)
        });
        const estadoEstructura=Sesion.nodo('section');
        estadoEstructura.hidden=true;
        lista.closest('.tabla').after(estadoEstructura);
        const botonAviso=Sesion.nodo('button','boton-whatsapp','💬 Aviso WhatsApp');
        botonAviso.hidden=true;
        botonAviso.type='button';
        botonAviso.onclick=()=>window.abrirModalWhatsapp();
        filtro.closest('.filtros').append(botonAviso);
        const puedeWhatsApp=()=>cuenta?.modulos.some(m=>['persona','empleado'].includes(m.pagina));
        const contacto=r=>{
            const persona=r.persona??r.responsable??r.recibo?.responsable??r;
            return {telefono:persona.telefono,propietario:persona.nombres?opcion(persona):r.contacto||r.razonSocial||r.nombre,
                unidad:r.unidad?.numero??r.numero??r.recibo?.unidad?.numero,
                monto:r.saldo==null&&r.monto==null?'':moneda.format(r.saldo??r.monto)};
        };
        const habilita = permiso => cuenta.permisos.includes(permiso);
        const limpieza = {1:'Limpio',2:'Sucio'};
        const disponibilidad = {1:'Libre',2:'Ocupada',3:'Mantenimiento'};
        const moneda = new Intl.NumberFormat('es-PE',{style:'currency',currency:'PEN'});
        const horaLima = new Intl.DateTimeFormat('sv-SE',{timeZone:'America/Lima',dateStyle:'short',timeStyle:'short'});
        const ahora = () => horaLima.format(new Date()).replace(' ','T');
        const hoy = () => ahora().slice(0,10);
        const opcion = (r) => typeof r !== 'object' || !r ? r : r.nroRecibo || r.numero && [r.bloque?.nombre,r.numero].filter(Boolean).join(' · ') || r.nombres && [r.nombres,r.apellidos].filter(Boolean).join(' ') || r.persona && opcion(r.persona) || r.nombre || r.razonSocial || r.mes && r.mes+'/'+r.anio || r.id;
        function texto(k,v) {
            if (v == null) return '—';
            if (k === 'estadoLimpieza') return limpieza[v] || '—';
            if (k === 'disponibilidad') return disponibilidad[v] || '—';
            if (k === 'estado' && pagina==='incidencia') return ['','Abierta','En atención','Resuelta'][v] || '—';
            if (k === 'activo') return v ? 'Vigente' : 'Histórico';
            if (typeof v === 'boolean') return v ? 'Sí' : 'No';
            if (['precio','tarifa','sueldo','monto','saldo','total'].includes(k)) return moneda.format(v);
            return String(opcion(v)).replaceAll('_',' ');
        }
        function estado(r) { return String(pagina==='unidad' ? texto('estadoLimpieza',r.estadoLimpieza) : texto('estado',r.estado??r.rol??r.activo)); }
        function controlaColumna(columna, mostrar) {
            document.querySelector('[data-columna="'+columna+'"]').hidden=!mostrar;
            document.querySelector('#fila').content.querySelector('[data-celda="'+columna+'"]').hidden=!mostrar;
        }
        /* Tabla y analítica comparten exactamente el mismo conjunto filtrado. */
        function pintar() {
            if(!cargado) return;
            const plantilla = document.querySelector('#fila');
            const columnas = [...plantilla.content.querySelectorAll('[data-celda]:not([hidden])')].map(c => c.dataset.celda);
            const condominio = Sesion.seleccion();
            const locales=datos.filter(r=>Ambito.pertenece(pagina,r,condominio,fuentes));
            const anterior=filtro.value;
            const estados=hooks.opcionesFiltro ?? [...new Set(locales.map(estado))].sort();
            filtro.replaceChildren(new Option(hooks.todos || 'Todos',''),...estados.map(s=>new Option(hooks.etiquetaFiltro?.(s) || s,s)));
            if(estados.includes(anterior)) filtro.value=anterior;
            const filas = locales.filter(r => (
                (!filtro.value || estado(r) === filtro.value)
                && Sesion.coincide(columnas.map(k => texto(k,r[k])).join(' '), buscar.value)));
            const vacia=Boolean(condominio&&!locales.length&&['unidad','bloque'].includes(pagina));
            estadoEstructura.hidden=!vacia;
            if(vacia) Ambito.vacio(estadoEstructura,cuenta,(fuentes.bloque||[]).filter(b=>Ambito.pertenece('bloque',b,condominio,fuentes)),condominio);
            document.querySelector('#vacio').textContent=condominio&&Ambito.globales.has(pagina)
                ? 'Sin registros vinculados en este condominio. Consulta el catálogo o los eventos globales en Todos los condominios.'
                : 'No hay registros que coincidan.';
            tabla.actualizar(filas,JSON.stringify([condominio,filtro.value,buscar.value,hooks.claveFiltro?.()]));
            document.querySelector('#vacio').hidden=vacia||filas.length>0;
            if(hooks.analitica) Analitica.mostrar(hooks.analitica(filas,fuentes));
        }
        function crearFila(r) {
                const fila=document.querySelector('#fila').content.cloneNode(true);
                fila.querySelector('tr').dataset.id=r.id;
                for (const celda of fila.querySelectorAll('[data-celda]')) {
                    const k=celda.dataset.celda, t=texto(k,r[k]);
                    if (['estado','estadoLimpieza','disponibilidad','activo'].includes(k)) {
                        const marca=celda.firstElementChild;
                        marca.textContent=t;
                        marca.dataset.tono=/limpio|validado|pagado|libre|activo|vigente|resuelta/i.test(t) && !/inactivo/i.test(t) ? 'ok' : /vencido|rechazado|sucio|mantenimiento/i.test(t) ? 'riesgo' : 'alerta';
                    } else celda.textContent=t;
                }
                fila.querySelector('[data-editar]').hidden=!form||!modulo.escritura||!puedeEditar();
                fila.querySelector('[data-eliminar]').hidden=!form||!habilita('BORRAR');
                hooks.fila?.(fila,r);
                const acciones=fila.querySelector('[data-acciones]');
                const datosContacto=contacto(r);
                if(acciones&&puedeWhatsApp()&&datosContacto.telefono) {
                    const boton=Sesion.nodo('button','boton-whatsapp','WhatsApp');
                    boton.type='button';
                    boton.onclick=()=>window.abrirModalWhatsapp(datosContacto);
                    acciones.append(boton);
                }
                return fila;
        }
        async function cargar() {
            const turno=++carga;
            await tabla.durante(async()=>{
                const consulta=Sesion.pedir(hooks.api?.() || API);
                const extra=pagina==='bitacora'?consulta.then(r=>Ambito.fuentes(pagina,cuenta,r)):Ambito.fuentes(pagina,cuenta);
                const [registros,auxiliares]=await Promise.all([consulta,extra]);
                if(turno!==carga) return;
                datos=hooks.filtrar?.(registros)||registros;
                fuentes=auxiliares;
                cargado=true;
                pintar();
            });
        }
        /* Restringe la selección de referencias estructurales sin perder referencias de una edición previa. */
        async function opciones(select, id) {
            const registros=await tabla.durante(()=>hooks.opciones?.(select) ?? Sesion.pedir('/api/'+select.dataset.fk));
            const scope=Sesion.seleccion(), fk=select.dataset.fk;
            const camposLocales=new Set(['bloques','unidades','periodos','recibos','gastos']);
            const elegibles=scope&&camposLocales.has(fk) ?
                registros.filter(r=>String(Ambito.identificador(r))===scope||r.id===id) : registros;
            select.replaceChildren(new Option('Seleccionar',''),...elegibles.map(r=>new Option(hooks.etiquetaOpcion?.(select,r)??opcion(r),r.id)));
            if (id!=null) select.value=id;
            else if(scope&&fk==='bloques') {
                const bloque=new URLSearchParams(location.search).get('bloque');
                select.value=elegibles.some(r=>String(r.id)===bloque)?bloque:elegibles.length===1?String(elegibles[0].id):'';
            }
        }
        const puedeEditar=()=>!(hooks.soloAlta?.());
        async function editar(r) {
            if (!form || !modulo.escritura || r&&!puedeEditar()) return;
            actual=r;
            form.reset();
            form.querySelector('[data-error]').textContent='';
            for (const entrada of campos) {
                if (entrada.type==='file'||entrada.disabled) continue;
                const v=r?.[entrada.name] ?? ({'@hoy':hoy(),'@ahora':ahora(),'@anio':hoy().slice(0,4),'@mes':Number(hoy().slice(5,7))}[entrada.dataset.defecto] ?? entrada.dataset.defecto ?? '');
                if (entrada.dataset.fk) await opciones(entrada,v?.id);
                else entrada.value=entrada.type==='datetime-local'?String(v).slice(0,16):v;
            }
            if (!r && form.elements.condominio?.dataset.fk === 'condominios'
                    && [...form.elements.condominio.options].some(o=>o.value===Sesion.seleccion())) {
                form.elements.condominio.value=Sesion.seleccion();
            }
            await hooks.editar?.(r);
            editor.showModal();
        }
        function valida(formulario) {
            for (const campo of formulario.elements) {
                if (!campo.name || campo.disabled) continue;
                campo.setCustomValidity('');
                let error='';
                if (campo.name==='nroDocumento') {
                    campo.value=campo.value.trim().toUpperCase();
                    const exp=tipos.get(formulario.elements.tipoDocumento.value);
                    if (!exp?.test(campo.value)) error='El documento no coincide con el formato elegido';
                }
                if (campo.type==='email' && campo.value && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(campo.value.trim())) error='Introduce un correo válido';
                if (campo.hasAttribute('data-no-futura') && campo.value>(campo.type==='datetime-local'?ahora():hoy())) error='La fecha no puede ser futura';
                if (campo.dataset.despues && campo.value && campo.value<formulario.elements[campo.dataset.despues].value) error='La fecha debe ser posterior o igual a la de inicio';
                campo.setCustomValidity(error);
            }
            return formulario.reportValidity();
        }
        function datosFormulario(formulario) {
            return Object.fromEntries([...new FormData(formulario)].filter(([,v])=>typeof v==='string').map(([k,v])=>{
                const campo=formulario.elements[k];
                v=v.trim();
                if (campo.hasAttribute('data-bool')) return [k,v==='true'];
                if (!v) return [k,null];
                if (campo.dataset.fk) return [k,{id:Number(v)}];
                if (campo.type==='number'||campo.hasAttribute('data-numero')) return [k,Number(v)];
                return [k,v];
            }));
        }
        async function cargarTipos(select) {
            const lista=await Sesion.pedir('/api/acceso/tipos-documento');
            tipos=new Map(lista.map(t=>[t.codigo,new RegExp(t.patron)]));
            select.replaceChildren(...lista.map(t=>new Option(t.nombre,t.codigo)));
        }
        function error(e) { mensaje.textContent=e.message; }
        form?.addEventListener('submit',async evento=>{
            evento.preventDefault();
            if (!valida(form)) return;
            const boton=evento.submitter;
            boton.disabled=true;
            const alerta=form.querySelector('[data-error]');
            alerta.textContent='';
            const url=actual?.id ? API+'/'+actual.id : hooks.destino?.() || API;
            try {
                const registro=await tabla.durante(()=>Sesion.pedir(url,{method:actual?.id?'PUT':'POST',body:hooks.cuerpo?.(datosFormulario(form)) ?? datosFormulario(form)}));
                await hooks.guardado?.(registro);
                editor.close();
                mensaje.textContent='Registro guardado.';
                await cargar();
            } catch(e) { alerta.textContent=e.message; }
            finally { boton.disabled=false; }
        });
        form?.setAttribute('novalidate','');
        form?.querySelector('[data-cerrar]')?.addEventListener('click',()=>editor.close());
        TablaMDC.buscar(buscar,pintar);
        document.addEventListener('condo:condominio',pintar);
        filtro.addEventListener('change',pintar);
        document.querySelector('#nuevo').addEventListener('click',()=>editar(null).catch(error));
        lista.addEventListener('click',async evento=>{
            const boton=evento.target.closest('button');
            if (!boton) return;
            const registro=datos.find(r=>String(r.id)===boton.closest('tr').dataset.id);
            try {
                if (boton.hasAttribute('data-editar')) await editar(registro);
                if (boton.hasAttribute('data-eliminar') && confirm('¿Eliminar este registro?')) {
                    await tabla.durante(()=>Sesion.pedir(API+'/'+registro.id,{method:'DELETE'})); await cargar();
                }
                if(boton.dataset.operacion) await hooks.operacion?.(boton.dataset.operacion,registro,boton);
            } catch(e) { error(e); }
        });
        personalizar({
            hooks, form, editor, mensaje, cargar, editar, error, controlaColumna, habilita, opcion, tabla,
            moneda, valida, datosFormulario, cargarTipos,
            get cuenta() { return cuenta; },
            get modulo() { return modulo; }
        });
        document.addEventListener('DOMContentLoaded',async ()=>{
            try {
                cuenta=await Sesion.abrir(pagina);
                modulo=cuenta.modulos.find(m=>m.pagina===pagina);
                await Sesion.prepararContexto(cuenta);
                botonAviso.hidden=!puedeWhatsApp();
                document.querySelector('#nuevo').hidden=!form||!modulo.escritura;
                if(form?.elements.tipoDocumento) await cargarTipos(form.elements.tipoDocumento);
                await hooks.inicio?.();
                await cargar();
                Sesion.suscribir(()=>cargar().catch(error));
                if(new URLSearchParams(location.search).get('nuevo')==='1') await editar(null);
                await hooks.listo?.();
            } catch(e) { error(e); }
        });
    }
};
