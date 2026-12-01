# Auditoría del registro de residentes de HabitadEX

1 de diciembre de 2026, Lima.

## Reproducción en la versión anterior

| Escenario | Respuesta observada |
| --- | --- |
| Torre B - 201, primer responsable con rol FAMILIAR | 409. El servicio exigía propietario o inquilino. |
| Torre B - 201, primer responsable con rol INQUILINO desde la asignación rápida | 201. El valor verdadero se guardó. |
| Torre A - 101, segundo responsable en la ruta de vínculos | 409. El servicio ya rechazaba este caso. MySQL carecía de un índice que protegiera la unicidad fuera de la aplicación. |

El formulario enviaba `responsablePago` como booleano JSON. El DTO, el mapeo y la columna `responsable_pago BIT(1)` representaban el mismo dato. El bloqueo reproducido surgía de una condición por rol en `UnidadPersonaService`. El proyecto registra la ficha en `/api/personas` y la asignación mediante `/api/unidad-personas`.

## Cambios aplicados

- El primer responsable puede ser propietario, inquilino o familiar. Un segundo responsable activo recibe `409` con el nombre de la torre y el número del departamento.
- La verificación se hace con una consulta derivada dentro de la transacción, después de bloquear la unidad. La edición excluye el vínculo editado. El vínculo finalizado libera el lugar de responsable.
- MySQL garantiza la unicidad con un índice sobre una columna generada. Los convivientes y los vínculos históricos pueden compartir la unidad. La migración 13 se probó dos veces y un intento directo de insertar un segundo responsable fue rechazado.
- La ficha con DNI repetido usa una excepción de conflicto explícita. El manejador convierte las infracciones de validación Jakarta a `400` y conserva el formato común de error.
- El formulario mantiene los campos editados y muestra el mensaje del servidor cuando llega `409`. La prueba en Chrome envió un booleano verdadero, verificó la alerta y reenvió con falso. El segundo envío se guardó con `201`.
- El frontend sigue utilizando el mismo origen que la API. La consulta de DNI se ejecuta mediante RestClient en el backend.

## Ejecución y alcance

- Maven ejecutó una compilación limpia con `mvn -o -B clean verify` en una copia aislada. Aprobaron 19 pruebas JUnit, incluidas 6 para el vínculo unidad-persona.
- La batería de integración verificó 86 respuestas HTTP, todas con el resultado esperado. Se recorrieron 19 vistas de Chrome.
- Newman ejecutó la colección Postman con 21 solicitudes y 40 aserciones aprobadas. Se usó otro esquema ficticio para partir de cuotas sin pagar.
- Se verificaron el alta, la consulta, la edición, la validación de datos, los recursos inexistentes y los conflictos. La prueba concurrente produjo un `201` y un `409`, con un solo responsable persistido.
- Cobranza emitió ocho recibos por S/ 680.00, bloqueó una segunda liquidación y permitió revertirla. El pago de la cuota morosa dejó saldo cero, registró la fecha y retiró la unidad del reporte.
- El proveedor simulado cubrió DNI encontrado, DNI ausente, respuesta incompleta y proveedor inaccesible. Sigue pendiente la API compartida real. SMTP y WhatsApp se revisaron desde sus pantallas y consultas de configuración. El envío real quedó fuera de la prueba.

| Código HTTP | Casos verificados |
| --- | ---: |
| 200 | 50 |
| 201 | 6 |
| 204 | 1 |
| 400 | 8 |
| 401 | 1 |
| 403 | 3 |
| 404 | 6 |
| 409 | 9 |
| 502 | 1 |
| 503 | 1 |

## Migración y arranque

- En `condominios_db`, la huella de los 77 vínculos existentes coincidió antes y después de aplicar la migración 13.
- En `condominios_academico`, la huella de los 6 vínculos existentes también coincidió.
- Las dos instancias reiniciaron con el código actualizado. Login, catálogo MySQL, Swagger y JavaScript respondieron en 8080 y 18083.
- Las pruebas de escritura de la batería se ejecutaron en esquemas ficticios separados.

## Registro de casos HTTP

