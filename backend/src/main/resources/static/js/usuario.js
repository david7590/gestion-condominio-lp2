'use strict';
Tablas.iniciar("/api/acceso/usuarios", contexto => {
    const { hooks, mensaje, cargar, error, opcion, valida } = contexto;
    // El anillo compara el número de cuentas por rol.
    hooks.analitica=filas=>Analitica.anillo('Cuentas por rol',
        Analitica.series(filas,u=>roles.find(r=>r.codigo===u.rol)?.nombre||u.rol));
    const API = "/api/acceso/usuarios";
    let roles=[], empleados=[], cuentaEditada;
    const dlg=document.querySelector('#cuentaEditor'), cf=document.querySelector('#cuentaForm');
    hooks.inicio=async()=>{[roles,empleados]=await Promise.all([Sesion.pedir('/api/acceso/roles'),Sesion.pedir('/api/empleados')]);};
    hooks.fila=(fila,r)=>{fila.querySelector('[data-operacion="gestionar"]').hidden=r.id===contexto.cuenta.id;};
    hooks.operacion=(o,r)=>{if(o==='gestionar') abrirCuenta(r);};
    function abrirCuenta(r){
        cuentaEditada=r;cf.reset();cf.querySelector('[data-error]').textContent='';
        document.querySelector('#tituloCuenta').textContent=r?'Gestionar '+r.correo:'Cuenta de empleado';
        for(const [clave,id] of [['empleado','campoEmpleado'],['correo','campoCorreo']]){
            cf.elements[clave].disabled=Boolean(r);document.querySelector('#'+id).hidden=Boolean(r);
        }
        cf.elements.clave.required=!r;
        cf.elements.estado.querySelector('[value=PENDIENTE]').hidden=r?.estado!=='PENDIENTE';
        cf.elements.estado.value=r?.estado||'ACTIVO';
        cf.elements.empleado.replaceChildren(new Option('Seleccionar',''),...empleados.filter(e=>e.estado==='ACTIVO').map(e=>new Option(opcion(e.persona)+' · '+e.cargo,e.id)));
        cf.elements.rol.replaceChildren(...roles.filter(rol=>r||rol.codigo!=='ADMIN').map(rol=>new Option(rol.nombre,rol.codigo)));
        cf.elements.rol.value=r?.rol||'RECEPCION';
        dlg.showModal();
    }
    cf.elements.empleado.addEventListener('change',()=>{
        cf.elements.correo.value=empleados.find(e=>String(e.id)===cf.elements.empleado.value)?.persona?.correo||'';
    });
    document.querySelector('#crearEmpleado').addEventListener('click',()=>abrirCuenta(null));
    document.querySelector('#cerrarCuenta').addEventListener('click',()=>dlg.close());
    cf.addEventListener('submit',async e=>{
        e.preventDefault();
        if(!valida(cf))return;
        const d={...Object.fromEntries(new FormData(cf)),estado:cf.elements.estado.value}, anterior=cuentaEditada;
        e.submitter.disabled=true;
        try{
            if(!anterior)await Sesion.pedir(API+'/empleados',{method:'POST',body:{...d,empleado:Number(d.empleado)}});
            else {
                const url=API+'/'+anterior.id;
                if(d.rol!==anterior.rol) await Sesion.pedir(url,{method:'PUT',body:{rol:d.rol}});
                if(d.estado!==anterior.estado) await Sesion.pedir(url+'/estado',{method:'PUT',body:{estado:d.estado}});
                if(d.clave) await Sesion.pedir(url+'/clave',{method:'PUT',body:{clave:d.clave}});
            }
            dlg.close();await cargar();mensaje.textContent='Cuenta guardada.';
        }catch(err){cf.querySelector('[data-error]').textContent=err.message;}
        finally{e.submitter.disabled=false;}
    });
});
