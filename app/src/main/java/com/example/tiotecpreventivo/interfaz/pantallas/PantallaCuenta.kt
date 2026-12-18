package com.example.tiotecpreventivo.interfaz.pantallas

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.tiotecpreventivo.repositorio.RolCuenta
import com.example.tiotecpreventivo.viewmodel.CuentaViewModel
import com.example.tiotecpreventivo.viewmodel.EstadoCuenta

private enum class AccionCuenta { INICIAR, REGISTRAR, RECUPERAR }

@Composable
fun PantallaCuenta(viewModel: CuentaViewModel, onVolver: (() -> Unit)?) {
    val estado by viewModel.estado.collectAsState()
    val contexto = LocalContext.current
    val necesitaRedLocal = remember(contexto) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN &&
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.ACCESS_LOCAL_NETWORK) !=
            PackageManager.PERMISSION_GRANTED
    }
    var pedirRedLocal by remember { mutableStateOf(necesitaRedLocal) }
    val solicitarRed = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pedirRedLocal = !it
    }

    Scaffold { margenes ->
        Column(
            modifier = Modifier.padding(margenes).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Cuenta TíoTec", style = MaterialTheme.typography.headlineMedium)
            if (pedirRedLocal) {
                OutlinedButton(onClick = { solicitarRed.launch(Manifest.permission.ACCESS_LOCAL_NETWORK) }) {
                    Text("Permitir conexión al servidor local")
                }
            }
            if (estado.ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
            estado.mensaje?.let { Text(it) }

            val codigo = estado.codigo
            when {
                estado.perfil == null -> FormularioCuenta(viewModel, estado.ocupado || pedirRedLocal)
                codigo != null -> {
                    Text("Guarda este código de recuperación en un lugar privado.")
                    SelectionContainer { Text(codigo) }
                    Button(onClick = viewModel::ocultarCodigo) { Text("Ya lo guardé") }
                }
                else -> CuentaActiva(estado, viewModel)
            }
            if (onVolver != null) {
                OutlinedButton(onClick = onVolver) { Text("Volver") }
            }
        }
    }
}

@Composable
private fun FormularioCuenta(viewModel: CuentaViewModel, bloqueado: Boolean) {
    var accion by rememberSaveable { mutableStateOf(AccionCuenta.INICIAR) }
    var correo by rememberSaveable { mutableStateOf("") }
    var nombre by rememberSaveable { mutableStateOf("") }
    var codigo by remember(accion) { mutableStateOf("") }
    var clave by remember(accion) { mutableStateOf("") }

    CampoCuenta(correo, { correo = it }, "Correo")
    if (accion == AccionCuenta.REGISTRAR) CampoCuenta(nombre, { nombre = it }, "Nombre")
    if (accion == AccionCuenta.RECUPERAR) {
        CampoCuenta(codigo, { codigo = it }, "Código de respaldo", secreto = true)
    }
    CampoCuenta(clave, { clave = it },
        if (accion == AccionCuenta.RECUPERAR) "Nueva contraseña" else "Contraseña", secreto = true)
    if (accion != AccionCuenta.INICIAR) Text("Usa una contraseña de al menos 12 caracteres.")
    Button(enabled = !bloqueado && correo.isNotBlank() && clave.isNotEmpty(), onClick = {
        when (accion) {
            AccionCuenta.INICIAR -> viewModel.iniciar(correo, clave)
            AccionCuenta.REGISTRAR -> viewModel.registrar(correo, nombre, clave)
            AccionCuenta.RECUPERAR -> viewModel.recuperar(correo, codigo, clave)
        }
        clave = ""
        codigo = ""
    }) {
        Text(when (accion) {
            AccionCuenta.INICIAR -> "Iniciar sesión"
            AccionCuenta.REGISTRAR -> "Crear cuenta"
            AccionCuenta.RECUPERAR -> "Restablecer contraseña"
        })
    }
    if (accion == AccionCuenta.INICIAR) {
        TextButton(onClick = { accion = AccionCuenta.REGISTRAR }) { Text("Registrarme") }
        TextButton(onClick = { accion = AccionCuenta.RECUPERAR }) { Text("Recuperar contraseña") }
    } else {
        TextButton(onClick = { accion = AccionCuenta.INICIAR }) { Text("Volver a iniciar sesión") }
    }
}

@Composable
private fun CuentaActiva(estado: EstadoCuenta, viewModel: CuentaViewModel) {
    val perfil = estado.perfil ?: return
    var nombre by remember(perfil.nombre) { mutableStateOf(perfil.nombre) }
    var aviso by remember(estado.aviso) { mutableStateOf(estado.aviso.orEmpty()) }
    val disponible = !estado.ocupado
    val administrador = perfil.rol == RolCuenta.ADMINISTRADOR

    Text("${perfil.correo} · ${perfil.rol.etiqueta()}")
    CampoCuenta(nombre, { nombre = it }, "Nombre de perfil")
    Button(enabled = disponible, onClick = { viewModel.editar(nombre) }) { Text("Guardar perfil") }
    OutlinedButton(enabled = disponible && estado.codigo == null, onClick = viewModel::renovarCodigo) {
        Text("Generar nuevo código de recuperación")
    }
    OutlinedButton(enabled = disponible, onClick = viewModel::aviso) { Text("Consultar aviso preventivo") }
    estado.aviso?.let { Text(it.ifBlank { "No hay un aviso publicado." }) }

    if (administrador || perfil.rol == RolCuenta.SUPERVISOR) {
        Button(enabled = disponible, onClick = viewModel::resumen) { Text("Consultar resumen") }
        estado.resumen?.let { Text("Cuentas: ${it.cuentas} · Evaluaciones de demostración: ${it.evaluaciones}") }
    }
    if (administrador || perfil.rol == RolCuenta.EDITOR) {
        CampoCuenta(aviso, { aviso = it }, "Aviso preventivo")
        Button(enabled = disponible, onClick = { viewModel.publicar(aviso) }) { Text("Publicar aviso") }
    }
    if (administrador) {
        OutlinedButton(enabled = disponible, onClick = viewModel::cuentas) { Text("Ver cuentas y roles") }
        estado.cuentas.forEach { cuenta ->
            Text("${cuenta.correo} · ${cuenta.rol.etiqueta()}")
            if (cuenta.rol != RolCuenta.ADMINISTRADOR) {
                RolCuenta.entries.filter { it != cuenta.rol }.forEach { rol ->
                    TextButton(enabled = disponible, onClick = { viewModel.asignar(cuenta.id, rol) }) {
                        Text("Asignar ${rol.etiqueta()}")
                    }
                }
            }
        }
    }
    TextButton(enabled = disponible, onClick = viewModel::salir) { Text("Cerrar sesión") }
}

@Composable
private fun CampoCuenta(valor: String, cambio: (String) -> Unit, etiqueta: String, secreto: Boolean = false) {
    OutlinedTextField(
        value = valor,
        onValueChange = cambio,
        label = { Text(etiqueta) },
        singleLine = true,
        visualTransformation = if (secreto) PasswordVisualTransformation()
            else androidx.compose.ui.text.input.VisualTransformation.None,
        modifier = Modifier.fillMaxWidth()
    )
}

private fun RolCuenta.etiqueta(): String = when (this) {
    RolCuenta.USUARIO -> "Usuario"
    RolCuenta.SUPERVISOR -> "Supervisor"
    RolCuenta.EDITOR -> "Editor"
    RolCuenta.ADMINISTRADOR -> "Administrador"
}
