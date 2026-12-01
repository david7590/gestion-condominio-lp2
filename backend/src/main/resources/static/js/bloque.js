'use strict';
Tablas.iniciar("/api/bloques", ({hooks}) => {
    // El gráfico reúne la ocupación real de las torres y bloques visibles.
    hooks.analitica=(filas,fuentes)=>{
        const ids=new Set(filas.map(b=>b.id));
        const unidades=(fuentes.unidad||[]).filter(u=>ids.has(u.bloque?.id));
        return Analitica.ocupaciones('Ocupación por bloque',unidades,
            u=>[u.bloque?.condominio?.nombre,u.bloque?.nombre].filter(Boolean).join(' · '),Analitica.estadoUnidad);
    };
});
