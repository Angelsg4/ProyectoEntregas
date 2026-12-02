package com.proyecto.entregas.controllers;

import com.proyecto.entregas.repositories.RepositorioPedido;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

@RestController
public class EvidenciaPedidosController {

    private final RepositorioPedido pedidoRepository;

    public EvidenciaPedidosController(RepositorioPedido pedidoRepository) {
        this.pedidoRepository = pedidoRepository;
    }

    @GetMapping("/api/pedidos/{id}/evidencia")
    public ResponseEntity<Resource> verEvidencia(
            @PathVariable Long id, Authentication autenticacion) {
        boolean esAdministrador = autenticacion != null
                && autenticacion.isAuthenticated()
                && autenticacion.getAuthorities().stream().anyMatch(
                        autoridad -> "ROLE_ADMINISTRADOR".equals(autoridad.getAuthority()));

        if (!esAdministrador) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Solo un administrador puede consultar la evidencia");
        }

        var pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Pedido no encontrado"));

        String archivo = pedido.getArchivoEvidencia();
        if (archivo == null || archivo.isBlank()) {
            throw evidenciaNoEncontrada();
        }

        MediaType tipo;
        if (archivo.endsWith(".jpg") || archivo.endsWith(".jpeg")) {
            tipo = MediaType.IMAGE_JPEG;
        } else if (archivo.endsWith(".png")) {
            tipo = MediaType.IMAGE_PNG;
        } else {
            throw evidenciaNoEncontrada();
        }

        try {
            Path carpeta = Path.of("uploads", "evidencias").toRealPath();
            Path ruta = carpeta.resolve(archivo).normalize();

            if (!carpeta.equals(ruta.getParent())) {
                throw evidenciaNoEncontrada();
            }

            Path foto = ruta.toRealPath();
            if (!carpeta.equals(foto.getParent()) || !Files.isRegularFile(foto)) {
                throw evidenciaNoEncontrada();
            }

            Resource recurso = new FileSystemResource(foto);
            return ResponseEntity.ok()
                    .contentType(tipo)
                    .cacheControl(CacheControl.noStore())
                    .body(recurso);
        } catch (NoSuchFileException error) {
            throw evidenciaNoEncontrada();
        } catch (IOException error) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer la evidencia", error);
        }
    }

    private ResponseStatusException evidenciaNoEncontrada() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND, "La foto de evidencia no está disponible");
    }
}