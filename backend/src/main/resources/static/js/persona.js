'use strict';
Tablas.iniciar("/api/personas", ({hooks}) => {
    // Los roles residenciales se consultan en los vínculos vigentes de las personas visibles.
    hooks.analitica=(filas,fuentes)=>{
        const ids=new Set(filas.map(p=>p.id)), id=Sesion.seleccion();
        const vinculos=(fuentes.unidad_persona||[]).filter(v=>v.activo&&ids.has(v.persona?.id)
            &&Ambito.pertenece('unidad_persona',v,id,fuentes));
        return Analitica.barras('Vínculos vigentes por rol',Analitica.series(vinculos,v=>Analitica.etiqueta(v.rol)));
    };
});
