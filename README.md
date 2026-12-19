# boveda-ms-moderacion

Microservicio de moderación del foro de Bóveda Mítica: normas de la comunidad, reportes de usuarios, resolución por moderadores y sanciones (advertencia, suspensión y baneo). Puerto 8085, esquema Oracle `BOVEDA_MODERACION`.

Lo generé con `boveda-arquetipo` 1.0.0:

```bash
mvn archetype:generate -DarchetypeGroupId=cl.boveda -DarchetypeArtifactId=boveda-microservicio-archetype \
  -DarchetypeVersion=1.0.0 -DgroupId=cl.boveda -DartifactId=boveda-ms-moderacion -Dversion=1.0.0 \
  -Dpackage=cl.boveda.moderacion -DnombreServicio=moderacion -Dpuerto=8085 -Desquema=BOVEDA_MODERACION \
  -DinteractiveMode=false
```

## Endpoints

Todas las respuestas usan el formato `{exito, mensaje, datos, fecha}`.

| Método | Ruta | Acceso | Descripción |
| --- | --- | --- | --- |
| GET | `/api/moderacion/normas` | Público | Normas vigentes de la comunidad |
| POST / PUT | `/api/moderacion/normas[/{id}]` | ADMIN | Crea o actualiza una norma |
| POST | `/api/moderacion/reportes` | Autenticado | Reporta un tema o comentario indicando la norma infringida |
| GET | `/api/moderacion/reportes/mios` | Autenticado | Reportes enviados y su resolución |
| GET | `/api/moderacion/reportes?estado=` | MODERADOR o ADMIN | Cola de reportes |
| GET | `/api/moderacion/reportes/{id}` | MODERADOR o ADMIN | Detalle con la copia del contenido reportado |
| POST | `/api/moderacion/reportes/{id}/resolver` | MODERADOR o ADMIN | Descarta u oculta, con sanción opcional al autor |
| GET | `/api/moderacion/sanciones/mias` | Autenticado | Historial de sanciones propias |
| GET | `/api/moderacion/sanciones?usuarioId=` | MODERADOR o ADMIN | Historial de sanciones |
| POST | `/api/moderacion/sanciones` | MODERADOR o ADMIN (baneo solo ADMIN) | Sanción directa |
| POST | `/api/moderacion/sanciones/{id}/levantar` | MODERADOR o ADMIN (baneo solo ADMIN) | Levanta una sanción |
| GET | `/api/moderacion/resumen` | MODERADOR o ADMIN | Reportes por estado y por norma, sanciones vigentes por tipo |

Swagger UI: `http://localhost:8085/swagger-ui.html`.

## Flujo de un reporte

1. Un usuario reporta un tema o comentario. El servicio consulta el contenido en ms-foro (`/interno/foro/contenido`) y guarda una copia del autor, el título y un extracto.
2. No se puede reportar contenido propio ni repetir un reporte pendiente sobre el mismo contenido.
3. El moderador resuelve:
   - DESCARTAR: el contenido no infringe normas. Solo se cierra ese reporte.
   - OCULTAR: ms-foro oculta el contenido y se cierran todos los reportes pendientes sobre él. Puede incluir una sanción para el autor.
4. El reportante ve el resultado en `/reportes/mios`.

## Sanciones (patrón Strategy)

Cada tipo implementa `AplicacionSancion` y `CatalogoSanciones` entrega la estrategia según el tipo.

| Tipo | Duración | Efecto en ms-foro | Quién la aplica |
| --- | --- | --- | --- |
| ADVERTENCIA | Sin duración | Ninguno, queda en el historial | MODERADOR o ADMIN |
| SUSPENSION | 1 a 90 días | No puede publicar hasta la fecha de término | MODERADOR o ADMIN |
| BANEO | Permanente | No puede publicar y se oculta todo su contenido | Solo ADMIN |

La sanción se guarda y se aplica en el foro en la misma transacción: si ms-foro no responde, la sanción no queda registrada. Al levantar una sanción, el foro queda con la restricción más fuerte que siga vigente, o sin restricción si no queda ninguna.

## Base de datos

Ejecutar conectado como `BOVEDA_MODERACION`:

1. `db/01_esquema.sql`: crea `normas`, `reportes` y `sanciones`.
2. `db/02_datos.sql`: carga las 5 normas de la comunidad.

## Variables de entorno

| Variable | Uso |
| --- | --- |
| `PUERTO` | Puerto HTTP (8085) |
| `DB_URL` | URL JDBC con `TNS_ADMIN` apuntando al Wallet |
| `DB_USUARIO` | Usuario del esquema (`BOVEDA_MODERACION`) |
| `DB_CLAVE` | Clave del esquema |
| `JWT_SECRETO` | Secreto HS256 compartido con ms-usuarios |
| `FORO_URL` | URL interna de ms-foro (`http://ms-foro:8084` en Docker) |
| `CLAVE_INTERNA` | Clave compartida con ms-foro |

## Pruebas y cobertura

```bash
mvn verify
```

Las pruebas cubren cada estrategia de sanción, el recálculo de restricciones al levantar, los permisos por rol (el moderador no banea), la resolución de reportes con y sin sanción, el cliente HTTP contra un servidor simulado (`MockRestServiceServer`) y las consultas de los repositorios con H2. JaCoCo falla el build bajo 80% de líneas.

```bash
mvn verify sonar:sonar -Dsonar.token=TU_TOKEN
```
