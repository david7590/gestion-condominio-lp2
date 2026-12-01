'use strict';
Tablas.iniciar("/api/empleados", ({hooks}) => {
    // La distribución distingue los turnos del personal activo.
    hooks.analitica=filas=>Analitica.anillo('Personal activo por turno',
        Analitica.series(filas.filter(e=>e.estado==='ACTIVO'),e=>Analitica.etiqueta(e.turno)));
});
