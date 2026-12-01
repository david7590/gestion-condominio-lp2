'use strict';

/* Mantiene la selección y el orden sobre los resultados filtrados, también entre páginas. */
class TablaMDC {
    static numericas = new Set(['piso','nroPisos','capacidad','precio','tarifa','sueldo','monto','saldo','total','mes','anio','estadoHttp']);
    static comparador = new Intl.Collator('es-PE',{numeric:true,sensitivity:'base'});
    static nodo(tag,clase,html='') {
        const n=document.createElement(tag);
        n.className=clase;
        n.innerHTML=html; // Solo se usa con el marcado estático del componente.
        return n;
    }
    static casilla(clase,etiqueta,entrada=document.createElement('input')) {
        const caja=this.nodo('div','mdc-checkbox '+clase,
            '<div class="mdc-checkbox__background"><svg class="mdc-checkbox__checkmark" viewBox="0 0 24 24"><path class="mdc-checkbox__checkmark-path" fill="none" d="M1.73 12.91l6.37 6.37 14.14-14.14"/></svg><div class="mdc-checkbox__mixedmark"></div></div><div class="mdc-checkbox__ripple"></div>');
        entrada.type='checkbox';
        entrada.classList.add('mdc-checkbox__native-control');
        entrada.setAttribute('aria-label',etiqueta);
        caja.prepend(entrada);
        return caja;
    }

