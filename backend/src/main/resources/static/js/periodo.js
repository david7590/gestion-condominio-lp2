'use strict';
Tablas.iniciar("/api/periodos", contexto => {
    const { hooks, cargar, habilita } = contexto;
    // Los recibos de cada periodo informan cuánto se emitió y cuánto se pagó.
    hooks.analitica=(filas,fuentes)=>{
        const ids=new Set(filas.map(p=>p.id));
        const recibos=(fuentes.recibo||[]).filter(r=>ids.has(r.periodo?.id));
        return Analitica.cobranza('Recaudación de los periodos visibles',recibos,Analitica.mesRecibo,r=>r.total,Analitica.pagado);
    };
    const API = "/api/periodos";
    if(new URLSearchParams(location.search).get('liquidacion')==='1') {
        hooks.filtrar=filas=>filas.filter(r=>r.estado==='ABIERTO'&&(!Sesion.seleccion()||String(r.condominio.id)===Sesion.seleccion()));
        document.querySelector('h1').textContent='Periodos abiertos para liquidar';
    }
    hooks.fila=(fila,r)=>{
        for(const b of fila.querySelectorAll('[data-operacion]')){
            const op=b.dataset.operacion;
            b.hidden=!contexto.modulo.escritura||(op==='vista-previa'||op==='liquidar'?r.estado!=='ABIERTO':r.estado!=='LIQUIDADO'||op==='revertir'&&!habilita('BORRAR'));
        }
    };
    hooks.operacion=async(op,r)=>{
        const ruta=API+'/'+r.id+'/'+op;
        if(op==='vista-previa'){
            const datos=await Sesion.pedir(ruta);
            const items=Object.entries(datos).filter(([,v])=>v==null||typeof v!=='object').flatMap(([k,v])=>{
                const campo=document.querySelector('#campoPreLiquidacion').content.cloneNode(true);
                campo.querySelector('dt').textContent=k;campo.querySelector('dd').textContent=v??'—';
                return [campo];
            });
            document.querySelector('#resumenLiquidacion').replaceChildren(...items);
            document.querySelector('#preLiquidacion').showModal();return;
        }
        if(!confirm('¿Confirmar la operación '+op+'?'))return;
        await Sesion.pedir(ruta,{method:'POST'});await cargar();
    };
});
