# HabitadEX · Sistema de gestión de condominios

Aplicación Spring Boot, MySQL 8 y HTML, CSS y JavaScript sin framework. Las 19 vistas y la pantalla administrativa de Configuración se sirven desde `backend/src/main/resources/static`. Cada una tiene su HTML, CSS y JavaScript. Comparten `css/global.css` y `js/navbar.js`, que centraliza el menú, la sesión, las peticiones, la búsqueda y los editores comunes. Los formularios y las filas dinámicas se declaran en HTML.

## Arranque

Requiere JDK 21, Maven y MySQL 8. El proyecto configura Hibernate con `spring.jpa.hibernate.ddl-auto=update`. Configura la contraseña de MySQL en `DB_PASSWORD`. En instalaciones locales ya configuradas, el arranque también puede leer `local.mysql.password` desde el archivo ignorado `application-local-secrets.properties` en la raíz del proyecto.

- **Demostración desde cero.** Ejecuta `database.sql` sobre un esquema vacío. Crea condominios_academico con 5 personas, 5 departamentos, 6 cuotas, 5 pagos y 5 cuentas ficticias inactivas.
- **Primer administrador.** Al iniciar, el servidor muestra el código inicial en la consola local. Abre el formulario de registro, usa ese código y elige tu propia contraseña. Para usar la colección Postman, configura sus variables correoDemo y claveDemo en el entorno local.
- **Base existente.** Aplica la migración 11 sobre `condominios_db` cuando corresponda. Después ejecuta `backend/database/13_responsable_pago_vigente.sql` para impedir responsables de pago vigentes duplicados. La aplicación exige un responsable desde el primer vínculo vigente. Usa Hacer responsable en la fila de otro conviviente para transferir el cargo.

En PowerShell moderno, desde esta carpeta:

```powershell
$env:DB_PASSWORD = Read-Host 'Contraseña de MySQL' -MaskInput
$env:DB_NAME = 'condominios_academico'
mvn clean verify
mvn spring-boot:run
```