    constructor(raiz,{celda,fila,id=r=>r.id,seleccionable=()=>true,casillaExistente=false,cambio=()=>{}}) {
        this.raiz=raiz; this.celda=celda; this.fila=fila;this.id=id;this.seleccionable=seleccionable;
        this.casillaExistente=casillaExistente;this.cambio=cambio;
        this.cuerpo=raiz.querySelector('tbody');
        this.registros=[];this.seleccion=new Set();this.pagina=0;this.tamano=10;this.peticion=0;
        const cabecera=raiz.querySelector('thead tr');
        cabecera.classList.add('mdc-data-table__header-row');
        this.cuerpo.classList.add('mdc-data-table__content');
        this.columnas=[...cabecera.cells].filter(c=>!c.hasAttribute('data-acciones')&&!c.hasAttribute('data-seleccion'));
        for(const [i,c] of [...cabecera.cells].entries()) {
            c.scope='col';c.classList.add('mdc-data-table__header-cell');
            if(!this.columnas.includes(c)) continue;
            const campo=c.dataset.columna??String(i);
            c.dataset.columnId=campo;
            const numerico=TablaMDC.numericas.has(campo)||c.hasAttribute('data-numerico');
            if(numerico)c.classList.add('mdc-data-table__header-cell--numeric');
            c.classList.add('mdc-data-table__header-cell--with-sort');
            c.setAttribute('aria-sort','none');
            const texto=c.textContent;
            const controles=TablaMDC.nodo('div','mdc-data-table__header-cell-wrapper',
                '<span class="mdc-data-table__header-cell-label"></span><button type="button" class="mdc-icon-button mdc-data-table__sort-icon-button"><span aria-hidden="true">↑</span></button><span class="mdc-data-table__sort-status-label"></span>');
            controles.firstElementChild.textContent=texto;
            const boton=controles.querySelector('button');
            boton.setAttribute('aria-label','Ordenar por '+texto);
            c.replaceChildren(controles);
        }
        const th=casillaExistente?cabecera.querySelector('[data-seleccion]'):document.createElement('th');
        th.scope='col';
        th.classList.add('mdc-data-table__header-cell','mdc-data-table__header-cell--checkbox');
        th.replaceChildren(TablaMDC.casilla('mdc-data-table__header-row-checkbox','Seleccionar filas de esta página'));
        if(!casillaExistente)cabecera.prepend(th);
        this.todas=th.querySelector('input');
        this.progreso=TablaMDC.nodo('div','mdc-data-table__progress-indicator',
            '<div class="mdc-data-table__scrim"></div><div class="mdc-linear-progress mdc-linear-progress--indeterminate mdc-data-table__linear-progress" role="progressbar" aria-label="Cargando"><div class="mdc-linear-progress__buffer"><div class="mdc-linear-progress__buffer-bar"></div><div class="mdc-linear-progress__buffer-dots"></div></div><div class="mdc-linear-progress__bar mdc-linear-progress__primary-bar"><span class="mdc-linear-progress__bar-inner"></span></div><div class="mdc-linear-progress__bar mdc-linear-progress__secondary-bar"><span class="mdc-linear-progress__bar-inner"></span></div></div>');
        this.progreso.hidden=true;
        this.raiz.prepend(this.progreso);
        this.pie=TablaMDC.nodo('div','mdc-data-table__pagination',
            '<div class="mdc-data-table__pagination-trailing"><label class="mdc-data-table__pagination-rows-per-page">Filas por página <select class="mdc-data-table__pagination-rows-per-page-select"><option>10</option><option>25</option><option>100</option></select></label><div class="mdc-data-table__pagination-navigation"><span class="mdc-data-table__pagination-total" aria-live="polite"></span></div></div>');
        const nav=this.pie.querySelector('.mdc-data-table__pagination-navigation');
        this.rango=nav.firstElementChild;
        this.botones=[['first_page','«','Primera página'],['chevron_left','‹','Página anterior'],['chevron_right','›','Página siguiente'],['last_page','»','Última página']]
            .map(([icono,alternativa,etiqueta],i)=>{
                const boton=TablaMDC.nodo('button','mdc-icon-button mdc-data-table__pagination-button',
                    '<span class="material-icons" aria-hidden="true">'+icono+'</span><span class="icono-alterno" aria-hidden="true">'+alternativa+'</span>');
                boton.type='button';boton.setAttribute('aria-label',etiqueta);
                boton.onclick=()=>{this.pagina=[0,this.pagina-1,this.pagina+1,this.ultima()][i];this.renderizar();};
                nav.append(boton);return boton;
            });
        this.pie.querySelector('select').onchange=e=>{this.tamano=Number(e.target.value);this.pagina=0;this.renderizar();};
        raiz.append(this.pie);
        const Oficial=window.mdc?.dataTable?.MDCDataTable;
        if(Oficial) {
            this.mdc=new mdc.dataTable.MDCDataTable(raiz);
            raiz.classList.add('mdc-disponible');
        }
        raiz.addEventListener('MDCDataTable:sorted',e=>this.ordenar(e.detail.columnId,e.detail.sortValue));
        raiz.addEventListener('click',e=>{
            if(this.mdc) return;
            const c=e.target.closest('[data-column-id]');
            if(c) this.ordenar(c.dataset.columnId,c.getAttribute('aria-sort')==='ascending'?'descending':'ascending');
        });
        // El motor oficial maneja la capa visual. Se descartan las filas no seleccionables al usar el encabezado.
        raiz.addEventListener('change',e=>{
            if(e.target===this.todas) {
                const idsOficiales=this.mdc?new Set(this.mdc.getSelectedRowIds()):null;
                for(const fila of this.cuerpo.rows) {
                    const id=fila.dataset.rowId;
                    if(fila.querySelector('input[type=checkbox]').disabled) continue;
                    this.marcar(id,idsOficiales?idsOficiales.has(id):this.todas.checked);
                }
            } else if(e.target.matches('.mdc-data-table__row-checkbox input')) {
                this.marcar(e.target.closest('tr').dataset.rowId,e.target.checked);
            } else return;
            this.pintarSeleccion();this.cambio(this.getSelectedRowIds());
        });
    }

    static buscar(entrada,pintar) { entrada.addEventListener('input',()=>pintar(entrada.value)); }
    ultima() { return Math.max(0,Math.ceil(this.registros.length/this.tamano)-1); }
    marcar(id,activo) { if(activo)this.seleccion.add(id);else this.seleccion.delete(id); }
    getSelectedRowIds() { return [...this.seleccion]; }
    limpiarSeleccion() { this.seleccion.clear();this.pintarSeleccion();this.cambio([]); }

