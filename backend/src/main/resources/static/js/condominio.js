'use strict';
Tablas.iniciar("/api/condominios", ({hooks}) => {
    // Solo se comparan unidades de los condominios que quedaron en la tabla.
    hooks.analitica=(filas,fuentes)=>{
        const ids=new Set(filas.map(c=>c.id));
        const unidades=(fuentes.unidad||[]).filter(u=>ids.has(u.bloque?.condominio?.id));
        return Analitica.ocupaciones('Unidades por condominio',unidades,u=>u.bloque?.condominio?.nombre,Analitica.estadoUnidad);
    };
});