| Caso | Esperado | Observado |
| --- | ---: | ---: |
| Anónimo sin acceso a personas | 401 | 401 |
| Inicio de sesión administrador | 200 | 200 |
| Escritura sin CSRF | 403 | 403 |
| Inicio de sesión residente | 200 | 200 |
| Permisos del residente para su propia cuenta | 200 | 200 |
| Residente no accede a gestión de usuarios | 403 | 403 |
| Residente no puede publicar vínculos | 403 | 403 |
| Lectura /api/condominios | 200 | 200 |
| Lectura /api/bloques | 200 | 200 |
| Lectura /api/unidades | 200 | 200 |
| Lectura /api/personas | 200 | 200 |
| Lectura /api/unidad-personas | 200 | 200 |
| Lectura /api/empleados | 200 | 200 |
| Lectura /api/areas-comunes | 200 | 200 |
| Lectura /api/incidencias | 200 | 200 |
| Lectura /api/categorias-gasto | 200 | 200 |
| Lectura /api/proveedores | 200 | 200 |
| Lectura /api/gastos | 200 | 200 |
| Lectura /api/periodos | 200 | 200 |
| Lectura /api/recibos | 200 | 200 |
| Lectura /api/pagos | 200 | 200 |
| Lectura /api/panel/plano | 200 | 200 |
| Lectura /api/panel/unidades | 200 | 200 |
| Lectura /api/reportes/unidades | 200 | 200 |
| Lectura /api/acceso/usuarios | 200 | 200 |
| Lectura /api/acceso/roles | 200 | 200 |
| Lectura /api/acceso/tipos-documento | 200 | 200 |
| Lectura /api/acceso/perfil | 200 | 200 |
| Lectura /api/bitacora | 200 | 200 |
| Lectura /api/correos/pendientes | 200 | 200 |
| Lectura /api/configuracion/cobranza/1 | 200 | 200 |
| Lectura /api/configuracion/whatsapp | 200 | 200 |
| Lectura /api/correos/configuracion | 200 | 200 |
| Lectura /api/unidades/visibles | 200 | 200 |
| Alta de ficha nueva con Location | 201 | 201 |
| DTO de persona se lee correctamente | 200 | 200 |
| DNI único al intentar alta adicional | 409 | 409 |
| Documento mal formado | 400 | 400 |
| Campos obligatorios de persona | 400 | 400 |
| Persona inexistente | 404 | 404 |
| ID no numérico devuelve 400 | 400 | 400 |
| Misma torre y número no se duplican | 409 | 409 |
| Departamento inexistente | 404 | 404 |
| Estado de limpieza inválido | 400 | 400 |
| Actualizar limpieza de una unidad | 204 | 204 |
| Persistencia del cambio de limpieza | 200 | 200 |
| Primer FAMILIAR responsable se guarda como true | 201 | 201 |
| Editar al responsable actual conserva su lugar | 200 | 200 |
| Segundo responsable en Torre A - 101 | 409 | 409 |
| Cohabitante en 101 sin responsabilidad | 201 | 201 |
| Segundo vínculo idéntico también es conflicto | 409 | 409 |
| Cambio posterior de cohabitante a segundo responsable | 409 | 409 |
| Conflicto no modifica al cohabitante guardado | 200 | 200 |
| Unidad no existe para asignación | 404 | 404 |
| Persona no existe para asignación | 404 | 404 |
| DTO rechaza responsable null | 400 | 400 |
| Fechas incompatibles devuelven 400 | 400 | 400 |
| Cerrar vínculo libera el cupo de responsabilidad | 200 | 200 |
| Segunda sesión administrativa para concurrencia | 200 | 200 |
| Altas simultáneas de responsable en unidad 201 | 201 | 201 |
| Altas simultáneas de responsable en unidad 201 | 409 | 409 |
| Un solo responsable vigente después de competir | 200 | 200 |
| Consulta de períodos de cobro | 200 | 200 |
| Vista previa de liquidación | 200 | 200 |
| Liquidación de cuota por unidad | 200 | 200 |
| Cuotas liquidadas tienen detalle y montos | 200 | 200 |
| Bloqueo de doble liquidación | 409 | 409 |
| Reversión de liquidación sin pagos | 200 | 200 |
| Consulta de cuotas | 200 | 200 |
| Mora automática antes del pago | 200 | 200 |
| Detalle de cuota | 200 | 200 |
| Cuota inexistente | 404 | 404 |
| Monto inexacto devuelve 400 | 400 | 400 |
| Pago exacto devuelve 201 | 201 | 201 |
| Saldo y fecha luego de pagar | 200 | 200 |
| Cuota pagada bloquea un pago repetido | 409 | 409 |
| Mora se recalcula tras pagar | 200 | 200 |
| DNI realista simulado se mapea a DTO | 200 | 200 |
| DNI mal formado se valida antes del proveedor | 400 | 400 |
| DNI no encontrado en simulador | 404 | 404 |
| Respuesta externa inválida | 502 | 502 |
| Proveedor simulado inaccesible | 503 | 503 |
| OpenAPI publica los códigos de vínculos | 200 | 200 |
| Swagger UI abre | 200 | 200 |
| Formulario navegador con responsable=true | 409 | 409 |
| Formulario navegador con responsable=false | 201 | 201 |
