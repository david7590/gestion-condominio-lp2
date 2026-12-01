'use strict';
Tablas.iniciar("/api/gastos", ({hooks}) => {
    // El área de cada bloque del mapa es proporcional al gasto registrado.
    hooks.analitica=filas=>Analitica.mapa('Gasto registrado por categoría',
        Analitica.series(filas,g=>g.categoria?.nombre,g=>g.monto));
});
