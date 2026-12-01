'use strict';
Tablas.iniciar("/api/recibos", contexto => {
    const { hooks, cargar, error, controlaColumna, moneda } = contexto;
    // La meta mensual equivale al 90 % del importe de los recibos visibles.
    hooks.analitica=filas=>Analitica.cobranza('Cobranza de recibos por periodo',filas,
        Analitica.mesRecibo,r=>r.total,Analitica.pagado);
    const API = "/api/recibos";
    const idUnidad=new URLSearchParams(location.search).get('id_unidad');
    hooks.api=()=>['PROPIETARIO','RESIDENTE'].includes(contexto.cuenta.rol)?'/api/propietario/recibos':API;
    hooks.filtrar=filas=>idUnidad?filas.filter(r=>String(r.unidad?.id??r.idUnidad)===idUnidad):filas;
    hooks.inicio=()=>{
        if(['PROPIETARIO','RESIDENTE'].includes(contexto.cuenta.rol)) controlaColumna('responsable',false);
        const boton=document.querySelector('#actualizarMoras');
        boton.hidden=!contexto.modulo.escritura;
        boton.addEventListener('click',async()=>{
            try{await Sesion.pedir(API+'/actualizar-moras',{method:'POST'});await cargar();}
            catch(e){error(e);}
        });
    };
    hooks.fila=(fila,r)=>{fila.querySelector('[data-operacion="detalle"]').hidden=['PROPIETARIO','RESIDENTE'].includes(contexto.cuenta.rol);};
    hooks.operacion=async(o,r)=>{
        if(o!=='detalle')return;
        const lineas=await Sesion.pedir(API+'/'+r.id+'/detalle');
        document.querySelector('#detalleTexto').textContent=r.nroRecibo+' · '+moneda.format(r.saldo)+' de saldo';
        document.querySelector('#lineas').replaceChildren(...lineas.map(l=>{
            const item=document.querySelector('#lineaRecibo').content.firstElementChild.cloneNode(true);
            item.textContent=l.categoria.nombre+' · '+moneda.format(l.monto);
            return item;
        }));
        document.querySelector('#detalle').showModal();
    };
});
