'use strict';
Tablas.iniciar("/api/proveedores", ({hooks}) => {
    // Las categorías del proveedor reflejan su especialidad registrada.
    hooks.analitica=filas=>Analitica.anillo('Proveedores por rubro',
        Analitica.series(filas,p=>p.categoria?.nombre));
});
