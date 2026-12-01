'use strict';

/* Ámbito visual sobre las relaciones REST existentes. Los permisos siguen en el servidor. */
const Ambito = (() => {
    const rutas = {
        condominio:'condominios', bloque:'bloques', unidad:'unidades', unidad_persona:'unidad-personas',
        empleado:'empleados', persona:'personas', proveedor:'proveedores', usuario:'acceso/usuarios',
        categoria_gasto:'categorias-gasto', periodo:'periodos', recibo:'recibos', pago:'pagos',
        gasto:'gastos', incidencia:'incidencias', area_comun:'areas-comunes'
    };
    const porRuta = new Map(Object.entries(rutas).map(([clave,ruta])=>[ruta,clave]));
    const dependencias = {
        persona:['unidad_persona','empleado'], unidad_persona:[], usuario:['unidad_persona','empleado'],
        proveedor:['gasto'], categoria_gasto:['gasto'], bloque:['unidad'], unidad:['bloque'], condominio:['unidad'],
        area_comun:[], periodo:['recibo'], pago:['recibo']
    };
    const identificador = fila => fila?.idCondominio ?? fila?.condominio?.id ?? fila?.bloque?.condominio?.id
        ?? fila?.unidad?.bloque?.condominio?.id ?? fila?.periodo?.condominio?.id ?? fila?.recibo?.periodo?.condominio?.id;
    const es = (id,condominio) => id != null && String(id)===String(condominio);
    const disponible = (cuenta,pagina) => cuenta.modulos.some(m=>m.pagina===pagina);
    const personaDeCuenta=(persona,cuenta)=>persona&&(cuenta.nroDocumento
        ? persona.nroDocumento===cuenta.nroDocumento&&persona.tipoDocumento===cuenta.tipoDocumento
        : cuenta.rol!=='ADMIN'&&persona.correo&&persona.correo.toLowerCase()===cuenta.correo?.toLowerCase());

    /* Se cargan solo fuentes legibles para la cuenta. Cada módulo refresca su foto en un cambio SSE. */
    function referenciaEvento(fila) {
        const [,ruta,id]=String(fila.ruta??'').match(/^\/api\/(acceso\/usuarios|[\w-]+)\/(\d+)(?:\/|$)/)||[];
        return {modulo:porRuta.get(ruta),id};
    }
    async function fuentes(pagina, cuenta, registros=[]) {
        let rutasAuxiliares=dependencias[pagina]||[];
        if(pagina==='bitacora') {
            const modulos=registros.map(r=>referenciaEvento(r).modulo).filter(Boolean);
            rutasAuxiliares=[...new Set(modulos.flatMap(id=>[id,...(dependencias[id]||[])]))];
        }
        const pares=await Promise.all(rutasAuxiliares.filter(id=>disponible(cuenta,id)).map(async id=>{
            const base=id==='recibo'&&['PROPIETARIO','RESIDENTE'].includes(cuenta.rol)?'propietario/recibos':rutas[id];
            return [id,await Sesion.pedir('/api/'+base)];
        }));
        return Object.fromEntries(pares);
    }
    function personaEn(datos,condominio,coincide) {
        return [...(datos.unidad_persona||[]),...(datos.empleado||[])].some(r=>es(identificador(r),condominio)&&coincide(r.persona));
    }
    function pertenece(pagina,fila,condominio,datos) {
        if (!condominio) return true;
        if (pagina==='condominio') return es(fila.id,condominio);
        if (pagina==='persona') return personaEn(datos,condominio,p=>p?.id===fila.id);
        if (pagina==='usuario') return personaEn(datos,condominio,p=>personaDeCuenta(p,fila));
        if (pagina==='proveedor'||pagina==='categoria_gasto') {
            const campo=pagina==='proveedor'?'proveedor':'categoria';
            return (datos.gasto||[]).some(g=>g[campo]?.id===fila.id&&es(identificador(g),condominio));
        }
        if (pagina==='bitacora') {
            const cobranza=String(fila.ruta??'').match(/^\/api\/configuracion\/cobranza\/(\d+)$/);
            if(cobranza) return es(cobranza[1],condominio);
            const {modulo,id}=referenciaEvento(fila);
            const entidad=datos[modulo]?.find(r=>es(r.id,id));
            return Boolean(entidad&&pertenece(modulo,entidad,condominio,datos));
        }
        return es(identificador(fila),condominio);
    }
    const globales=new Set(['persona','proveedor','usuario','bitacora','categoria_gasto']);
    function vacio(caja, cuenta, bloques, condominio) {
        const n=Sesion.nodo;
        caja.className='estado-estructura';
        const titulo=Sesion.nodo('h2','',bloques.length?'No hay unidades configuradas':'Este condominio aún no tiene bloques ni unidades configuradas');
        const botones=n('div','botones');
        const destino=bloques.length?'unidad':'bloque';
        if (disponible(cuenta,destino)&&cuenta.modulos.some(m=>m.pagina===destino&&m.escritura)) {
            const a=n('a','boton',bloques.length?'Crear primera unidad':'Crear primer bloque');
            const params=new URLSearchParams({nuevo:'1',condominio});
            if(bloques.length===1) params.set('bloque',bloques[0].id);
            a.href='/'+destino+'.html?'+params;
            botones.append(a);
        }
        caja.replaceChildren(titulo,n('p','',bloques.length?'Registra una unidad para incorporarla al plano.':'Crea un bloque para registrar sus primeras unidades.'),botones);
    }
    return {fuentes,pertenece,identificador,globales,vacio};
})();

