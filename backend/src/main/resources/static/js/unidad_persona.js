'use strict';
Tablas.iniciar("/api/unidad-personas", contexto => {
    const { hooks, form, editor, editar, error, opcion, valida, datosFormulario, cargarTipos, cargar } = contexto;
    // Los vínculos vigentes distinguen propietarios, inquilinos y familiares.
    hooks.analitica=filas=>Analitica.barras('Vínculos vigentes por rol',
        Analitica.series(filas.filter(v=>v.activo),v=>Analitica.etiqueta(v.rol)));
    const API = "/api/unidad-personas";
    const parametros=new URLSearchParams(location.search);
    let asignando=false;
    const personaNueva=document.querySelector('#personaNueva');
    const formPersona=document.querySelector('#formPersona');
    const altaPersona=document.querySelector('#altaPersona');
    hooks.inicio=()=>{
        altaPersona.hidden=!contexto.cuenta.modulos.some(m=>m.pagina==='persona'&&m.escritura);
    };
    hooks.listo=async()=>{
        const id=parametros.get('id_unidad');
        if(!/^\d+$/.test(id??'')||!contexto.modulo.escritura) return;
        await editar(null);
        if(!Array.from(form.elements.unidad.options).some(o=>o.value===id)){
            editor.close();throw new Error('La unidad indicada no existe');
        }
        asignando=true;form.elements.unidad.value=id;form.elements.rol.value='INQUILINO';
        form.elements.responsablePago.value='true';
        document.querySelector('#tituloEditor').textContent='Asignar unidad libre';
    };
    hooks.editar=()=>{asignando=false;document.querySelector('#tituloEditor').textContent='Propietarios e inquilinos';};
    hooks.destino=()=>asignando?API+'/asignar':API;
    hooks.fila=(fila,vinculo)=>{
        fila.querySelector('[data-operacion="responsable-pago"]').hidden=
            !contexto.modulo.escritura || !vinculo.activo || vinculo.responsablePago;
    };
    hooks.operacion=async(operacion,vinculo,boton)=>{
        if(!confirm('¿Hacer responsable de pago a '+opcion(vinculo.persona)+'?')) return;
        boton.disabled=true;
        try{
            await Sesion.pedir(API+'/'+vinculo.id+'/'+operacion,{method:'PUT'});
            await cargar();
        }finally{boton.disabled=false;}
    };
    altaPersona.addEventListener('click',async()=>{
        try{formPersona.reset();formPersona.querySelector('[data-error]').textContent='';await cargarTipos(formPersona.elements.tipoDocumento);personaNueva.showModal();}
        catch(e){error(e);}
    });
    document.querySelector('#cancelarPersona').addEventListener('click',()=>personaNueva.close());
    formPersona.addEventListener('submit',async evento=>{
        evento.preventDefault();
        if(!valida(formPersona))return;
        evento.submitter.disabled=true;
        try{
            const p=await Sesion.pedir('/api/personas',{method:'POST',body:datosFormulario(formPersona)});
            const select=form.elements.persona;
            select.add(new Option(opcion(p),p.id,false,true));
            personaNueva.close();
        }catch(e){formPersona.querySelector('[data-error]').textContent=e.message;}
        finally{evento.submitter.disabled=false;}
    });
});
