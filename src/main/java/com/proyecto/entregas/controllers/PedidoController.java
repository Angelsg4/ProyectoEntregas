package com.proyecto.entregas.controllers;

import com.proyecto.entregas.dtos.ActualizarEstadoPedidoDTO;
import com.proyecto.entregas.dtos.CrearPedidoDTO;
import com.proyecto.entregas.dtos.DireccionDTO;
import com.proyecto.entregas.dtos.PedidoResponseDTO;
import com.proyecto.entregas.dtos.RepartidorDTO;
import com.proyecto.entregas.models.Pedido;
import com.proyecto.entregas.models.Repartidor;
import com.proyecto.entregas.repositories.RepositorioPedido;
import com.proyecto.entregas.services.DireccionService;
import com.proyecto.entregas.services.PedidoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;
    private final RepositorioPedido pedidoRepository;
    private final DireccionService direccionService;

    public PedidoController(
            PedidoService pedidoService,
            RepositorioPedido pedidoRepository,
            DireccionService direccionService) {
        this.pedidoService = pedidoService;
        this.pedidoRepository = pedidoRepository;
        this.direccionService = direccionService;
    }

    @GetMapping
    public ResponseEntity<List<PedidoResponseDTO>> obtenerTodos(
            Authentication autenticacion) {
        if (tieneRol(autenticacion, "ROLE_ADMINISTRADOR")) {
            return ResponseEntity.ok(pedidoService.obtenerTodos());
        }

        List<Pedido> pedidos;

        if (tieneRol(autenticacion, "ROLE_CLIENTE")) {
            pedidos = pedidoRepository.findAllByCliente_Correo(autenticacion.getName());
        } else if (tieneRol(autenticacion, "ROLE_REPARTIDOR")) {
            pedidos = pedidoRepository.findAllByRepartidor_Usuario_Correo(
                    autenticacion.getName());
        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Tu cuenta no puede consultar pedidos");
        }

        return ResponseEntity.ok(pedidos.stream()
                .map(this::convertirAPedidoResponse)
                .toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PedidoResponseDTO> obtenerPorId(
            @PathVariable Long id, Authentication autenticacion) {
        if (tieneRol(autenticacion, "ROLE_ADMINISTRADOR")) {
            return ResponseEntity.ok(pedidoService.obtenerPorId(id));
        }

        Optional<Pedido> resultado;

        if (tieneRol(autenticacion, "ROLE_CLIENTE")) {
            resultado = pedidoRepository.findByIdAndCliente_Correo(
                    id, autenticacion.getName());
        } else if (tieneRol(autenticacion, "ROLE_REPARTIDOR")) {
            resultado = pedidoRepository.findByIdAndRepartidor_Usuario_Correo(
                    id, autenticacion.getName());
        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Tu cuenta no puede consultar pedidos");
        }

        Pedido pedido = resultado.orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Pedido no encontrado"));

        return ResponseEntity.ok(convertirAPedidoResponse(pedido));
    }

    @PostMapping
    public ResponseEntity<PedidoResponseDTO> crear(
            @Valid @RequestBody CrearPedidoDTO dto,
            Authentication autenticacion) {
        PedidoResponseDTO pedido = pedidoService.crear(dto, autenticacion);
        return ResponseEntity.status(HttpStatus.CREATED).body(pedido);
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<PedidoResponseDTO> actualizarEstado(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarEstadoPedidoDTO dto,
            Authentication autenticacion) {
        return ResponseEntity.ok(pedidoService.actualizarEstado(id, dto, autenticacion));
    }

    @PostMapping(value = "/{id}/evidencia", consumes = "multipart/form-data")
    public ResponseEntity<Void> subirEvidencia(
            @PathVariable Long id,
            @RequestParam("foto") MultipartFile foto,
            Authentication autenticacion) {
        pedidoService.guardarEvidencia(id, foto, autenticacion);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        pedidoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    private boolean tieneRol(Authentication autenticacion, String rol) {
        return autenticacion != null
                && autenticacion.isAuthenticated()
                && autenticacion.getAuthorities().stream()
                        .anyMatch(autoridad -> rol.equals(autoridad.getAuthority()));
    }

    private PedidoResponseDTO convertirAPedidoResponse(Pedido pedido) {
        DireccionDTO destino = pedido.getDestino() == null
                ? null
                : direccionService.convertirADTO(pedido.getDestino());

        Repartidor repartidor = pedido.getRepartidor();
        RepartidorDTO repartidorDTO = repartidor == null
                ? null
                : new RepartidorDTO(
                        repartidor.getId(),
                        repartidor.getNombre(),
                        repartidor.getTelefono(),
                        repartidor.getVehiculo());

        return new PedidoResponseDTO(
                pedido.getId(),
                pedido.getDescripcion(),
                pedido.getEstado(),
                destino,
                repartidorDTO);
    }
}