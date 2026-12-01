'use strict';
/* Login y registro con los endpoints reales de AccesoController y protección CSRF compartida. */
const login=document.querySelector('#login');
const dialogo=document.querySelector('#registro');
const alta=document.querySelector('#alta');
const admin=document.querySelector('#inicial');
const mensaje=document.querySelector('#mensaje');
let documentos=new Map();
const verClave=document.querySelector('#verClave');
// Alterna la visibilidad sin modificar el valor del campo ni su autocompletado.
verClave.addEventListener('click',()=>{
    const campo=login.elements.clave;
    const mostrar=campo.type==='password';
    campo.type=mostrar?'text':'password';
    verClave.setAttribute('aria-label',mostrar?'Ocultar contraseña':'Mostrar contraseña');
    verClave.classList.toggle('visible',mostrar);
});
// La recuperación conserva el flujo de atención de la administración.
document.querySelector('.recuperar').addEventListener('click',evento=>{
    evento.preventDefault();
    document.querySelector('#recuperarClave').showModal();
});
Sesion.abrir('index').then(s=>{ if(s.autenticado) location.replace(Sesion.destino(s.rol)); }).catch(e=>{ mensaje.textContent=e.message; });
// El formulario de alta obtiene los tipos vigentes del servidor.
async function abrirRegistro() {
    dialogo.showModal();
    try {
        const tipos=await Sesion.pedir('/api/acceso/tipos-documento');
        documentos=new Map(tipos.map(t=>[t.codigo,new RegExp(t.patron)]));
        alta.elements.tipoDocumento.replaceChildren(...tipos.map(t=>new Option(t.nombre,t.codigo)));
    } catch(e) { alta.querySelector('[data-error]').textContent=e.message; }
}
document.querySelector('#abrirRegistro').addEventListener('click',abrirRegistro);
if (new URLSearchParams(location.search).get('registro') === '1') abrirRegistro();
document.querySelector('#cerrarRegistro').addEventListener('click',()=>dialogo.close());
admin.addEventListener('change',()=>{
    const personales=document.querySelector('#personales');
    personales.hidden=personales.disabled=admin.checked;
    document.querySelector('#codigo').hidden=!(admin.checked);
    alta.elements.codigo.disabled=!admin.checked;
});
login.addEventListener('submit',async e=>{
    e.preventDefault();
    login.elements.correo.value=login.elements.correo.value.trim();
    if(!login.reportValidity()) return;
    e.submitter.disabled=true;
    try {
        const s=await Sesion.pedir('/api/acceso/login',{method:'POST',body:Object.fromEntries(new FormData(login))});
        location.assign(Sesion.destino(s.rol));
    } catch(err) { mensaje.textContent=err.message; }
    finally { e.submitter.disabled=false; }
});
alta.addEventListener('submit',async e=>{
    e.preventDefault();
    const doc=alta.elements.nroDocumento;
    doc.value=doc.value.trim().toUpperCase();
    doc.setCustomValidity(admin.checked||documentos.get(alta.elements.tipoDocumento.value)?.test(doc.value)?'':'Revisa el formato del documento');
    if (!alta.reportValidity()) return;
    e.submitter.disabled=true;
    try {
        const s=await Sesion.pedir('/api/acceso/registro',{method:'POST',body:Object.fromEntries(new FormData(alta))});
        dialogo.close();
        mensaje.textContent=s.rol==='ADMIN'?'Cuenta administradora creada. Inicia sesión.':'Cuenta registrada. Queda pendiente de aprobación.';
    } catch(err) { alta.querySelector('[data-error]').textContent=err.message; }
    finally { e.submitter.disabled=false; }
});
