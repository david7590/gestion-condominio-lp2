'use strict';
Tablas.iniciar('/api/incidencias', contexto => {
    const {hooks,form}=contexto;
    const propietario=()=>['PROPIETARIO','RESIDENTE'].includes(contexto.cuenta.rol);
    hooks.api=()=>propietario()?'/api/propietario/incidencias':'/api/incidencias';
    hooks.destino=hooks.api;
    hooks.soloAlta=propietario;
    // Una incidencia puede aportar un reporte y una resolución en fechas distintas.
    hooks.analitica=filas=>Analitica.actividad('Historial de incidencias',filas,
        i=>i.registrada,i=>i.cerrada,['Reportadas','Resueltas']);
    let unidades=[];
    function opciones() {
        const condominio=propietario()?Number(Sesion.seleccion()):Number(form.elements.condominio.value);
        const actual=form.elements.unidad.value;
        form.elements.unidad.replaceChildren(new Option('Sin unidad asociada',''),
            ...unidades.filter(u=>propietario()&&!condominio||u.idCondominio===condominio).map(u=>new Option(u.bloque+' · '+u.numero,u.id)));
        if([...form.elements.unidad.options].some(o=>o.value===actual)) form.elements.unidad.value=actual;
    }
    hooks.inicio=()=>{
        const ocultos=propietario()?['gasto','condominio','ubicacion','encargado','estado']:
            contexto.cuenta.rol==='RECEPCION'?['gasto']:[];
        for(const clave of ocultos) {
            form.elements[clave].disabled=true;
            form.elements[clave].closest('.campo').hidden=true;
        }
        if(propietario())form.elements.unidad.required=true;
        form.elements.condominio.addEventListener('change',opciones);
        form.elements.unidad.addEventListener('change',()=>{
            if(form.elements.unidad.value&&!form.elements.ubicacion.value) {
                form.elements.ubicacion.value=form.elements.unidad.selectedOptions[0].text;
            }
        });
    };
    hooks.cuerpo=datos=>({...datos,unidad:datos.unidad?{id:Number(datos.unidad)}:null,
        ...(propietario()?{ubicacion:'Unidad propia'}:{})});
    hooks.editar=async r=>{
        unidades=await Sesion.pedir('/api/unidades/visibles');
        if(!r&&Sesion.seleccion()&&[...form.elements.condominio.options].some(o=>o.value===Sesion.seleccion())) {
            form.elements.condominio.value=Sesion.seleccion();
        }
        opciones();
        if(r?.unidad) form.elements.unidad.value=r.unidad.id;
    };
});

