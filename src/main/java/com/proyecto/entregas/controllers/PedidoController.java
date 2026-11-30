package com.proyecto.entregas.controllers;

import com.proyecto.entregas.dtos.ActualizarEstadoPedidoDTO;
import com.proyecto.entregas.dtos.CrearPedidoDTO;
import com.proyecto.entregas.dtos.PedidoResponseDTO;
import com.proyecto.entregas.services.PedidoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    @Autowired
    private PedidoService pedidoService;

    @GetMapping
    public ResponseEntity<List<PedidoResponseDTO>> obtenerTodos() {
        return ResponseEntity.ok(pedidoService.obtenerTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PedidoResponseDTO> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.obtenerPorId(id));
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
}