Para usar la instalación existente establece `DB_NAME=condominios_db`. Los valores predeterminados son `DB_HOST=localhost`, `DB_PORT=3306`, `DB_USER=root` y `DB_NAME=condominios_db`. Abre [inicio de sesión](http://localhost:8080/login.html) o [Swagger UI](http://localhost:8080/swagger-ui.html).

La cuenta ADMIN se guarda en `usuario` con `id_persona=NULL`. Una cuenta residente depende de una ficha de persona y queda pendiente de activación al registrarse. La vinculación vigente determina las unidades a las que tiene acceso. Los comprobantes adjuntos se guardan en el directorio definido por `app.comprobantes-dir`.

## Modelo y reglas

| Entidad Java | Tabla MySQL | Datos y relaciones |
| --- | --- | --- |
| `Residente` | `persona` | El DNI es `nro_documento` cuando `tipo_documento=DNI`. La ficha guarda nombres, apellidos y teléfono. Los departamentos se vinculan mediante `unidad_persona`, con rol y fechas de vigencia. |
| `Departamento` | `unidad` | Número único por bloque, torre por `id_bloque`, área en m² e indicador booleano `mora`. Tiene varias cuotas. |
| `Cuota` | `recibo` | Una cuota por unidad y período. `periodo` guarda mes y año. El importe corresponde a `total`, y el recibo guarda saldo, estado y `fecha_pago`. |
| `Pago` | `pago` | FK al recibo, monto, fecha y método. Puede conservar abonos históricos. |
| `Usuario` | `usuario` | Nombre, correo único, hash PBKDF2 y rol. La asociación a persona es opcional para ADMIN. |

- **Morosidad.** Se marca cuando queda una cuota PENDIENTE, VENCIDA o PARCIAL de un mes anterior. El sistema recalcula al arrancar, cada hora de Lima, al liquidar o revertir un período y al confirmar un pago. La consulta del reporte se ejecuta en una transacción de solo lectura.
- **Pago.** La operación administrativa bloquea la cuota, comprueba su estado y exige el total vigente exacto. Un importe distinto devuelve 400. Una cuota saldada o cancelada, o un abono existente que entra en conflicto, devuelve 409. El pago confirmado registra la fecha, deja el saldo en cero y recalcula el indicador de la unidad en la misma transacción. El envío del residente queda en revisión hasta que una cuenta autorizada apruebe el comprobante.
- **API.** Los controladores reciben y devuelven DTOs. Los errores JSON incluyen `timestamp`, `status`, `error`, `message`, `path` y, cuando hay validación por campo, `detalles`. `mensaje` es un alias para las vistas existentes. Una alta devuelve 201, una lectura o edición devuelve 200 y una operación sin cuerpo puede devolver 204.

## Rutas principales

| Módulo | Rutas |
| --- | --- |
| Sesión y cuentas | `GET /api/acceso/sesion`, `POST /api/acceso/login`, `POST /api/acceso/registro`, `POST /api/acceso/salir`, `GET /api/acceso/tipos-documento`, `GET/PUT /api/acceso/perfil`, `GET /api/acceso/sesiones`, `GET /api/acceso/usuarios`, `GET /api/acceso/roles`, `POST /api/acceso/usuarios/empleados`, `PUT /api/acceso/usuarios/{id}`, `PUT /api/acceso/usuarios/{id}/estado`, `PUT /api/acceso/usuarios/{id}/clave` |
| Catálogos y operación | CRUD en `/api/condominios`, `/api/bloques`, `/api/unidades`, `/api/personas`, `/api/unidad-personas`, `/api/empleados`, `/api/areas-comunes`, `/api/incidencias`, `/api/categorias-gasto`, `/api/proveedores`, `/api/gastos` |
| Cuotas y períodos | `GET /api/recibos`, `GET /api/recibos/{id}`, `GET /api/recibos/{id}/detalle`, `POST /api/recibos/actualizar-moras`, `GET /api/recibos/morosos`, `POST /api/recibos/morosos/recalcular`, CRUD de `/api/periodos` y acciones `vista-previa`, `liquidar`, `revertir`, `cerrar` |
| Pagos | CRUD en `/api/pagos`, `POST /api/pagos/{id}/validar`, `POST /api/pagos/{id}/rechazar`, `GET/POST /api/pagos/{id}/comprobante` |
| Acceso residencial | `GET /api/unidades/visibles`, `GET /api/propietario/recibos`, `GET/POST /api/propietario/pagos`, `POST /api/propietario/pagos/{id}/comprobante`, `GET/POST /api/propietario/incidencias` |
| Panel y reportes | `GET /api/panel/plano`, `GET /api/panel/unidades`, `GET /api/reportes/unidades`, `GET /api/cambios`, `POST /api/unidad-personas/asignar`, `PUT /api/unidades/{id}/limpieza`, `PUT /api/unidades/limpieza-lote`, `POST /api/unidades/recalcular-alicuotas` |
| Configuración | `GET/PUT /api/configuracion/cobranza/{id}`, `GET/PUT /api/configuracion/whatsapp`, `POST /api/configuracion/respaldo`, `GET /api/contactos/whatsapp`, `GET /api/bitacora`, `POST /api/bitacora/whatsapp-evento`, `GET/PUT /api/correos/configuracion`, `GET /api/correos/pendientes`, `POST /api/correos/recordatorio` |
| Consulta externa | `GET /api/personas/dni/{dni}` |

Para ejecutar una escritura desde Swagger, inicia sesión en el mismo origen, consulta `/api/acceso/sesion` y envía su token en la cabecera `X-CSRF-Token`. Las operaciones siguen sujetas a los permisos del rol. El documento OpenAPI está en `/v3/api-docs`.

### API externa de personas

Configura `personas.api.url` mediante `PERSONAS_API_URL` con la URL base compartida, `PERSONAS_API_TOKEN` si requiere Bearer y, cuando corresponda, `PERSONAS_API_RUTA` con la plantilla de la ruta. El valor predeterminado es `/api/personas/{dni}`. El proveedor debe entregar JSON con `dni`, `nombres` y `apellidos`. El servicio dedicado usa RestClient con tiempos límite, responde 404 si el proveedor no encuentra el DNI, 502 ante una respuesta inválida o rechazada y 503 si falta configuración o la conexión no está disponible. En ese caso se puede registrar la ficha manualmente.

## Panel y módulos

Para habilitar el alta de incidencias de propietarios en una instalación existente, ejecuta `backend/database/09_incidente_reportante.sql` después del script 08. Aplica también `10_colacion_documentos.sql` para que la validación de las fichas funcione en bases cuyo catálogo usa una colación distinta. El campo nuevo admite NULL para las incidencias históricas.

El selector superior cambia el contexto de las tablas, los formularios de alta, el plano y la analítica. Los catálogos compartidos se filtran por sus vínculos operativos. Las personas todavía sin vínculo, las cuentas globales y los eventos de auditoría sin una entidad identificable se consultan en **Todos los condominios**. Una residencia vacía ofrece el alta de su primer bloque y, cuando ya tiene bloque, de su primera unidad.

Cada vista de gestión coloca la tabla principal antes de la analítica. Finanzas usa importes reales registrados y calcula su meta como el 90 % de lo emitido. En áreas comunes se muestra el estado operativo del área y en reportes las cuentas sin acceso a gastos ven tarifas registradas.

El plano agrupa las ventanas por condominio, bloque y piso. La disponibilidad combina el estado registrado de la unidad y sus residentes vigentes. Las ventanas tienen datos al pasar el puntero y al recibir foco. En un módulo con permiso de asignación, una ventana libre abre el formulario con la unidad seleccionada. Cuando el rol puede leer recibos, las demás ventanas llevan a la cuenta de la unidad. El personal de recepción consulta un detalle operativo sin cifras de deuda.

La bandeja conserva hasta 25 avisos por cuenta y navegador. El compositor de WhatsApp abre el borrador y la bitácora registra esa acción. La configuración de cobranza es por condominio. La emisión automática procesa periodos abiertos del mes actual a las 06:00, 12:00 y 18:00, hora de Lima, a partir del día de emisión. La descarga SQL requiere `mysqldump` disponible en PATH o en la ruta definida por `MYSQLDUMP_PATH`. Los archivos de comprobantes guardados en disco requieren un respaldo aparte.

- **Administrador:** acceso a toda la aplicación, cuentas de empleados y recordatorios.
- **Operador:** lectura y escritura operativas. **Consulta:** lectura operativa. La gestión de cuentas y la bitácora son administrativas.
- **Recepción:** panel, unidades, personas, vínculos y reportes de ocupación.
- **Limpieza:** unidades y actualización de limpieza.
- **Residente:** unidades con un vínculo vigente de ocupación o propiedad y cuotas emitidas a su nombre.
- **Propietario:** unidades de propiedad vigente y los recibos a su nombre correspondientes a esas unidades, con los pagos asociados dentro de su ámbito.

Los reportes de ocupación, limpieza y mantenimiento muestran tarifas estimadas de las unidades ocupadas. El importe efectivamente cobrado se consulta en Pagos.

## Recordatorios por Gmail

Habilita la verificación en dos pasos en la cuenta de Google que actuará como remitente y crea una contraseña de aplicación. Antes de iniciar el backend define `SMTP_USER` con el correo y `SMTP_APP_PASSWORD` con la contraseña de aplicación. El servidor usa Gmail en el puerto 587 con STARTTLS. La contraseña se lee del entorno.

En **Configuración → Correo SMTP**, el administrador también puede verificar y aplicar una conexión para la ejecución actual. El formulario prueba la autenticación con Gmail sin enviar mensajes. Al reiniciar se vuelve a la configuración del entorno.

En **Reportes**, el administrador puede filtrar los recibos con saldo, seleccionar hasta 20 y ejecutar el envío. El servidor toma el destinatario de la ficha responsable de cada recibo, comprueba el saldo y muestra el resultado individual. El listado queda disponible aunque falten las credenciales SMTP.

El inventario de la entrega está en [CAMBIOS_ACADEMICOS.md](CAMBIOS_ACADEMICOS.md).

## Entrega académica

Los materiales y la colección importable están en [entrega_academica](entrega_academica). Las evidencias registran la prueba con datos ficticios y un proveedor de DNI simulado. Las cuentas personales, los respaldos operativos y las credenciales locales se mantienen fuera del repositorio.
