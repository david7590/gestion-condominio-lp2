'use strict';
Tablas.iniciar("/api/areas-comunes", ({hooks}) => {
    // Las áreas no tienen reservas en este modelo; el gráfico muestra disponibilidad operativa.
    hooks.analitica=filas=>{
        const datos=Analitica.ocupaciones('Estado de las áreas comunes',filas,
            a=>a.condominio?.nombre,a=>({INACTIVA:0,ACTIVA:1,MANTENIMIENTO:2})[a.estado]??-1);
        return {...datos,leyenda:['Inactivas','Disponibles','Mantenimiento']};
    };
});
