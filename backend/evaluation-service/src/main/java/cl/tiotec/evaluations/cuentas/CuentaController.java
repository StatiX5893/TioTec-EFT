package cl.tiotec.evaluations.cuentas;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/cuentas")
class CuentaController {
    record Registro(String correo, String nombre, String clave) { }
    record Acceso(String correo, String clave) { }
    record Recuperacion(String correo, String codigo, String clave) { }
    record Nombre(String nombre) { }
    record RolNuevo(ServicioCuentas.Rol rol) { }

    private final ServicioCuentas servicio;

    CuentaController(ServicioCuentas servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/estado")
    Map<String, String> estado() {
        return Map.of("estado", "disponible");
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    ServicioCuentas.Sesion registrar(@RequestBody Registro datos) {
        return servicio.registrar(datos.correo(), datos.nombre(), datos.clave());
    }

    @PostMapping("/sesiones")
    ServicioCuentas.Sesion iniciar(@RequestBody Acceso datos) {
        return servicio.iniciar(datos.correo(), datos.clave());
    }

    @PostMapping("/recuperacion")
    ServicioCuentas.Sesion recuperar(@RequestBody Recuperacion datos) {
        return servicio.recuperar(datos.correo(), datos.codigo(), datos.clave());
    }

    @PutMapping("/mi-perfil/codigo-recuperacion")
    Map<String, String> nuevoCodigo(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        return Map.of("codigo", servicio.renovarCodigo(token));
    }

    @DeleteMapping("/sesiones/actual")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void salir(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        servicio.salir(token);
    }

    @PutMapping("/mi-perfil")
    ServicioCuentas.Perfil editar(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
                                  @RequestBody Nombre datos) {
        return servicio.editarPerfil(token, datos.nombre());
    }

    @GetMapping("/resumen")
    ServicioCuentas.Resumen resumen(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        return servicio.resumen(token);
    }

    @GetMapping("/aviso")
    ServicioCuentas.Aviso aviso(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        return servicio.aviso(token);
    }

    @PutMapping("/aviso")
    ServicioCuentas.Aviso publicar(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
                                   @RequestBody ServicioCuentas.Aviso aviso) {
        return servicio.publicar(token, aviso.texto());
    }

    @GetMapping
    List<ServicioCuentas.Perfil> cuentas(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token) {
        return servicio.listar(token);
    }

    @PutMapping("/{id}/rol")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void rol(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
             @PathVariable String id, @RequestBody RolNuevo rol) {
        servicio.asignarRol(token, id, rol.rol());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> error(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("mensaje", e.getReason()));
    }
}
