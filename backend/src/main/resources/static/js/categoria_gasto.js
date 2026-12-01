'use strict';
Tablas.iniciar("/api/categorias-gasto", ({hooks}) => {
    // Calcula importes con los gastos del ámbito y las categorías que pasaron los filtros.
    hooks.analitica=(filas,fuentes)=>{
        const ids=new Set(filas.map(c=>c.id));
        const gastos=(fuentes.gasto||[]).filter(g=>ids.has(g.categoria?.id)
            &&Ambito.pertenece('gasto',g,Sesion.seleccion(),fuentes));
        return Analitica.mapa('Importe registrado por categoría',Analitica.series(gastos,g=>g.categoria?.nombre,g=>g.monto));
    };
});
