'use strict';
/* Las pestañas administrativas consultan perfil, SMTP, cobranza, plantillas y auditoría por REST. */

const perfil=document.querySelector('#formPerfil');
const smtp=document.querySelector('#formSmtp');
const cobranza=document.querySelector('#formCobranza');
const selectorCobranza=document.querySelector('#condominioCobranza');
const plantillasForm=document.querySelector('#formPlantillas');
const mensaje=document.querySelector('#mensaje');
const pestanas=[...document.querySelectorAll('[data-panel]')];
const fecha=new Intl.DateTimeFormat('es-PE',{dateStyle:'short',timeStyle:'short',timeZone:'America/Lima'});
let solicitudCobranza=0;

function feedback(error) {
    mensaje.textContent=error?.message ?? '';
}
function tabla(selector,filas) {
    document.querySelector(selector).replaceChildren(...filas.map(f=>{
        const tr=Sesion.nodo('tr');
        tr.append(...f.map(texto=>Sesion.nodo('td','',texto??'—')));
        return tr;
    }));
}
function fechaLima(valor) {
    if(!valor) return '—';
    const iso=String(valor).replace(' ','T');
    const momento=new Date(/Z$|[+-]\d\d:\d\d$/.test(iso)?iso:iso+'-05:00');
    return Number.isNaN(momento.getTime())?String(valor):fecha.format(momento);
}
function estadoSmtp(datos) {
    document.querySelector('#estadoSmtp').textContent=datos.configurada
        ? 'Conexión activa para '+datos.remitente+' · '+datos.host+':'+datos.puerto : 'No hay un remitente SMTP configurado.';
    smtp.elements.remitente.value=datos.remitente;
    smtp.elements.puerto.value=datos.host==='smtp.gmail.com'&&datos.puerto===465?'465':'587';
}
async function sesionesActivas(roles) {
    const filas=await Sesion.pedir('/api/acceso/sesiones');
    tabla('#sesiones',filas.map(s=>[s.correo,roles.get(s.rol)||s.rol,fechaLima(s.inicio),fechaLima(s.actividad),s.actual?'Sesión actual':'Activa']));
}
const nombresRoles = new Map();
/* El medidor ofrece orientación al escribir y mantiene la validación que exige el servidor. */
function fortaleza() {
    const valor=perfil.elements.claveNueva.value;
    const puntos=valor.length<12 ? Number(valor.length>0) : 1+[/[a-z]/,/[A-Z]/,/\d/,/[^\p{L}\p{N}]/u].filter(r=>r.test(valor)).length;
    document.querySelector('#fortalezaClave').value=puntos;
    document.querySelector('#nivelClave').textContent=['Mínimo 12 caracteres','Débil','Aceptable','Buena','Fuerte','Muy fuerte'][puntos];
    perfil.elements.confirmacion.setCustomValidity('');
}
perfil.elements.claveNueva.addEventListener('input',fortaleza);
perfil.elements.confirmacion.addEventListener('input',()=>perfil.elements.confirmacion.setCustomValidity(''));
document.querySelector('#verClaves').onclick=e=>{
    const mostrar=e.currentTarget.getAttribute('aria-pressed')==='false';
    for(const nombre of ['claveActual','claveNueva','confirmacion']) perfil.elements[nombre].type=mostrar?'text':'password';
    e.currentTarget.setAttribute('aria-pressed',mostrar);
    e.currentTarget.textContent=mostrar?'Ocultar contraseñas':'Mostrar contraseñas';
};
function enviar(form,guardar) {
    form.addEventListener('submit',async e=>{
        e.preventDefault();
        feedback();
        e.submitter.disabled=true;
        try { await guardar(); }
        catch(error) { feedback(error); }
        finally { e.submitter.disabled=false; }
    });
}
enviar(perfil,async()=>{
    const {correo,claveActual,claveNueva,confirmacion}=perfil.elements;
    confirmacion.setCustomValidity(claveNueva.value===confirmacion.value?'':'Las contraseñas no coinciden');
    if(!perfil.reportValidity()) return;
    const datos=await Sesion.pedir('/api/acceso/perfil',{method:'PUT',body:{
        correo:correo.value.trim(),claveActual:claveActual.value,claveNueva:claveNueva.value||null
    }});
    perfil.reset();
    fortaleza();
    correo.value=datos.correo;
    await sesionesActivas(nombresRoles);
});
enviar(smtp,async()=>{
    try {
        estadoSmtp(await Sesion.pedir('/api/correos/configuracion',{method:'PUT',notificar:false,body:{
            remitente:smtp.elements.remitente.value,claveAplicacion:smtp.elements.claveAplicacion.value,
            host:smtp.elements.host.value,puerto:Number(smtp.elements.puerto.value)
        }}));
        window.notificarExito('Conexión SMTP verificada','Gmail aceptó las credenciales.');
    } finally { smtp.elements.claveAplicacion.value=''; }
});
/* Descarta respuestas antiguas si se cambia rápidamente de condominio. */
async function cargarCobranza() {
    const turno=++solicitudCobranza;
    cobranza.hidden=true;
    if(!selectorCobranza.value) return;
    try {
        const datos=await Sesion.pedir('/api/configuracion/cobranza/'+selectorCobranza.value);
        if(turno!==solicitudCobranza) return;
        for(const nombre of ['diaEmision','diasGracia','tasaMora']) cobranza.elements[nombre].value=datos[nombre];
        cobranza.elements.emisionAutomatica.checked=datos.emisionAutomatica;
        cobranza.hidden=false;
    } catch(error) { if(turno===solicitudCobranza) feedback(error); }
}
selectorCobranza.onchange=cargarCobranza;
enviar(cobranza,()=>Sesion.pedir('/api/configuracion/cobranza/'+selectorCobranza.value,{method:'PUT',body:{
    diaEmision:Number(cobranza.elements.diaEmision.value),diasGracia:Number(cobranza.elements.diasGracia.value),
    tasaMora:Number(cobranza.elements.tasaMora.value),emisionAutomatica:cobranza.elements.emisionAutomatica.checked
}}));
/* La prueba de una plantilla abre un borrador editable en el compositor. */
function cargarCamposPlantillas(datos) {
    const caja=document.querySelector('#camposPlantillas');
    for(const [codigo,[titulo,texto]] of Object.entries(Sesion.plantillas)) {
        const grupo=Sesion.nodo('div','plantilla-item');
        const label=Sesion.nodo('label','campo',titulo);
        const campo=Sesion.nodo('textarea');
        campo.name=codigo;campo.rows=4;campo.maxLength=2000;campo.required=true;
        campo.value=datos[codigo]||texto;
        label.append(campo);
        const probar=Sesion.nodo('button','boton-discreto','Probar plantilla');
        probar.type='button';
        probar.onclick=()=>window.abrirModalWhatsapp({plantilla:codigo,texto:campo.value,unidad:'A-101',propietario:'Residente',monto:'S/ 120.00',periodo:'Mes de ejemplo',estado:'sucia'});
        grupo.append(label,probar);caja.append(grupo);
    }
}
enviar(plantillasForm,()=>Sesion.pedir('/api/configuracion/whatsapp',{method:'PUT',body:Object.fromEntries(new FormData(plantillasForm))}));
let ultimaAuditoria=0;
/* Actualiza la bitácora al abrir la pestaña o recibir cambios en vivo. */
async function actualizarAuditoria() {
    if(document.querySelector('#auditoria').hidden) return;
    const turno=++ultimaAuditoria;
    try {
        const filas=await Sesion.pedir('/api/bitacora');
        if(turno!==ultimaAuditoria) return;
        tabla('#eventosAuditoria',filas.slice(0,25).map(f=>[fechaLima(f.fecha),f.actor,f.accion,f.ruta]));
        document.querySelector('#auditoriaVacia').hidden=!!filas.length;
    } catch(error) { if(turno===ultimaAuditoria) feedback(error); }
}
function estadoAuditoria(conectado) {
    const estado=document.querySelector('#estadoAuditoria');
    estado.textContent=conectado?'● Sincronización en vivo':'○ Sin conexión en vivo';
    estado.classList.toggle('en-linea',conectado);
}
document.querySelector('#descargarSql').onclick=async e=>{
    const boton=e.currentTarget;
    boton.disabled=true;
    feedback();
    try {
        const respuesta=await Sesion.pedir('/api/configuracion/respaldo',{method:'POST',archivo:true,notificar:false});
        const enlace=Sesion.nodo('a');
        enlace.download=respuesta.headers.get('Content-Disposition')?.match(/filename="([^"]+)"/)?.[1]||'condominios.sql';
        enlace.href=URL.createObjectURL(await respuesta.blob());
        enlace.click();
        setTimeout(()=>URL.revokeObjectURL(enlace.href),30000);
        window.notificarExito('Respaldo generado',enlace.download);
    } catch(error) { feedback(error); }
    finally { boton.disabled=false; }
};