    actualizar(registros,clave='') {
        if(clave!==this.clave) {this.pagina=0;this.seleccion.clear();this.clave=clave;}
        this.registros=registros;
        const disponibles=new Set(registros.filter(this.seleccionable).map(r=>String(this.id(r))));
        for(const id of this.seleccion) if(!disponibles.has(id))this.seleccion.delete(id);
        this.renderizar();
    }
    ordenar(campo,sentido) {
        this.orden={campo,sentido};
        for(const c of this.columnas) {
            const activa=c.dataset.columnId===campo;
            c.setAttribute('aria-sort',activa?sentido:'none');
            c.classList.toggle('mdc-data-table__header-cell--sorted',activa);
            c.classList.toggle('mdc-data-table__header-cell--sorted-descending',activa&&sentido==='descending');
            c.querySelector('button span').textContent=activa&&sentido==='descending'?'↓':'↑';
        }
        this.pagina=0;this.renderizar();
    }
    pintarSeleccion() {
        const activas=[];
        const oficiales=[];
        for(const fila of this.cuerpo.rows) {
            const entrada=fila.querySelector('.mdc-data-table__row-checkbox input');
            const activa=!entrada.disabled&&this.seleccion.has(fila.dataset.rowId);
            if(!entrada.disabled)activas.push(activa);
            if(activa)oficiales.push(fila.dataset.rowId);
            if(!this.mdc){
                entrada.checked=activa;
                fila.classList.toggle('mdc-data-table__row--selected',activa);
                fila.setAttribute('aria-selected',String(activa));
            }
        }
        if(this.mdc)this.mdc.setSelectedRowIds(oficiales);
        this.todas.disabled=!activas.length;
        this.todas.checked=activas.length>0&&activas.every(Boolean);
        this.todas.indeterminate=activas.some(Boolean)&&!this.todas.checked;
    }
    renderizar() {
        const ordenados=[...this.registros];
        if(this.orden) {
            const {campo,sentido}=this.orden;
            ordenados.sort((a,b)=>{
                const x=this.celda(a,campo),y=this.celda(b,campo);
                if(x==null||y==null)return x==null?(y==null?0:1):-1;
                const diferencia=typeof x==='number'&&typeof y==='number'?x-y:TablaMDC.comparador.compare(String(x),String(y));
                return sentido==='descending'?-diferencia:diferencia;
            });
        }
        this.pagina=Math.min(Math.max(0,this.pagina),this.ultima());
        const inicio=this.pagina*this.tamano, fin=Math.min(inicio+this.tamano,ordenados.length);
        this.cuerpo.replaceChildren(...ordenados.slice(inicio,fin).map(registro=>{
            const vista=this.fila(registro);
            const tr=vista.querySelector('tr');
            tr.classList.add('mdc-data-table__row');tr.dataset.rowId=this.id(registro);
            const td=this.casillaExistente?tr.cells[0]:document.createElement('td');
            const control=TablaMDC.casilla('mdc-data-table__row-checkbox','Seleccionar fila '+this.id(registro),td.querySelector('input')??undefined);
            control.firstElementChild.disabled=!this.seleccionable(registro);
            td.classList.add('mdc-data-table__cell--checkbox');td.replaceChildren(control);
            if(!this.casillaExistente)tr.prepend(td);
            for(const [i,c] of [...tr.cells].entries()) {
                c.classList.add('mdc-data-table__cell');
                const h=this.raiz.querySelector('thead tr').cells[i];
                if(h?.classList.contains('mdc-data-table__header-cell--numeric'))c.classList.add('mdc-data-table__cell--numeric');
            }
            return vista;
        }));
        this.mdc?.layout();
        this.pintarSeleccion();
        this.rango.textContent=(ordenados.length?inicio+1+'–'+fin:'0')+' de '+ordenados.length;
        this.botones.forEach((b,i)=>{b.disabled=i<2?this.pagina===0:this.pagina===this.ultima();});
        this.cambio(this.getSelectedRowIds());
    }

    async durante(operacion) {
        if(++this.peticion===1) {
            this.progreso.hidden=false;
            this.raiz.setAttribute('aria-busy','true');
            this.mdc?.showProgress();
        }
        try {return await operacion();}
        finally {
            if(--this.peticion===0) {
                this.mdc?.hideProgress();this.progreso.hidden=true;this.raiz.setAttribute('aria-busy','false');
            }
        }
    }
}

