'use strict';
Tablas.iniciar("/api/unidades", contexto => {
    const { hooks, cargar, error, controlaColumna, habilita, tabla } = contexto;
    // Compara los estados operativos usando la misma disponibilidad que la tabla.
    hooks.analitica=filas=>Analitica.ocupaciones('Disponibilidad por bloque',filas,
        u=>typeof u.bloque==='string'?u.bloque:u.bloque?.nombre,Analitica.estadoUnidad);
    const API = "/api/unidades";
    const filtroLimpieza=document.querySelector('#filtro');
    let accionesLote=[], cantidadLote;
    hooks.seleccion=ids=>{
        for(const b of accionesLote)b.disabled=!ids.length||ids.length>100;
        if(cantidadLote) cantidadLote.textContent=ids.length>100?'Selecciona hasta 100 unidades por operación.':
            ids.length+' unidades seleccionadas';
    };
    hooks.todos='Todas';
    hooks.opcionesFiltro=['Sucio','Limpio'];
    hooks.etiquetaFiltro=s=>({Limpio:'Limpias',Sucio:'Sucias'}[s] || s);
    hooks.api=()=>['LIMPIEZA','PROPIETARIO','RESIDENTE'].includes(contexto.cuenta.rol)?'/api/unidades/visibles':API;
    hooks.inicio=async()=>{
        const modo=contexto.cuenta.rol==='LIMPIEZA'||new URLSearchParams(location.search).get('limpieza')==='1';
        if(contexto.cuenta.rol==='LIMPIEZA') {
            document.body.dataset.modoUnidad='limpieza';
            for(const k of ['precio','disponibilidad','tipo','piso','capacidad','descripcion']) controlaColumna(k,false);
        }
        if(modo)document.querySelector('h1').textContent='Ocupación y Limpieza';
        if(modo&&habilita('LIMPIEZA')) {
            const lote=Sesion.nodo('div','botones');
            cantidadLote=Sesion.nodo('span','','0 unidades seleccionadas');
            cantidadLote.setAttribute('role','status');
            accionesLote=[['Marcar limpias',1],['Marcar sucias',2]].map(([texto,estado])=>{
                const b=Sesion.nodo('button','',texto);b.type='button';b.disabled=true;
                b.onclick=async()=>{
                    const ids=tabla.getSelectedRowIds().map(Number);
                    if(!ids.length||ids.length>100) return;
                    accionesLote.forEach(boton=>boton.disabled=true);
                    try {
                        await tabla.durante(()=>Sesion.pedir(API+'/limpieza-lote',{method:'PUT',body:{unidades:ids,estadoLimpieza:estado}}));
                        tabla.limpiarSeleccion();
                        await cargar();
                    }catch(e){error(e);}
                    finally{hooks.seleccion(tabla.getSelectedRowIds());}
                };
                return b;
            });
            lote.append(cantidadLote,...accionesLote);
            document.querySelector('.filtros').after(lote);
        }
        if(contexto.cuenta.rol!=='LIMPIEZA') {
            document.querySelector('#campoDisponibilidad').hidden=false;
            const select=document.querySelector('#filtroDisponibilidad');
            hooks.claveFiltro=()=>select.value;
            select.addEventListener('change',()=>cargar().catch(error));
            hooks.filtrar=filas=>filas.filter(u=>!select.value||String(u.disponibilidad)===select.value);
        }
        const boton=document.querySelector('#recalcular');
        boton.hidden=!contexto.modulo.escritura;
        boton.addEventListener('click',async()=>{
            try {
                const condominios=await Sesion.pedir('/api/condominios');
                const opciones=condominios.map(c=>c.id+' '+c.nombre).join('\n');
                const id=prompt('ID del condominio para recalcular alícuotas:\n'+opciones);
                if(!condominios.some(c=>String(c.id)===id)) return;
                if(!confirm('¿Recalcular todas las alícuotas según el área?'))return;
                await Sesion.pedir(API+'/recalcular-alicuotas?condominio='+id,{method:'POST'});
                await cargar();
            }catch(e){error(e);}
        });
        document.querySelector('.filtros').hidden=false;
        document.querySelector('.tabla').hidden=false;
    };
    hooks.fila=(fila,r)=>{
        const boton=fila.querySelector('[data-operacion="limpieza"]');
        boton.hidden=!habilita('LIMPIEZA');
        boton.textContent=r.estadoLimpieza===1?'Marcar sucio':'Marcar limpio';
    };
    hooks.listo=()=>{
        if(new URLSearchParams(location.search).get('limpieza')==='1'&&contexto.cuenta.rol!=='LIMPIEZA') {
            filtroLimpieza.value='Sucio';
            filtroLimpieza.dispatchEvent(new Event('change'));
        }
    };
    hooks.operacion=async(op,r,boton)=>{
        if(op!=='limpieza')return;
        boton.disabled=true;
        try{await tabla.durante(()=>Sesion.pedir(API+'/'+r.id+'/limpieza',{method:'PUT',body:{estadoLimpieza:r.estadoLimpieza===1?2:1}}));await cargar();}
        finally{boton.disabled=false;}
    };
});