document.addEventListener('DOMContentLoaded',async()=>{
    try {
        await Sesion.abrir('configuracion');
        for(const boton of pestanas) boton.onclick=()=>{
            for(const pestana of pestanas) {
                const activa=pestana===boton;
                pestana.setAttribute('aria-pressed',String(activa));
                document.getElementById(pestana.dataset.panel).hidden=!activa;
            }
            feedback();
            if(boton.dataset.panel==='auditoria') actualizarAuditoria();
            if(boton.dataset.panel==='perfil') sesionesActivas(nombresRoles).catch(feedback);
        };
        document.addEventListener('condo:estado',e=>estadoAuditoria(e.detail));
        document.addEventListener('condo:condominio',e=>{
            if(!e.detail||![...selectorCobranza.options].some(o=>o.value===e.detail)) return;
            selectorCobranza.value=e.detail;
            cargarCobranza();
        });
        Sesion.suscribir(actualizarAuditoria);
        estadoAuditoria(Sesion.conectado());
        const consultas=[
            Sesion.pedir('/api/acceso/perfil').then(u=>{perfil.elements.correo.value=u.correo;}),
            Sesion.pedir('/api/acceso/roles').then(roles=>{
                for(const rol of roles) nombresRoles.set(rol.codigo,rol.nombre);
                tabla('#rolesActivos',roles.map(r=>[r.nombre,r.descripcion]));
                return sesionesActivas(nombresRoles);
            }),
            Sesion.pedir('/api/correos/configuracion').then(estadoSmtp),
            Sesion.pedir('/api/configuracion/whatsapp').then(cargarCamposPlantillas),
            Sesion.pedir('/api/condominios').then(lista=>{
                selectorCobranza.replaceChildren(...lista.map(c=>new Option(c.nombre,c.id)));
                if(Sesion.seleccion()&&lista.some(c=>String(c.id)===Sesion.seleccion())) selectorCobranza.value=Sesion.seleccion();
                return cargarCobranza();
            })
        ];
        const resultados=await Promise.allSettled(consultas);
        const errores=resultados.filter(r=>r.status==='rejected').map(r=>r.reason.message);
        if(errores.length) mensaje.textContent=errores.join(' · ');
    } catch(error) { feedback(error); }
});

