'use strict';
Tablas.iniciar("/api/bitacora", ({hooks}) => {
    // La bitácora agrupa las operaciones por fecha y distingue altas de otras escrituras.
    hooks.analitica=filas=>Analitica.actividad('Actividad registrada por día',filas,
        f=>f.accion==='REGISTRAR'?f.fecha:null,f=>f.accion!=='REGISTRAR'?f.fecha:null,['Altas','Cambios y bajas']);
});
