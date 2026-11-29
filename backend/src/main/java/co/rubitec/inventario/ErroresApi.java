package co.rubitec.inventario;

import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestControllerAdvice
public class ErroresApi {
    private ResponseEntity<Map<String, Object>> respuesta(int estado, String mensaje, Object errores) {
        return ResponseEntity.status(estado).body(Map.of("estado", estado, "mensaje", mensaje, "errores", errores));
    }
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> negocio(ResponseStatusException e) { return respuesta(e.getStatusCode().value(), Objects.toString(e.getReason(), "Operación no válida."), List.of()); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> validacion(MethodArgumentNotValidException e) {
        var campos = e.getBindingResult().getFieldErrors().stream().map(f -> Map.of("campo", f.getField(), "detalle", Objects.toString(f.getDefaultMessage(), "No válido"))).toList();
        return respuesta(400, "Revisa los campos del formulario.", campos);
    }
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<?> json(HttpMessageNotReadableException e) { return respuesta(400, "JSON no válido, campo desconocido o valor fuera de las opciones permitidas.", List.of()); }
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<?> permisos(AccessDeniedException e) { return respuesta(403, "Tu perfil no tiene permiso para esta operación.", List.of()); }
    @ExceptionHandler({DataIntegrityViolationException.class, OptimisticLockingFailureException.class, PessimisticLockingFailureException.class})
    ResponseEntity<?> integridad(RuntimeException e) { return respuesta(409, "El registro ya existe o cambió durante la operación. Actualiza la pantalla y vuelve a intentar.", List.of()); }
}
