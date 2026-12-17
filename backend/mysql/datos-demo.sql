-- Ejecutar después de iniciar plan-service y evaluation-service.
-- Los identificadores fijos permiten repetir la carga sin duplicar filas
-- ni restablecer el progreso de una demostración anterior.
SET NAMES utf8mb4;
START TRANSACTION;

SET @demo_ana = 'd7a82d83-6594-417d-809a-22248231fc82';
SET @demo_luis = 'f1939590-e74a-496e-a1ef-d53ee4757551';
SET @ahora = CURRENT_TIMESTAMP(3);
SET @fecha_movil = UNIX_TIMESTAMP(@ahora) * 1000;

INSERT INTO tiotec_evaluaciones.evaluation
    (identificador_movil, fecha_movil, created_at, alias, device, answers, active_measures, recommendations)
VALUES
    (UUID_TO_BIN(@demo_ana), @fecha_movil, @ahora, 'Demo Ana', 'Android de prueba', 'true,false,false,false', 1, ''),
    (UUID_TO_BIN(@demo_luis), @fecha_movil - 1000, @ahora - INTERVAL 1 SECOND,
        'Demo Luis', 'iPhone de prueba', 'true,true,false,false', 2, '')
ON DUPLICATE KEY UPDATE id = evaluation.id;

INSERT INTO tiotec_plan.planes_evaluacion (evaluacion_id, revision, version)
VALUES (@demo_ana, 1, 0), (@demo_luis, 1, 0)
ON DUPLICATE KEY UPDATE revision = planes_evaluacion.revision;

INSERT INTO tiotec_plan.acciones_plan
    (evaluacion_id, posicion, accion_id, descripcion, completada)
VALUES
    (@demo_ana, 0, 'actualizaciones', 'Revisa las actualizaciones disponibles.', 1),
    (@demo_ana, 1, 'dobleFactor', 'Activa la autenticación de dos factores.', 1),
    (@demo_ana, 2, 'recuperacion', 'Configura la recuperación de tus cuentas.', 0),
    (@demo_luis, 0, 'dobleFactor', 'Activa la autenticación de dos factores.', 0),
    (@demo_luis, 1, 'recuperacion', 'Configura la recuperación de tus cuentas.', 0)
ON DUPLICATE KEY UPDATE completada = acciones_plan.completada;

COMMIT;

SELECT * FROM tiotec_evaluaciones.vista_evaluaciones;
