'use strict';
/* El plano se dibuja con la estructura y el periodo suministrados por Spring Boot. */
const mensaje=document.querySelector('#mensaje');
const formato=new Intl.NumberFormat('es-PE',{style:'currency',currency:'PEN'});
let cuenta, unidades=[], bloquesRegistrados=[], periodos=[], generacion=0;
let cargado=false;
let ocultarFicha=()=>{};
const grupos=(filas,clave)=>{const mapa=new Map();for(const r of filas){if(!mapa.has(r[clave])) mapa.set(r[clave],[]);mapa.get(r[clave]).push(r);}return mapa;};
const estados={1:'Libre',2:'Ocupada',3:'Mantenimiento'};
function color(u) {
    if(u.proyectada) return 'gris';
    if(u.disponibilidad===3||u.vencida) return 'rojo';
    if(u.disponibilidad===1) return 'blanco';
    return 'oro';
}
const esc = valor => String(valor ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'})[c]);
const nombreMes = p => new Intl.DateTimeFormat('es-PE',{month:'long',year:'numeric',timeZone:'UTC'}).format(new Date(Date.UTC(p.anio,p.mes-1)));
const estadoDibujo = {oro:'al-dia', blanco:'pendiente', rojo:'vencido', gris:'sin-recibo'};

function detalleUnidad(u) {
    return [u.numero+' · '+u.bloque, estados[u.disponibilidad], u.estadoLimpieza===1?'Limpio':'Sucio',
        u.precio==null?'Sin precio':formato.format(u.precio), 'Ocupante: '+(u.ocupante||'—'),
        ...(u.deuda==null?[]:['Deuda: '+formato.format(u.deuda)])].join('\n');
}

function abrirVentana(u) {
    const puede = pagina => cuenta.modulos.find(m=>m.pagina===pagina);
    if(u.disponibilidad===1 && puede('unidad_persona')?.escritura) location.assign('/unidad_persona.html?id_unidad='+u.id);
    else if(puede('recibo')) location.assign('/recibo.html?id_unidad='+u.id);
    else {
        document.querySelector('#detalleUnidad').textContent=detalleUnidad(u);
        document.querySelector('#ficha').showModal();
    }
}

function fachada(filas) {
    const bloques = [...grupos(filas,'idBloque').values()].map(([u])=>({id:u.idBloque,nombre:u.bloque,nroPisos:u.nroPisos}));
    const bloquePorId = new Map(bloques.map(b=>[b.id,b]));
    const cuartos = filas.map(u=>({...u,bloque:bloquePorId.get(u.idBloque)}));
    const infos = new Map(filas.map(u=>[u.id,{estado:estadoDibujo[color(u)],detalle:detalleUnidad(u),sucia:u.estadoLimpieza===2}]));
    const periodo = periodos.filter(p=>p.estado==='ABIERTO'&&p.condominio?.id===filas[0].idCondominio)
        .sort((a,b)=>(b.anio*12+b.mes)-(a.anio*12+a.mes))[0];
    const documento = new DOMParser().parseFromString(dibujarFachada(bloques,cuartos,infos,periodo),'image/svg+xml');
    return document.importNode(documento.documentElement,true);
}

const VW = 52, VH = 32, GX = 12, GY = 16, PAD = 18;   // ventana, separaciones y margen del edificio
const COLS_TORRE = 6, COLS_SOTANO = 10;              // si un piso tiene más unidades, siguen en otra fila del mismo piso

function rect(x, y, w, h, cls, extra = '') { return `<rect class="${cls}" x="${x}" y="${y}" width="${w}" height="${h}" ${extra}/>`; }
function linea(d, cls) { return `<path class="${cls}" d="${d}"/>`; }

function ventana(u, info, x, y, w, h) {
    return `<g class="ventana ${info.estado}" tabindex="0" role="button" data-unidad="${u.id}"
                aria-label="${esc(info.detalle.replaceAll('\n',', '))}">
        ${rect(x,y,w,h,'')}${info.sucia ? '<circle class="suciedad" cx="'+(x+w-2)+'" cy="'+(y+2)+'" r="6"/>' : ''}
        <text x="${x+w/2}" y="${y+h/2+4}" text-anchor="middle">${esc(u.numero)}</text></g>`;
}

function cota(x1, x2, y, texto) {
    return `<g class="cota">${linea(`M${x1} ${y}H${x2}M${x1} ${y - 6}V${y + 6}M${x2} ${y - 6}V${y + 6}M${x1 - 4} ${y + 4}L${x1 + 4} ${y - 4}M${x2 - 4} ${y + 4}L${x2 + 4} ${y - 4}`, '')}</g>
            <text class="cota-txt" x="${(x1 + x2) / 2}" y="${y - 6}" text-anchor="middle">${esc(texto)}</text>`;
}

function dibujarFachada(bloques, unidades, infos, periodoAbierto) {
    // Separar: bloques sobre el suelo (torres o casas) y bloques bajo tierra (sótanos)
    const deBloque = b => unidades.filter(u => u.bloque.id === b.id).sort((a, c) => String(a.numero).localeCompare(String(c.numero), 'es', { numeric: true }));
    const bajoTierra = b => deBloque(b).length > 0 && deBloque(b).every(u => (u.piso ?? 1) <= 0);
    const arriba = bloques.filter(b => !bajoTierra(b) && deBloque(b).length);
    const abajo = bloques.filter(b => bajoTierra(b));

    // Medir cada edificio
    const edificios = arriba.map(b => {
        const us = deBloque(b);
        const casas = us.every(u => u.tipo === 'CASA');
        if (casas) return { b, us, casas: true, w: us.length * 120, h: 104 };
        const pisos = Array.from({ length: Math.max(b.nroPisos || 1, ...us.map(u => Math.max(1, u.piso ?? 1))) }, (_, k) => k + 1);   // también los pisos vacíos
        const porPiso = pisos.map(p => us.filter(u => Math.max(1, u.piso ?? 1) === p));
        const filas = porPiso.map(f => Math.max(1, Math.ceil(f.length / COLS_TORRE)));
        const cols = Math.max(1, Math.min(COLS_TORRE, Math.max(...porPiso.map(f => f.length))));
        return { b, us, pisos, porPiso, filas, cols,
                 w: PAD * 2 + cols * VW + (cols - 1) * GX,
                 h: GY + filas.reduce((a, n) => a + n, 0) * (VH + GY) + 34 };   // 34 = zócalo con la entrada
    });
    const altoMax = Math.max(120, ...edificios.map(e => e.h));
    const ARRIBA = 64, SUELO = ARRIBA + altoMax + 14;
    const hayGrua = Boolean(periodoAbierto);
    let x = 40;
    const partes = [];

    edificios.forEach((e, k) => {
        if (k > 0) { // un árbol entre edificios
            partes.push(`<circle class="trazo fino" cx="${x + 12}" cy="${SUELO - 22}" r="12"/>${linea(`M${x + 12} ${SUELO - 10}V${SUELO}`, 'trazo fino')}`);
            x += 40;
        }
        const top = SUELO - e.h;
        if (e.casas) {
            e.us.forEach((u, j) => {
                const cx = x + j * 120;
                partes.push(linea(`M${cx + 8} ${SUELO}V${SUELO - 62}L${cx + 60} ${SUELO - 104}L${cx + 112} ${SUELO - 62}V${SUELO}`, 'trazo'));
                partes.push(linea(`M${cx} ${SUELO - 58}L${cx + 60} ${SUELO - 110}L${cx + 120} ${SUELO - 58}`, 'trazo fino'));
                partes.push(ventana(u, infos.get(u.id), cx + 34, SUELO - 54, VW, VH));
            });
        } else {
            partes.push(rect(x, top, e.w, e.h, 'trazo'));
            partes.push(linea(`M${x - 6} ${top}H${x + e.w + 6}`, 'trazo'));                       // parapeto
            partes.push(rect(x + e.w / 2 - 18, top - 18, 36, 18, 'trazo fino'));                    // tanque elevado
            partes.push(linea(`M${x + e.w / 2 - 14} ${SUELO}V${SUELO - 26}H${x + e.w / 2 + 14}V${SUELO}`, 'trazo fino')); // entrada
            // de abajo hacia arriba: cada piso ocupa una o más filas de ventanas
            let base = SUELO - 34;
            e.porPiso.forEach((delPiso, f) => {
                const techoPiso = base - e.filas[f] * (VH + GY);
                if (f > 0) partes.push(linea(`M${x} ${base - GY / 2}H${x + e.w}`, 'trazo fino'));   // losa entre pisos
                delPiso.forEach((u, k) => partes.push(ventana(u, infos.get(u.id),
                    x + PAD + (k % COLS_TORRE) * (VW + GX), techoPiso + Math.floor(k / COLS_TORRE) * (VH + GY), VW, VH)));
                base = techoPiso;
            });
        }
        partes.push(cota(x, x + e.w, top - 34, e.b.nombre));
        e.x = x;
        x += e.w;
    });
    const anchoEdificios = x;

    // Sótanos: bajo el suelo, debajo de los edificios
    let fondo = SUELO + 20, anchoSotano = 0;
    abajo.forEach(b => {
        const us = deBloque(b);
        const cols = Math.min(COLS_SOTANO, us.length), filas = Math.ceil(us.length / COLS_SOTANO);
        const ancho = PAD * 2 + cols * VW + (cols - 1) * GX;
        const alto = 34 + filas * (VH - 6 + GY);
        const y = fondo + 14;
        partes.push(rect(40, y, Math.max(ancho, anchoEdificios - 40), alto, 'subsuelo'));
        partes.push(`<text class="cartel" x="${52}" y="${y + 16}">${esc(b.nombre)}</text>`);
        us.forEach((u, k) => partes.push(ventana(u, infos.get(u.id), 40 + PAD + (k % COLS_SOTANO) * (VW + GX),
            y + 26 + Math.floor(k / COLS_SOTANO) * (VH - 6 + GY), VW, VH - 6)));
        anchoSotano = Math.max(anchoSotano, 40 + ancho);
        fondo = y + alto;
    });

    // Grúa: el condominio está "en obra" mientras haya un periodo abierto
    let ancho = Math.max(anchoEdificios, anchoSotano, 680) + 40;   // ancho mínimo: un solo edificio no se ve gigante
    if (hayGrua) {
        const gx = anchoEdificios + 70;
        const zig = [];
        for (let y = SUELO; y > 30; y -= 16) zig.push(`${(SUELO - y) / 16 % 2 ? gx + 14 : gx}  ${y}`);
        partes.push(`<g class="grua">${linea(`M${gx} ${SUELO}V30M${gx + 14} ${SUELO}V30`, '')}${linea('M' + zig.join('L'), '')}
            ${linea(`M${gx - 150} 30H${gx + 60}M${gx - 150} 24H${gx + 60}M${gx} 30L${gx + 7} 6L${gx + 14} 30M${gx + 7} 6L${gx - 150} 24M${gx + 7} 6L${gx + 60} 24`, '')}
            ${linea(`M${gx + 44} 30V46H${gx + 60}V30`, '')}${linea(`M${gx - 110} 30V70M${gx - 116} 70h12v8h-12z`, '')}</g>`);
        // cartel colgado del contrapeso: no tapa ningún edificio
        partes.push(linea(`M${gx + 56} 46V58`, 'trazo fino'));
        partes.push(rect(gx + 24, 58, 150, 24, 'trazo fino', 'fill="#f8f9f6"'));
        partes.push(`<text class="cartel" x="${gx + 99}" y="74" text-anchor="middle">${esc(nombreMes(periodoAbierto))} en curso</text>`);
        ancho = gx + 190;
    }

    // Terreno con su achurado
    partes.push(linea(`M0 ${SUELO}H${ancho}`, 'trazo'));
    let tierra = '';
    for (let t = 6; t < ancho; t += 14) tierra += `M${t} ${SUELO + 8}L${t + 8} ${SUELO}`;
    partes.push(linea(tierra, 'tierra'));

    const alto = Math.max(fondo, SUELO + 20) + 10;
    return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${ancho} ${alto}" preserveAspectRatio="xMidYMax meet">${partes.join('')}</svg>`;
}

function accesosRapidos() {
    const permiso=(pagina,editar=true)=>cuenta.modulos.some(m=>m.pagina===pagina&&(!editar||m.escritura));
    const acciones=[
        ['pago','▰','+ Registrar Pago','Abonar recibo','/pago.html?nuevo=1',permiso('pago')],
        ['unidad','♙','+ Nueva Unidad / Residente','Crear unidad o asignar residente',seleccionarAlta,permiso('unidad')||permiso('unidad_persona')],
        ['incidencia','⚠','+ Reportar Incidencia','Avería o mantenimiento','/incidencia.html?nuevo=1',permiso('incidencia')],
        ['limpieza','✧','Cambiar Limpieza','Marcar sucia o limpia','/unidad.html?limpieza=1',cuenta.permisos.includes('LIMPIEZA')],
        ['recibo','▤','Generar Recibos','Revisar y liquidar periodo','/periodo.html?liquidacion=1',permiso('periodo')],
        ['whats','●','Enviar WhatsApp','Aviso directo',()=>window.abrirModalWhatsapp(),permiso('persona',false)||permiso('empleado',false)]
    ];
    function seleccionarAlta() {
        const d=Sesion.modal('Unidad o residente');
        const botones=Sesion.nodo('div','botones');
        for(const [pagina,texto] of [['unidad','Nueva unidad'],['unidad_persona','Asignar residente']]) {
            if(!permiso(pagina)) continue;
            const a=Sesion.nodo('a','boton',texto);
            a.href='/'+pagina+'.html?nuevo=1';
            botones.append(a);
        }
        d.append(botones);d.addEventListener('close',()=>d.remove(),{once:true});d.showModal();
    }
    const caja=document.querySelector('.tarjetas-rapidas');
    for(const [tono,icono,titulo,sub,accion,mostrar] of acciones) {
        if(!mostrar) continue;
        const enlace=Sesion.nodo(typeof accion==='string'?'a':'button','tarjeta-rapida '+tono);
        if(typeof accion==='string') enlace.href=accion;
        else enlace.onclick=accion;
        const símbolo=Sesion.nodo('span','icono-rapido',icono);
        símbolo.setAttribute('aria-hidden','true');
        enlace.append(símbolo,Sesion.nodo('strong','',titulo),Sesion.nodo('small','',sub));
        caja.append(enlace);
    }
    document.querySelector('#accionesRapidas').hidden=!caja.childElementCount;
}
function habilitarFicha(dibujos) {
    const tarjeta=Sesion.nodo('aside','hover-unidad');
    tarjeta.hidden=true;
    tarjeta.setAttribute('aria-label','Ficha de unidad');
    document.body.append(tarjeta);
    let activo, retirar, tecla=false;
    const ocultar=()=>{tarjeta.hidden=true;activo=null;};
    const cancelar=()=>clearTimeout(retirar);
    const esperar=()=>{cancelar();retirar=setTimeout(ocultar,240);};
    function posicion(x,y) {
        const margen=10;
        const {width,height}=tarjeta.getBoundingClientRect();
        tarjeta.style.left=Math.max(margen,Math.min(x,innerWidth-width-margen))+'px';
        tarjeta.style.top=Math.max(margen,Math.min(y,innerHeight-height-margen))+'px';
    }
    function mostrar(nodo) {
        cancelar();
        if(activo!==nodo) {
            activo=nodo;
            const u=unidades.find(f=>String(f.id)===nodo.dataset.unidad);
            if(!u) return;
            const sucia=u.estadoLimpieza===2;
            const encabezado=Sesion.nodo('div','hover-cabecera');
            encabezado.append(Sesion.nodo('strong','',u.numero+' · '+u.bloque),Sesion.nodo('span',sucia?'unidad-sucia':'unidad-limpia',sucia?'🧼 SUCIA':'✨ LIMPIA'));
            const datos=Sesion.nodo('dl');
            for(const [label,valor] of [['Piso',u.piso??'—'],['Estado',u.proyectada?'Proyectada':estados[u.disponibilidad]],['Propietario / residente',u.contacto||'Sin contacto'],['Teléfono',u.telefono||'—'],['Saldo pendiente',u.deuda==null?'—':formato.format(u.deuda)],['Incidencias abiertas',u.incidenciasAbiertas??0]]) {
                datos.append(Sesion.nodo('dt','',label),Sesion.nodo('dd','',valor));
            }
            const acciones=Sesion.nodo('div','hover-acciones');
            if(cuenta.permisos.includes('LIMPIEZA')) {
                const limpiar=Sesion.nodo('button','',sucia?'Marcar limpia':'Marcar sucia');
                limpiar.onclick=async()=>{
                    limpiar.disabled=true;
                    try {
                        await Sesion.pedir('/api/unidades/'+u.id+'/limpieza',{method:'PUT',body:{estadoLimpieza:sucia?1:2}});
                        ocultar(); await cargar();
                    } catch(error) {
                        window.notificarExito('Limpieza',error.message,'danger','LIMPIEZA');
                        limpiar.disabled=false;
                    }
                };
                acciones.append(limpiar);
            }
            if(cuenta.modulos.some(m=>['persona','empleado'].includes(m.pagina))) {
                const whatsapp=Sesion.nodo('button','boton-whatsapp','WhatsApp');
                whatsapp.onclick=()=>{ocultar();window.abrirModalWhatsapp({...Sesion.contextoUnidad(u),periodo:nombreMesActivo(u.idCondominio)});};
                acciones.append(whatsapp);
            }
            tarjeta.replaceChildren(encabezado,datos,acciones);
        }
        tarjeta.hidden=false;
        const {left,right,top,bottom}=nodo.getBoundingClientRect();
        const ancho=tarjeta.getBoundingClientRect().width;
        posicion(right+8+ancho>innerWidth?left-ancho-8:right+8,top<0?bottom+8:top);
    }
    dibujos.addEventListener('pointerover',e=>{const n=e.target.closest('[data-unidad]');if(n) mostrar(n);});
    dibujos.addEventListener('pointerout',e=>{
        const n=e.target.closest('[data-unidad]');
        if(n&&!n.contains(e.relatedTarget)&&!tarjeta.contains(e.relatedTarget)) esperar();
    });
    dibujos.addEventListener('focusin',e=>{if(e.target.matches('[data-unidad]')) mostrar(e.target);});
    dibujos.addEventListener('focusout',e=>{if(!tarjeta.contains(e.relatedTarget)&&!tecla) esperar();});
    dibujos.addEventListener('keydown',e=>{
        if(e.key==='Tab'&&!e.shiftKey&&activo===e.target&&tarjeta.querySelector('button')) {
            e.preventDefault();tecla=true;tarjeta.querySelector('button').focus();tecla=false;
        }
    });
    tarjeta.addEventListener('pointerenter',cancelar);
    tarjeta.addEventListener('pointerleave',esperar);
    tarjeta.addEventListener('focusin',cancelar);
    tarjeta.addEventListener('focusout',e=>{if(!tarjeta.contains(e.relatedTarget)&&e.relatedTarget!==activo) esperar();});
    tarjeta.addEventListener('keydown',e=>{
        const origen=activo;
        const botones=[...tarjeta.querySelectorAll('button')];
        if(e.key==='Escape'||e.key==='Tab'&&e.shiftKey&&e.target===botones[0]) {
            e.preventDefault();origen?.focus();ocultar();
        } else if(e.key==='Tab'&&!e.shiftKey&&e.target===botones.at(-1)) {
            const ventanas=[...dibujos.querySelectorAll('[data-unidad]')];
            const siguiente=ventanas[ventanas.indexOf(origen)+1];
            if(siguiente){ e.preventDefault();siguiente.focus(); } else ocultar();
        }
    });
    window.addEventListener('resize',()=>{if(activo?.isConnected) mostrar(activo);});
    window.addEventListener('scroll',()=>{if(activo?.isConnected) mostrar(activo);},true);
    return ocultar;
}
function periodoActivo(id) {
    return periodos.filter(p=>p.estado==='ABIERTO'&&(!id||p.condominio?.id===Number(id)))
        .sort((a,b)=>(b.anio*12+b.mes)-(a.anio*12+a.mes))[0];
}
function nombreMesActivo(id) {const p=periodoActivo(id);return p?nombreMes(p):'';}

/* Los totales incluyen los bloques que aún no tienen unidades asociadas. */
function pintar() {
    if(!cargado) return;
    ocultarFicha();
    const seleccionado=Sesion.seleccion();
    const filas=unidades.filter(u=>!seleccionado||String(u.idCondominio)===seleccionado);
    const nombre=Sesion.condominios().find(c=>String(c.id)===seleccionado)?.nombre;
    const bloques=bloquesRegistrados.filter(b=>!seleccionado||String(b.condominio?.id)===seleccionado);
    document.querySelector('#nombreCondominio').textContent=nombre||'Panel general';
    const periodo=nombreMesActivo(seleccionado);
    const totalBloques=Math.max(bloques.length,grupos(filas,'idBloque').size);
    document.querySelector('#resumenCondominio').textContent=filas.length+(filas.length===1?' unidad':' unidades')
        +' · '+totalBloques+(totalBloques===1?' bloque':' bloques')+(periodo?' · Periodo '+periodo+' en curso':'');
    const contenedor=document.querySelector('#condominios');
    contenedor.replaceChildren();
    document.querySelector('#leyenda').hidden=!filas.length;
    document.querySelector('.nota-plano').hidden=!filas.length;
    if(!filas.length&&seleccionado) {
        const vacio=Sesion.nodo('section');
        Ambito.vacio(vacio,cuenta,bloques,seleccionado);
        contenedor.append(vacio);
    }
    for(const unidadesCondominio of grupos(filas,'idCondominio').values()){
        const grupo=document.querySelector('#grupo').content.firstElementChild.cloneNode(true);
        grupo.querySelector('h2').textContent=unidadesCondominio[0].condominio;
        grupo.querySelector('.dibujo-fachada').append(fachada(unidadesCondominio));
        contenedor.append(grupo);
    }
    for(const li of document.querySelectorAll('#leyenda li[data-estado]')){
        li.querySelector('b').textContent=filas.filter(u=>color(u)===li.dataset.estado).length;

    }
    const resumen=document.querySelector('#resumenCuenta');
    resumen.hidden=!cuenta.modulos.some(m=>m.pagina==='recibo') || !filas.length;
    if(!resumen.hidden) {
        document.querySelector('#alDia').textContent=filas.filter(u=>u.recibos>0 && u.deuda===0).length;
        document.querySelector('#conSaldo').textContent=filas.filter(u=>u.deuda>0).length;
        const centavos=filas.reduce((total,u)=>total+Math.round((u.deuda ?? 0)*100),0);
        document.querySelector('#totalDeuda').textContent=formato.format(centavos/100);
    }
    resaltar(document.querySelector('#buscarUnidad').value);
    mensaje.textContent=filas.length||seleccionado?'':'No hay unidades para mostrar.';
}
async function cargar() {
    const turno=++generacion;
    try {
        const [filas, periodosActuales, bloques]=await Promise.all([
            Sesion.pedir('/api/panel/plano'),
            cuenta.modulos.some(m=>m.pagina==='periodo') ? Sesion.pedir('/api/periodos') : [],
            cuenta.modulos.some(m=>m.pagina==='bloque') ? Sesion.pedir('/api/bloques') : []
        ]);
        if(turno!==generacion) return;
        unidades=filas;
        periodos=periodosActuales;
        bloquesRegistrados=bloques;
        cargado=true;
        pintar();
    }catch(e){if(turno===generacion) mensaje.textContent=e.message;}
}
document.addEventListener('DOMContentLoaded',async ()=>{
    try {
        cuenta=await Sesion.abrir('dashboard');
        await Sesion.prepararContexto(cuenta);
        accesosRapidos();
        document.addEventListener('condo:condominio',pintar);
        const dibujos=document.querySelector('#condominios');
        ocultarFicha=habilitarFicha(dibujos);
        Sesion.buscar(document.querySelector('#buscarUnidad'),resaltar);
        function interactuar(evento) {
            const nodo=evento.target.closest('[data-unidad]');
            if(!nodo) return;
            const unidad=unidades.find(u=>String(u.id)===nodo.dataset.unidad);
            if(unidad) abrirVentana(unidad);
        }
        dibujos.addEventListener('click',interactuar);
        dibujos.addEventListener('keydown',evento=>{
            if(evento.key!=='Enter'&&evento.key!==' ')return;
            if(!evento.target.closest('[data-unidad]'))return;
            evento.preventDefault();interactuar(evento);
        });
        await cargar();
        Sesion.suscribir(cargar);
    } catch(e){mensaje.textContent=e.message;}
});

function resaltar(termino) {
    const porId=new Map(unidades.map(u=>[String(u.id),u]));
    for(const ventana of document.querySelectorAll('[data-unidad]')) {
        const u=porId.get(ventana.dataset.unidad);
        ventana.classList.toggle('atenuada',!Sesion.coincide(u.numero+' '+u.bloque,termino));
    }
}
