'use strict';
/* Las tablas operativas preceden al mapa de gastos o tarifas del condominio visible. */
const $=id=>document.getElementById(id);
const formato=new Intl.NumberFormat('es-PE',{style:'currency',currency:'PEN'});
let unidades=[], deudas=[], gastos=[], enviando=false, cuentaReportes, turnoReportes=0;
const columnasOcupacion=['condominio','bloque','numero','disponibilidad','estadoLimpieza','precio'];
const columnasDeuda=[null,'unidad','bloque','responsable','correo','nroRecibo','vencimiento','saldo','estado'];
const tablaOcupacion=new TablaMDC($('ocupacion').closest('.mdc-data-table'), {
    celda:(u,i)=>u[columnasOcupacion[i]], fila:filaOcupacion
});
const tablaDeuda=new TablaMDC($('pendientes').closest('.mdc-data-table'), {
    celda:(d,i)=>d[columnasDeuda[i]], fila:filaDeuda,
    casillaExistente:true, seleccionable:d=>Boolean(d.correo), cambio:actualizarSeleccion
});
function opciones(id,filas,clave,texto) {
    const select=$(id), actual=select.value;
    const unicos=new Map(clave==='idCondominio'?Sesion.condominios().map(c=>[String(c.id),c.nombre]):[]);
    filas.forEach(r=>unicos.set(String(r[clave]),r[texto]));
    select.replaceChildren(new Option('Todos',''),...Array.from(unicos,([k,v])=>new Option(v,k)));
    if(unicos.has(actual)) select.value=actual;
    if(clave==='idCondominio') {
        select.disabled=Boolean(Sesion.seleccion());
        if(select.disabled) select.value=Sesion.seleccion();
    }
}
const coincide=(id,v)=>!$(id).value||$(id).value===String(v);
function pintarOcupacion(){
    const filtradas=unidades.filter(u=>coincide('condominio',u.idCondominio)&&coincide('disponibilidad',u.disponibilidad)&&coincide('limpieza',u.estadoLimpieza)
        && Sesion.coincide([u.condominio,u.bloque,u.numero].join(' '), $('buscarOcupacion').value));
    const ocupadas=filtradas.filter(u=>u.disponibilidad===2);
    const sucias=filtradas.filter(u=>u.estadoLimpieza===2).length;
    const mantenimiento=filtradas.filter(u=>u.disponibilidad===3).length;
    const conPrecio=ocupadas.filter(u=>u.precio!=null);
    const total=conPrecio.reduce((s,u)=>s+Math.round(u.precio*100),0)/100;
    $('resumen').textContent=ocupadas.length+' ocupadas · '+sucias+' sucias · '+mantenimiento+' en mantenimiento · Tarifa estimada: '+(conPrecio.length?formato.format(total):'sin precios')+' · '+(ocupadas.length-conPrecio.length)+' ocupadas sin precio.';
    tablaOcupacion.actualizar(filtradas,JSON.stringify(['condominio','disponibilidad','limpieza','buscarOcupacion'].map(id=>$(id).value)));
    $('sinOcupacion').hidden=!!filtradas.length;
    const ambito=$('condominio').value;
    if(cuentaReportes.modulos.some(m=>m.pagina==='gasto')) {
        const locales=gastos.filter(g=>Ambito.pertenece('gasto',g,ambito,{}));
        Analitica.mostrar(Analitica.mapa('Gastos registrados por categoría',Analitica.series(locales,g=>g.categoria?.nombre,g=>g.monto)));
    } else {
        Analitica.mostrar(Analitica.mapa('Tarifas registradas por tipo de unidad',Analitica.series(filtradas,u=>Analitica.etiqueta(u.tipo),u=>u.precio)));
    }
}
function filaOcupacion(u) {
        const fila=$('filaOcupacion').content.cloneNode(true), c=fila.querySelectorAll('td');
        c[0].textContent=u.condominio;c[1].textContent=u.bloque;c[2].textContent=u.numero;
        c[3].firstChild.textContent=['','Libre','Ocupada','Mantenimiento'][u.disponibilidad];
        c[3].firstChild.dataset.tono=u.disponibilidad===3?'riesgo':'ok';
        c[4].firstChild.textContent=u.estadoLimpieza===1?'Limpio':'Sucio';
        c[4].firstChild.dataset.tono=u.estadoLimpieza===1?'ok':'alerta';
        c[5].textContent=u.precio==null?'Sin precio':formato.format(u.precio);
        return fila;
}
function pintarDeudas(){
    opciones('torreCorreo',deudas.filter(d=>coincide('condominioCorreo',d.idCondominio)),'idBloque','bloque');
    const filas=deudas.filter(d=>coincide('condominioCorreo',d.idCondominio)&&coincide('torreCorreo',d.idBloque)&&coincide('estadoCorreo',d.estado)
        && Sesion.coincide([d.unidad,d.bloque,d.responsable,d.correo,d.nroRecibo].join(' '), $('buscarRecibos').value));
    $('sinDeudas').hidden=!!filas.length;
    tablaDeuda.actualizar(filas,JSON.stringify(['condominioCorreo','torreCorreo','estadoCorreo','buscarRecibos'].map(id=>$(id).value)));
}
function filaDeuda(d) {
        const fila=$('filaPendiente').content.cloneNode(true), c=fila.querySelectorAll('[data-dato]');
        [d.unidad,d.bloque,d.responsable,d.correo,d.nroRecibo,d.vencimiento,formato.format(d.saldo),d.estado].forEach((v,i)=>{c[i].textContent=v||'—';});
        const boton=fila.querySelector('button');
        boton.disabled=!d.correo||enviando;
        boton.addEventListener('click',()=>enviar([d.id]));
        const whats=fila.querySelector('[data-whatsapp]');
        whats.addEventListener('click',()=>window.abrirModalWhatsapp({idUnidad:d.idUnidad,unidad:d.unidad,propietario:d.responsable,telefono:d.telefono,
            monto:formato.format(d.saldo),categoria:'FINANZAS'}));
        return fila;
}
function actualizarSeleccion(ids){
    $('enviarSeleccion').disabled=!ids.length||enviando;
    $('enviarSeleccion').textContent=ids.length?'Enviar a seleccionados ('+ids.length+')':'Enviar a seleccionados';
}
async function enviar(ids){
    if(ids.length>20){$('resultadoCorreo').textContent='Envía hasta 20 recordatorios por operación.';return;}
    if(!confirm('¿Enviar '+ids.length+' recordatorio(s) por correo?')) return;
    enviando=true;pintarDeudas();
    try {
        const resultados=await tablaDeuda.durante(()=>Sesion.pedir('/api/correos/recordatorio',{method:'POST',body:{recibos:ids}}));
        $('resultadoCorreo').textContent=resultados.map(r=>'Recibo '+r.id+': '+r.mensaje).join('\n');
        resultados.filter(r=>r.enviado).forEach(r=>tablaDeuda.marcar(String(r.id),false));
    } catch(e){$('resultadoCorreo').textContent=e.message;}
    finally{enviando=false;pintarDeudas();}
}
/* El filtro superior también limpia la selección de envíos entre condominios. */
function aplicarAmbito() {
    opciones('condominio',unidades,'idCondominio','condominio');
    opciones('condominioCorreo',deudas,'idCondominio','condominio');
    pintarOcupacion();
    if(cuentaReportes.rol==='ADMIN') pintarDeudas();
}
async function cargarReportes() {
    const turno=++turnoReportes;
    const [u,d,g]=await Promise.all([
        tablaOcupacion.durante(()=>Sesion.pedir('/api/reportes/unidades')),
        cuentaReportes.rol==='ADMIN'?tablaDeuda.durante(()=>Sesion.pedir('/api/correos/pendientes')):[],
        cuentaReportes.modulos.some(m=>m.pagina==='gasto')?Sesion.pedir('/api/gastos'):[]
    ]);
    if(turno!==turnoReportes) return;
    unidades=u;deudas=d;gastos=g;
    aplicarAmbito();
}
document.addEventListener('DOMContentLoaded',async()=>{
    try{
        cuentaReportes=await Sesion.abrir('reportes');
        await Sesion.prepararContexto(cuentaReportes);
        ['condominio','disponibilidad','limpieza'].forEach(id=>$(id).addEventListener('change',pintarOcupacion));
        TablaMDC.buscar($('buscarOcupacion'),pintarOcupacion);
        $('avisoReportes').hidden=!cuentaReportes.modulos.some(m=>['persona','empleado'].includes(m.pagina));
        $('avisoReportes').onclick=()=>window.abrirModalWhatsapp();
        if(cuentaReportes.rol==='ADMIN') {
            $('recordatorios').hidden=false;
            ['condominioCorreo','torreCorreo','estadoCorreo'].forEach(id=>$(id).addEventListener('change',pintarDeudas));
            TablaMDC.buscar($('buscarRecibos'),pintarDeudas);
            $('enviarSeleccion').addEventListener('click',()=>enviar(tablaDeuda.getSelectedRowIds().map(Number)));
        }
        document.addEventListener('condo:condominio',()=>{tablaDeuda.limpiarSeleccion();aplicarAmbito();});
        await cargarReportes();
        Sesion.suscribir(()=>cargarReportes().catch(e=>{$('mensaje').textContent=e.message;}));
        if(cuentaReportes.rol==='ADMIN'&&location.hash==='#recordatorios') $('recordatorios').scrollIntoView();
    }catch(e){$('mensaje').textContent=e.message;}
});
