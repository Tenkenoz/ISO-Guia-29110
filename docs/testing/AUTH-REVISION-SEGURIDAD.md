# #46 — Resolución de revisión independiente

Revisión de OpenCode (modelo gratuito) y validación central, 2026-12-08.

## Dato sensible en errores — corregido

El manejador de validación reflejaba rejectedValue, que podía contener la contraseña.
La nueva regresión falló en RED porque el JSON400 devolvía el marcador sintético
presentado como password. Ahora se omiten todos los valores rechazados y solo se
exponen campo/mensaje; rejectedValue es opcional en OpenAPI. Suite central GREEN:
31 pruebas, sin fallos/errores/omisiones. No se usaron credenciales reales.

## Revocación de un refresh cuando la cuenta está inactiva — decisión de seguridad

La revisión planteó que fallar después de reclamar un refresh sin crear reemplazo
rompe una rotación. En esta rama ese caso NO constituye una rotación exitosa: el
usuario ya no está activo. La política es revocar su sesión sin emitir reemplazo,
no restaurar un refresh para que sea reutilizable tras reactivar la cuenta. Es una
revocación fallando de forma cerrada. La prueba existente refreshDeUsuarioInactivoEs401
verifica la revocación persistida; RefreshUserRaceTest cubre el interleaving en el
que la baja ocurre después de leer el usuario. Las rotaciones exitosas siguen
reclamando el token e insertando su reemplazo en una transacción.

No se presenta esa observación como una vulnerabilidad de autenticación ni se
elimina el comportamiento seguro para conseguir una aprobación automática. El
revisor humano puede revisar la política y su rastro de auditoría. Los tests de
concurrencia determinista no se describen como pruebas de carga reales.

## Mejoras no bloqueantes

Quedan como endurecimiento adicional, no como funcionalidad declarada del sprint:
política explícita de longitud en bytes para BCrypt y Vary de preflight completo.
No hay secretos productivos fijos; las cuentas demo requieren habilitación y clave
local explícitas. Esta revisión asistida no sustituye revisión del equipo.
