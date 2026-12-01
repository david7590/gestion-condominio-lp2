'use strict';
Tablas.iniciar("/api/pagos", contexto => {
    const { hooks, form, cargar, controlaColumna } = contexto;
    // Agrupa pagos validados por recibo y cuenta una sola vez la deuda emitida.
    hooks.analitica=(filas,fuentes)=>{
        const recibos=new Map((fuentes.recibo||[]).map(r=>[r.nroRecibo,r]));
        const acumulados=new Map();
        for(const p of filas) {
            const r=typeof p.recibo==='string'?recibos.get(p.recibo):p.recibo;
            const id=r?.id??p.recibo??p.id;
            const total=acumulados.get(id)||{mes:Analitica.mesRecibo(r)||String(p.fechaPago??'').slice(0,7),
                emitido:r?.total,recaudado:0};
            if(p.estado==='VALIDADO') total.recaudado+=Number(p.monto||0);
            acumulados.set(id,total);
        }
        return Analitica.cobranza('Pagos validados y meta de sus recibos',Array.from(acumulados.values()),
            p=>p.mes,p=>p.emitido,p=>p.recaudado);
    };
    const API = "/api/pagos";
    const propietario=()=>['PROPIETARIO','RESIDENTE'].includes(contexto.cuenta.rol);
    hooks.api=()=>propietario()?'/api/propietario/pagos':API;
    hooks.destino=hooks.api;
    hooks.soloAlta=propietario;
    const importes = new Map();
    const selector = form.elements.recibo;
    const monto = form.elements.monto;
    async function recibosDisponibles() {
        const ruta = propietario() ? '/api/propietario/recibos' : '/api/recibos';
        const recibos = await Sesion.pedir(ruta);
        importes.clear();
        for (const recibo of recibos) importes.set(String(recibo.id), Number(recibo.total));
        return recibos.filter(r => r.saldo > 0 && r.estado !== 'CANCELADA');
    };
    hooks.opciones = select => select === selector ? recibosDisponibles() : null;
    selector.addEventListener('change', () => {
        const total = importes.get(selector.value);
        if (total > 0) monto.value = total.toFixed(2);
    });
    hooks.inicio=()=>{
        if(!propietario())return;
        controlaColumna('persona',false);
        form.elements.persona.disabled=true;
        form.elements.persona.closest('.campo').hidden=true;
    };
    hooks.fila=(fila,r)=>{
        for(const op of ['validar','rechazar']) fila.querySelector('[data-operacion="'+op+'"]').hidden=propietario()||!contexto.modulo.escritura||r.estado!=='EN_REVISION';
        const link=fila.querySelector('[data-comprobante]');
        link.hidden=!r.comprobante||['PROPIETARIO','RESIDENTE'].includes(contexto.cuenta.rol);link.href=API+'/'+r.id+'/comprobante';
    };
    hooks.operacion=async(op,r)=>{
        let motivo;
        if(op==='rechazar'){motivo=prompt('Motivo del rechazo');if(!motivo?.trim())return;}
        else if(!confirm('¿Validar este pago?'))return;
        await Sesion.pedir(API+'/'+r.id+'/'+op,{method:'POST',body:motivo?{motivo}:undefined}); await cargar();
    };
    hooks.guardado=async r=>{
        const archivo=form.elements.archivoComprobante.files[0];
        if(!archivo)return;
        const datos=new FormData();datos.set('archivo',archivo);
        await Sesion.pedir(hooks.api()+'/'+r.id+'/comprobante',{method:'POST',body:datos});
    };
});
