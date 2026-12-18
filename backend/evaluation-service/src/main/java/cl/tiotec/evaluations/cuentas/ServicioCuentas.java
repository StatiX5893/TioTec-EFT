package cl.tiotec.evaluations.cuentas;

import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ServicioCuentas {
    public enum Rol { USUARIO, SUPERVISOR, EDITOR, ADMINISTRADOR }

    public record Perfil(String id, String correo, String nombre, Rol rol) { }
    public record Sesion(String token, Perfil perfil, String codigoRecuperacion) { }
    public record Resumen(long cuentas, long evaluaciones) { }
    public record Aviso(String texto) { }
    private record Cuenta(Perfil perfil, String clave) { }

    private final JdbcTemplate jdbc;
    private final String correoAdmin;
    private final String claveAdmin;
    private final String claveDemo;
    private final boolean servidorLocal;

    public ServicioCuentas(JdbcTemplate jdbc,
                            @Value("${TIOTEC_ADMIN_EMAIL:}") String correoAdmin,
                            @Value("${TIOTEC_ADMIN_PASSWORD:}") String claveAdmin,
                            @Value("${TIOTEC_DEMO_PASSWORD:}") String claveDemo,
                            @Value("${server.address:}") String direccion) {
        this.jdbc = jdbc;
        this.correoAdmin = correoAdmin;
        this.claveAdmin = claveAdmin;
        this.claveDemo = claveDemo;
        this.servidorLocal = direccion.equals("127.0.0.1") || direccion.equals("::1");
    }

    // Usa la conexión de evaluaciones, sin cambiar sus tablas ni los datos guardados.
    @PostConstruct
    void prepararTablas() {
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS tiotec_cuenta (
                    id VARCHAR(36) PRIMARY KEY,
                    correo VARCHAR(254) NOT NULL UNIQUE,
                    nombre VARCHAR(80) NOT NULL,
                    rol VARCHAR(20) NOT NULL,
                    clave VARCHAR(100) NOT NULL,
                    recuperacion VARCHAR(64)
                )
                """);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS tiotec_sesion (
                    huella VARCHAR(64) PRIMARY KEY,
                    cuenta_id VARCHAR(36) NOT NULL,
                    vence BIGINT NOT NULL,
                    FOREIGN KEY (cuenta_id) REFERENCES tiotec_cuenta(id)
                )
                """);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS tiotec_aviso (
                    id INTEGER PRIMARY KEY,
                    texto VARCHAR(300) NOT NULL
                )
                """);
        try {
            jdbc.update("INSERT INTO tiotec_aviso (id, texto) VALUES (1, '')");
        } catch (DuplicateKeyException existente) {
            // Se conserva el aviso publicado en un inicio anterior.
        }

        crearCuentasDemo();
        if (correoAdmin.isBlank() && claveAdmin.isBlank()) return;
        String correo = correoValido(correoAdmin);
        validarClave(claveAdmin);
        List<Cuenta> existentes = cuentasPorCorreo(correo, false);
        if (!existentes.isEmpty()) {
            if (existentes.get(0).perfil().rol() != Rol.ADMINISTRADOR) {
                throw new IllegalStateException("Usa un correo reservado para crear al administrador inicial.");
            }
            return;
        }
        crear(correo, "Administración TíoTec", claveAdmin, Rol.ADMINISTRADOR, null);
    }

    // Las cuentas ficticias solo se habilitan al indicar una clave en el entorno local.
    private void crearCuentasDemo() {
        if (claveDemo.isBlank()) return;
        if (!servidorLocal || claveDemo.length() < 8 || claveDemo.length() > 128) {
            throw new IllegalStateException("Las cuentas de demostración requieren un servidor local y una clave de 8 a 128 caracteres.");
        }
        crearDemo("admin@tiotec.cl", "Admin Demo", Rol.ADMINISTRADOR);
        crearDemo("usuario@tiotec.cl", "Usuario Demo", Rol.USUARIO);
        crearDemo("supervisor@tiotec.cl", "Supervisor Demo", Rol.SUPERVISOR);
        crearDemo("editor@tiotec.cl", "Editor Demo", Rol.EDITOR);
    }

    private void crearDemo(String correo, String nombre, Rol rol) {
        if (cuentasPorCorreo(correo, false).isEmpty()) {
            crear(correo, nombre, claveDemo, rol, null);
        }
    }

    @Transactional
    public Sesion registrar(String correo, String nombre, String clave) {
        validarClave(clave);
        String codigo = Credenciales.secreto();
        Perfil perfil = crear(correoValido(correo), texto(nombre, 2, 80), clave, Rol.USUARIO, codigo);
        return nuevaSesion(perfil, codigo);
    }

    @Transactional
    public Sesion iniciar(String correo, String clave) {
        String normalizado = correoValido(correo);
        boolean correoDemo = List.of("admin@tiotec.cl", "usuario@tiotec.cl",
                "supervisor@tiotec.cl", "editor@tiotec.cl").contains(normalizado);
        if (!servidorLocal || !correoDemo || clave == null || clave.length() < 8) validarClave(clave);
        if (clave.length() > 128) validarClave(clave);
        List<Cuenta> cuentas = cuentasPorCorreo(normalizado, true);
        if (cuentas.isEmpty() || !Credenciales.coincide(clave, cuentas.get(0).clave())) {
            throw error(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos.");
        }
        return nuevaSesion(cuentas.get(0).perfil(), null);
    }

    // El código de respaldo se reemplaza en la misma operación y se cierran las sesiones previas.
    @Transactional
    public Sesion recuperar(String correo, String codigo, String nuevaClave) {
        validarClave(nuevaClave);
        String huella = huellaValida(codigo);
        List<Cuenta> cuentas = cuentasPorCorreo(correoValido(correo), true);
        if (cuentas.isEmpty()) throw error(HttpStatus.UNAUTHORIZED, "Correo o código incorrectos.");
        Perfil perfil = cuentas.get(0).perfil();
        String siguiente = Credenciales.secreto();
        int modificadas = jdbc.update("""
                UPDATE tiotec_cuenta SET clave = ?, recuperacion = ?
                WHERE id = ? AND recuperacion = ?
                """, Credenciales.clave(nuevaClave), Credenciales.huella(siguiente), perfil.id(), huella);
        if (modificadas == 0) throw error(HttpStatus.UNAUTHORIZED, "Correo o código incorrectos.");
        jdbc.update("DELETE FROM tiotec_sesion WHERE cuenta_id = ?", perfil.id());
        return nuevaSesion(perfil, siguiente);
    }

    @Transactional
    public String renovarCodigo(String autorizacion) {
        Perfil perfil = autenticar(autorizacion);
        String codigo = Credenciales.secreto();
        jdbc.update("UPDATE tiotec_cuenta SET recuperacion = ? WHERE id = ?",
                Credenciales.huella(codigo), perfil.id());
        return codigo;
    }

    public void salir(String autorizacion) {
        jdbc.update("DELETE FROM tiotec_sesion WHERE huella = ?", huellaSesion(autorizacion));
    }

    public Perfil autenticar(String autorizacion) {
        List<Perfil> perfiles = jdbc.query("""
                SELECT c.id, c.correo, c.nombre, c.rol
                FROM tiotec_sesion s JOIN tiotec_cuenta c ON c.id = s.cuenta_id
                WHERE s.huella = ? AND s.vence > ?
                """, (fila, indice) -> new Perfil(fila.getString("id"), fila.getString("correo"),
                fila.getString("nombre"), Rol.valueOf(fila.getString("rol"))),
                huellaSesion(autorizacion), System.currentTimeMillis());
        if (perfiles.isEmpty()) throw error(HttpStatus.UNAUTHORIZED, "Inicia sesión para continuar.");
        return perfiles.get(0);
    }

    public Perfil editarPerfil(String autorizacion, String nombre) {
        Perfil perfil = autenticar(autorizacion);
        String nuevoNombre = texto(nombre, 2, 80);
        jdbc.update("UPDATE tiotec_cuenta SET nombre = ? WHERE id = ?", nuevoNombre, perfil.id());
        return new Perfil(perfil.id(), perfil.correo(), nuevoNombre, perfil.rol());
    }

    public Resumen resumen(String autorizacion) {
        exigir(autorizacion, Rol.SUPERVISOR);
        return new Resumen(jdbc.queryForObject("SELECT COUNT(*) FROM tiotec_cuenta", Long.class),
                jdbc.queryForObject("SELECT COUNT(*) FROM evaluation", Long.class));
    }

    public Aviso aviso(String autorizacion) {
        autenticar(autorizacion);
        return new Aviso(jdbc.queryForObject("SELECT texto FROM tiotec_aviso WHERE id = 1", String.class));
    }

    public Aviso publicar(String autorizacion, String mensaje) {
        exigir(autorizacion, Rol.EDITOR);
        String nuevo = texto(mensaje, 0, 300);
        jdbc.update("UPDATE tiotec_aviso SET texto = ? WHERE id = 1", nuevo);
        return new Aviso(nuevo);
    }

    public List<Perfil> listar(String autorizacion) {
        exigir(autorizacion, Rol.ADMINISTRADOR);
        return jdbc.query("SELECT id, correo, nombre, rol FROM tiotec_cuenta ORDER BY correo",
                (fila, indice) -> new Perfil(fila.getString("id"), fila.getString("correo"),
                fila.getString("nombre"), Rol.valueOf(fila.getString("rol"))));
    }

    public void asignarRol(String autorizacion, String id, Rol rol) {
        exigir(autorizacion, Rol.ADMINISTRADOR);
        if (rol == null) throw error(HttpStatus.BAD_REQUEST, "Selecciona un rol.");
        // El administrador inicial permanece disponible para recuperar el acceso de gestión.
        if (jdbc.update("UPDATE tiotec_cuenta SET rol = ? WHERE id = ? AND rol <> 'ADMINISTRADOR'",
                rol.name(), id) == 0) {
            throw error(HttpStatus.BAD_REQUEST, "La cuenta no existe o ya es administradora.");
        }
    }

    private void exigir(String autorizacion, Rol rol) {
        Rol actual = autenticar(autorizacion).rol();
        if (actual != rol && actual != Rol.ADMINISTRADOR) {
            throw error(HttpStatus.FORBIDDEN, "Tu rol no permite esta acción.");
        }
    }

    private Perfil crear(String correo, String nombre, String clave, Rol rol, String codigo) {
        Perfil perfil = new Perfil(UUID.randomUUID().toString(), correo, nombre, rol);
        try {
            jdbc.update("""
                    INSERT INTO tiotec_cuenta (id, correo, nombre, rol, clave, recuperacion)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, perfil.id(), correo, nombre, rol.name(), Credenciales.clave(clave),
                    codigo == null ? null : Credenciales.huella(codigo));
        } catch (DuplicateKeyException duplicado) {
            throw error(HttpStatus.CONFLICT, "Ese correo ya está registrado.");
        }
        return perfil;
    }

    private Sesion nuevaSesion(Perfil perfil, String codigo) {
        String token = Credenciales.secreto();
        long ahora = System.currentTimeMillis();
        jdbc.update("DELETE FROM tiotec_sesion WHERE cuenta_id = ? AND vence <= ?", perfil.id(), ahora);
        jdbc.update("INSERT INTO tiotec_sesion (huella, cuenta_id, vence) VALUES (?, ?, ?)",
                Credenciales.huella(token), perfil.id(), ahora + Duration.ofHours(8).toMillis());
        return new Sesion(token, perfil, codigo);
    }

    private List<Cuenta> cuentasPorCorreo(String correo, boolean bloquear) {
        return jdbc.query("SELECT id, correo, nombre, rol, clave FROM tiotec_cuenta WHERE correo = ?"
                        + (bloquear ? " FOR UPDATE" : ""),
                (fila, indice) -> new Cuenta(new Perfil(fila.getString("id"), fila.getString("correo"),
                        fila.getString("nombre"), Rol.valueOf(fila.getString("rol"))), fila.getString("clave")),
                correo);
    }

    private static String huellaSesion(String autorizacion) {
        if (autorizacion == null || !autorizacion.startsWith("Bearer ")) {
            throw error(HttpStatus.UNAUTHORIZED, "Inicia sesión para continuar.");
        }
        return huellaValida(autorizacion.substring(7));
    }

    private static String huellaValida(String secreto) {
        if (secreto == null || !secreto.matches("[A-Za-z0-9_-]{43}")) {
            throw error(HttpStatus.UNAUTHORIZED, "El código o la sesión no son válidos.");
        }
        return Credenciales.huella(secreto);
    }

    private static String correoValido(String correo) {
        String normalizado = texto(correo, 3, 254).toLowerCase(Locale.ROOT);
        if (!normalizado.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw error(HttpStatus.BAD_REQUEST, "Ingresa un correo válido.");
        }
        return normalizado;
    }

    private static void validarClave(String clave) {
        if (clave == null || clave.length() < 12 || clave.length() > 128) {
            throw error(HttpStatus.BAD_REQUEST, "La contraseña debe tener entre 12 y 128 caracteres.");
        }
    }

    private static String texto(String valor, int minimo, int maximo) {
        if (valor == null || valor.strip().length() < minimo || valor.strip().length() > maximo) {
            throw error(HttpStatus.BAD_REQUEST, "Revisa los campos y su longitud.");
        }
        return valor.strip();
    }

    private static ResponseStatusException error(HttpStatus estado, String mensaje) {
        return new ResponseStatusException(estado, mensaje);
    }
}
