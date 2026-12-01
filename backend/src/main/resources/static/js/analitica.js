'use strict';

/* Primitivas de gráficos y resúmenes. Cada módulo indica las series y unidades de medida. */
const Analitica = (() => {
    const colores=['#4f46e5','#0797b4','#d97706','#be185d','#0284c7','#7c3aed','#15803d','#b91c1c'];
    const estructura=['#059669','#0891b2','#d97706'];
    const moneda=new Intl.NumberFormat('es-PE',{style:'currency',currency:'PEN'});
    const numero=new Intl.NumberFormat('es-PE',{maximumFractionDigits:1});
    const n=(tag,clase,texto)=>Sesion.nodo(tag,clase,texto);
    const suma=(filas,medir)=>filas.reduce((total,r)=>total+Number(medir(r)||0),0);
    const etiqueta=t=>String(t??'Sin especificar').replaceAll('_',' ').toLocaleLowerCase('es-PE').replace(/^\p{L}/u,c=>c.toUpperCase());

    /* Agrupa cantidades o importes y conserva el total al combinar series pequeñas. */
    function series(filas,agrupar,medir=()=>1) {
        const grupos=new Map();
        for(const fila of filas) {
            const clave=String(agrupar(fila)||'Sin especificar');
            grupos.set(clave,(grupos.get(clave)||0)+Number(medir(fila)||0));
        }
        const datos=Array.from(grupos,([nombre,valor])=>({nombre,valor})).sort((a,b)=>b.valor-a.valor);
        if(datos.length<=8) return datos;
        return [...datos.slice(0,7),{nombre:'Otros',valor:suma(datos.slice(7),d=>d.valor)}];
    }
    const barras=(titulo,datos)=>({tipo:'apiladas',titulo,datos});
    const anillo=(titulo,datos)=>({tipo:'anillo',titulo,datos});
    const mapa=(titulo,datos,unidades='monto')=>({tipo:'mapa',titulo,datos,unidades});

    /* Las ocupaciones se calculan sobre las unidades vinculadas a las filas visibles. */
    function ocupaciones(titulo,filas,grupo,estado) {
        const grupos=new Map();
        for(const fila of filas) {
            const clave=grupo(fila)||'Sin especificar';
            const valores=grupos.get(clave)||[0,0,0];
            const posicion=estado(fila);
            if(posicion>=0&&posicion<3) valores[posicion]++;
            grupos.set(clave,valores);
        }
        const todos=Array.from(grupos,([nombre,valores])=>({nombre,valores,valor:suma(valores,v=>v)}));
        const datos=todos.length<=8?todos:[...todos.slice(0,7),{
            nombre:'Otros',valores:[0,1,2].map(i=>suma(todos.slice(7),d=>d.valores[i])),valor:suma(todos.slice(7),d=>d.valor)
        }];
        return {tipo:'columnas',titulo,datos,leyenda:['Ocupadas','Disponibles','Mantenimiento']};
    }
    const estadoUnidad=u=>({2:0,1:1,3:2})[Number(u.disponibilidad)]??-1;

    /* Compara altas y resoluciones o, en bitácora, clases de operaciones por fecha real. */
    function actividad(titulo,filas,primera,segunda,leyenda) {
        const fechas=new Map();
        for(const fila of filas) {
            [primera(fila),segunda(fila)].forEach((fecha,i)=>{
                if(!fecha) return;
                const dia=String(fecha).slice(0,10);
                const valores=fechas.get(dia)||[0,0];
                valores[i]++;
                fechas.set(dia,valores);
            });
        }
        return {tipo:'curva',titulo,leyenda,datos:Array.from(fechas).sort(([a],[b])=>a.localeCompare(b))
            .slice(-12).map(([nombre,valores])=>({nombre,valores,valor:valores[0]+valores[1]}))};
    }

    /* La meta es el 90 % de lo emitido; los importes se agrupan por periodo de cobro. */
    function cobranza(titulo,filas,grupo,emitido,recaudado) {
        const grupos=new Map();
        for(const fila of filas) {
            const clave=String(grupo(fila)||'Sin periodo');
            const valores=grupos.get(clave)||[0,0];
            valores[0]+=Number(recaudado(fila)||0);
            valores[1]+=Number(emitido(fila)||0);
            grupos.set(clave,valores);
        }
        return {tipo:'combinado',titulo,unidades:'monto',leyenda:['Recaudación','Meta del 90 %'],
            datos:Array.from(grupos).sort(([a],[b])=>a.localeCompare(b)).slice(-12).map(([nombre,valores])=>({
                nombre,valor:valores[0],meta:valores[1]*.9,emitido:valores[1]
            }))};
    }
    function periodo(r) {
        return r?.anio&&r?.mes ? r.anio+'-'+String(r.mes).padStart(2,'0') : null;
    }
    const mesRecibo=r=>periodo(r?.periodo)||String(r?.fechaEmision??r?.fechaVencimiento??'').slice(0,7);
    const pagado=r=>Number(r.montoPagado??Math.max(0,Number(r.total||0)-Number(r.saldo||0)));
    const formato=(cfg,valor)=>cfg.unidades==='monto'?moneda.format(valor):numero.format(valor);
    function svg(tag,atributos={}) {
        const e=document.createElementNS('http://www.w3.org/2000/svg',tag);
        Object.entries(atributos).forEach(([k,v])=>e.setAttribute(k,v));
        return e;
    }
    function detalleSvg(elemento,texto) {
        const title=svg('title');
        title.textContent=texto;
        elemento.setAttribute('tabindex','0');
        elemento.setAttribute('aria-label',texto);
        elemento.append(title);
        return elemento;
    }

    /* El resumen tabular queda disponible para lectores de pantalla y muestra el peso o cumplimiento. */
    function resumen(config) {
        const tabla=n('table','analitica-tabla');
        const thead=n('thead'), tr=n('tr');
        ['Serie',...(config.leyenda && config.tipo!=='combinado'?config.leyenda:[]),
            config.tipo==='combinado'?'Recaudado':'Total',config.tipo==='combinado'?'Cumplimiento de la meta':'Participación'].forEach(t=>{
            const celda=n('th','',t);celda.scope='col';tr.append(celda);
        });
        thead.append(tr);
        const cuerpo=n('tbody');
        const total=suma(config.datos,d=>d.valor);
        for(const d of config.datos) {
            const fila=n('tr');
            const nombre=n('th','',d.nombre);nombre.scope='row';
            const valores=config.tipo==='combinado'?[]:d.valores||[];
            fila.append(nombre,...valores.map(v=>n('td','',formato(config,v))),n('td','',formato(config,d.valor)));
            const proporcion=config.tipo==='combinado'?(d.meta?d.valor/d.meta:null):(total?d.valor/total:0);
            const celda=n('td','barra-cumplimiento');
            if(proporcion===null) celda.textContent='Sin meta';
            else {
                const barra=n('progress');barra.max=100;barra.value=Math.max(0,Math.min(100,proporcion*100));
                barra.setAttribute('aria-label',d.nombre);
                celda.append(barra,n('span','',numero.format(proporcion*100)+' %'));
            }
            fila.append(celda);cuerpo.append(fila);
        }
        tabla.append(thead,cuerpo);
        const caja=n('div','tabla');
        caja.append(tabla);
        return caja;
    }

    /* Las marcas son alcanzables con teclado y el mismo detalle se ofrece con puntero. */
    function marca(elemento,texto) {
        elemento.tabIndex=0;
        elemento.setAttribute('aria-label',texto);
        elemento.setAttribute('title',texto);
        return elemento;
    }
    function leyenda(categorias,paleta) {
        const lista=n('ul','analitica-leyenda');
        categorias.forEach((nombre,i)=>{
            const item=marca(n('li'),nombre), punto=n('i');punto.style.background=paleta[i%paleta.length];
            item.append(punto,n('span','',nombre));lista.append(item);
        });
        return lista;
    }
    function proporcionados(config) {
        const figura=n('div','analitica-dibujo '+config.tipo);
        const total=suma(config.datos,d=>d.valor);
        if(!total) return n('p','analitica-vacia','Los registros todavía no tienen valores para graficar.');
        const color=(i)=>colores[i%colores.length];
        if(config.tipo==='anillo') {
            let cursor=0;
            const disco=svg('svg',{class:'analitica-disco',viewBox:'0 0 140 140','aria-label':config.titulo});
            const centro=svg('text',{x:70,y:76,'text-anchor':'middle',class:'total-anillo'});
            centro.textContent=formato(config,total);
            config.datos.forEach((d,i)=>{
                if(!d.valor) return;
                const porcentaje=d.valor/total*100;
                const tramo=svg('circle',{cx:70,cy:70,r:53,fill:'none',stroke:color(i),'stroke-width':27,
                    pathLength:100,'stroke-dasharray':porcentaje+' '+(100-porcentaje),
                    'stroke-dashoffset':-cursor,transform:'rotate(-90 70 70)'});
                disco.append(detalleSvg(tramo,d.nombre+' · '+formato(config,d.valor)));
                cursor+=porcentaje;
            });
            disco.append(centro);
            figura.append(disco,leyenda(config.datos.map(d=>d.nombre+' · '+formato(config,d.valor)),colores));
        } else if(config.tipo==='mapa') {
            /* Divide el rectángulo en bandas y celdas cuya superficie es proporcional al importe. */
            const positivas=config.datos.filter(d=>d.valor>0);
            const filas=[];
            for(let i=0;i<positivas.length;i+=3) filas.push(positivas.slice(i,i+3));
            filas.forEach((banda,i)=>{
                const subtotal=suma(banda,d=>d.valor);
                const fila=n('div','analitica-banda');
                fila.style.flexGrow=subtotal;
                banda.forEach((d,j)=>{
                    const celda=marca(n('div','analitica-celda'),d.nombre+' · '+formato(config,d.valor));
                    celda.style.flexGrow=d.valor;celda.style.background=colores[(i*3+j+3)%colores.length];
                    celda.append(n('strong','',d.nombre),n('span','',formato(config,d.valor)));
                    fila.append(celda);
                });
                figura.append(fila);
            });
        } else {
            const barra=n('div','analitica-apilada');
            config.datos.filter(d=>d.valor>0).forEach((d,i)=>{
                const tramo=marca(n('div'),d.nombre+' · '+formato(config,d.valor));
                tramo.style.flexGrow=d.valor;tramo.style.background=color(config.datos.indexOf(d));
                barra.append(tramo);
            });
            figura.append(barra,leyenda(config.datos.map(d=>d.nombre+' · '+formato(config,d.valor)),colores));
        }
        return figura;
    }

    function columnas(config) {
        const caja=n('div','analitica-dibujo');
        const rejilla=n('div','analitica-columnas');
        const max=Math.max(1,...config.datos.flatMap(d=>d.valores));
        for(const d of config.datos) {
            const grupo=n('div','analitica-columna-grupo');
            const barras=n('div','analitica-columna-barras');
            d.valores.forEach((valor,i)=>{
                const elemento=marca(n('div','analitica-columna'),d.nombre+' · '+config.leyenda[i]+' '+valor);
                elemento.style.height=Math.max(2,valor/max*100)+'%';elemento.style.background=estructura[i];
                barras.append(elemento);
            });
            grupo.append(barras,n('span','',d.nombre));
            rejilla.append(grupo);
        }
        caja.append(rejilla,leyenda(config.leyenda,estructura));
        return caja;
    }

    /* SVG responsivo con escala común, trazado suavizado y datos en cada punto. */
    function trazado(config) {
        const caja=n('div','analitica-dibujo');
        const lienzo=svg('svg',{viewBox:'0 0 640 214','aria-label':config.titulo});
        caja.append(lienzo);
        const curva=config.tipo==='curva';
        const paleta=curva?['#e11d48','#c2410c']:['#047857','#475569'];
        const max=Math.max(1,...config.datos.flatMap(d=>curva?d.valores:[d.valor,d.meta]));
        const paso=560/config.datos.length;
        const x=i=>52+paso*(i+.5);
        const y=v=>175-v/max*140;
        for(const fraccion of [0,.25,.5,.75,1]) {
            const alto=y(max*fraccion);
            lienzo.append(svg('line',{x1:50,y1:alto,x2:614,y2:alto,stroke:'#e2e8f0'}));
        }
        function detalle(elemento,texto) {
            lienzo.append(detalleSvg(elemento,texto));
        }
        const trayectoria=(puntos,suave)=>puntos.map(([xx,yy],i)=>{
            if(!i) return 'M'+xx+' '+yy;
            const [px,py]=puntos[i-1], centro=(px+xx)/2;
            return suave?'C'+centro+' '+py+' '+centro+' '+yy+' '+xx+' '+yy:'L'+xx+' '+yy;
        }).join(' ');
        if(curva) {
            const defs=svg('defs');
            const grad=svg('linearGradient',{id:'analitica-coral',x1:'0%',x2:'0%',y1:'0%',y2:'100%'});
            grad.append(svg('stop',{offset:'0%','stop-color':'#fb7185','stop-opacity':'.45'}),svg('stop',{offset:'100%','stop-color':'#fb7185','stop-opacity':'0'}));
            defs.append(grad);lienzo.append(defs);
            config.leyenda.forEach((serie,i)=>{
                const puntos=config.datos.map((d,j)=>[x(j),y(d.valores[i])]);
                const ruta=trayectoria(puntos,true);
                if(!i) lienzo.append(svg('path',{d:ruta+' L'+x(puntos.length-1)+' 175 L'+x(0)+' 175 Z',fill:'url(#analitica-coral)'}));
                lienzo.append(svg('path',{d:ruta,fill:'none',stroke:paleta[i],'stroke-width':3}));
                puntos.forEach(([cx,cy],j)=>detalle(svg('circle',{cx,cy,r:5,fill:paleta[i]}),config.datos[j].nombre+' · '+serie+' '+config.datos[j].valores[i]));
            });
        } else {
            config.datos.forEach((d,i)=>detalle(svg('rect',{x:x(i)-paso*.22,y:y(d.valor),width:paso*.44,height:Math.max(2,175-y(d.valor)),rx:3,fill:paleta[0]}),d.nombre+' · Recaudado '+formato(config,d.valor)));
            const metas=config.datos.map((d,i)=>[x(i),y(d.meta)]);
            const ruta=metas.length===1?'M'+(x(0)-28)+' '+metas[0][1]+' H'+(x(0)+28):trayectoria(metas,false);
            lienzo.append(svg('path',{d:ruta,fill:'none',stroke:paleta[1],'stroke-width':2,'stroke-dasharray':'6 5'}));
            metas.forEach(([cx,cy],i)=>detalle(svg('circle',{cx,cy,r:4,fill:paleta[1]}),config.datos[i].nombre+' · Meta '+formato(config,config.datos[i].meta)));
        }
        config.datos.forEach((d,i)=>{
            const t=svg('text',{x:x(i),y:195,'text-anchor':'middle',fill:'#475569','font-size':10});
            t.textContent=config.tipo==='curva'?d.nombre.slice(5):d.nombre;
            lienzo.append(t);
        });
        caja.append(leyenda(config.leyenda,paleta));
        return caja;
    }

    /* Inserta el panel al final del área principal; los formularios siguen como diálogos. */
    function mostrar(config) {
        if(!config) return;
        let panel=document.querySelector('#analitica');
        if(!panel) {
            panel=n('section','panel analitica');
            panel.id='analitica';panel.setAttribute('aria-labelledby','tituloAnalitica');
            document.querySelector('main').append(panel);
        }
        const titulo=n('h2','','Analítica y Estadísticas Ejecutivas');
        titulo.id='tituloAnalitica';
        panel.replaceChildren(titulo,n('p','analitica-subtitulo',config.titulo));
        if(!config.datos.length) { panel.append(n('p','analitica-vacia','No hay datos para los filtros seleccionados.'));return; }
        const grafico=config.tipo==='columnas'?columnas(config):['curva','combinado'].includes(config.tipo)?trazado(config):proporcionados(config);
        panel.append(grafico,resumen(config));
    }
    return {series,etiqueta,barras,anillo,mapa,ocupaciones,estadoUnidad,actividad,cobranza,periodo,mesRecibo,pagado,mostrar};
})();

