package com.proyecto.entregas.services;

import com.proyecto.entregas.dtos.ActualizarEstadoPedidoDTO;
import com.proyecto.entregas.dtos.CrearPedidoDTO;
import com.proyecto.entregas.dtos.DireccionDTO;
import com.proyecto.entregas.dtos.PedidoResponseDTO;
import com.proyecto.entregas.dtos.RepartidorDTO;
import com.proyecto.entregas.enums.EstadoPedido;
import com.proyecto.entregas.excepciones.RecursoNoEncontradoExcepcion;
import com.proyecto.entregas.models.Pedido;
import com.proyecto.entregas.models.Repartidor;
import com.proyecto.entregas.repositories.RepositorioPedido;
import com.proyecto.entregas.repositories.RepositorioRepartidor;
import com.proyecto.entregas.repositories.RepositorioUsuario;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class PedidoService {

    private final RepositorioPedido pedidoRepository;
    private final RepositorioRepartidor repartidorRepository;
    private final DireccionService direccionService;
    private final RepositorioUsuario usuarioRepository;
    private final ApplicationEventPublisher eventos;

    public PedidoService(
            RepositorioPedido pedidoRepository,
            RepositorioRepartidor repartidorRepository,
            DireccionService direccionService,
            RepositorioUsuario usuarioRepository,
            ApplicationEventPublisher eventos) {
        this.pedidoRepository = pedidoRepository;
        this.repartidorRepository = repartidorRepository;
        this.direccionService = direccionService;
        this.usuarioRepository = usuarioRepository;
        this.eventos = eventos;
    }

    public List<PedidoResponseDTO> obtenerTodos() {
        return pedidoRepository.findAll().stream()
                .map(this::convertirAResponseDTO)
                .toList();
    }

    public PedidoResponseDTO obtenerPorId(Long id) {
        return convertirAResponseDTO(buscarPedido(id));
    }

    public PedidoResponseDTO crear(CrearPedidoDTO dto, Authentication autenticacion) {
        Pedido pedido = new Pedido();
        pedido.setDescripcion(dto.getDescripcion());
        pedido.setEstado(EstadoPedido.PENDIENTE);

        if (tieneRol(autenticacion, "ROLE_CLIENTE")) {
            pedido.setCliente(usuarioRepository.findByCorreo(autenticacion.getName())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED,
                            "La cuenta autenticada no existe")));
        }

        if (dto.getDestino() != null) {
            pedido.setDestino(direccionService.convertirAEntidad(dto.getDestino()));
        }

        if (dto.getRepartidorId() != null) {
            buscarRepartidor(dto.getRepartidorId());
        }

        return convertirAResponseDTO(pedidoRepository.save(pedido));
    }

    @Transactional
    public PedidoResponseDTO actualizarEstado(
            Long id,
            ActualizarEstadoPedidoDTO dto,
            Authentication autenticacion) {
        boolean esAdministrador = tieneRol(autenticacion, "ROLE_ADMINISTRADOR");
        boolean esRepartidor = tieneRol(autenticacion, "ROLE_REPARTIDOR");

        if (!esAdministrador && (!esRepartidor || dto.getRepartidorId() != null)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permiso para realizar este cambio en el pedido");
        }

        Pedido pedido = buscarPedido(id);

        if (!esAdministrador) {
            Repartidor asignado = pedido.getRepartidor();

            if (asignado == null
                    || asignado.getUsuario() == null
                    || !asignado.getUsuario().getCorreo().equals(autenticacion.getName())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "El pedido no está asignado a tu cuenta");
            }
        }

        boolean pasaAEntregado = dto.getNuevoEstado() == EstadoPedido.ENTREGADO
                && pedido.getEstado() != EstadoPedido.ENTREGADO;

        if (pasaAEntregado && (pedido.getArchivoEvidencia() == null
                || pedido.getArchivoEvidencia().isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Debes subir una foto de evidencia antes de marcar el pedido como entregado");
        }

        if (dto.getRepartidorId() != null) {
            pedido.setRepartidor(buscarRepartidor(dto.getRepartidorId()));
        }

        EstadoPedido nuevoEstado = dto.getNuevoEstado();

        if (nuevoEstado == null && pedido.getEstado() == EstadoPedido.PENDIENTE
                && pedido.getRepartidor() != null) {
            nuevoEstado = EstadoPedido.ASIGNADO;
        }

        if (nuevoEstado == EstadoPedido.ASIGNADO && pedido.getRepartidor() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Selecciona un repartidor para asignar el pedido");
        }

        if (nuevoEstado != null) {
            pedido.setEstado(nuevoEstado);
        }

        Pedido guardado = pedidoRepository.save(pedido);

        if (pasaAEntregado && guardado.getCliente() != null) {
            eventos.publishEvent(new PedidoEntregado(
                    guardado.getId(), guardado.getCliente().getCorreo()));
        }

        return convertirAResponseDTO(guardado);
    }

    public void guardarEvidencia(Long id, MultipartFile foto, Authentication autenticacion) {
        if (!tieneRol(autenticacion, "ROLE_REPARTIDOR")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Solo un repartidor puede subir evidencia");
        }

        Pedido pedido = buscarPedido(id);
        Repartidor asignado = pedido.getRepartidor();

        if (asignado == null
                || asignado.getUsuario() == null
                || !asignado.getUsuario().getCorreo().equals(autenticacion.getName())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "El pedido no está asignado a tu cuenta");
        }

        if (pedido.getEstado() != EstadoPedido.RECOGIDO) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "El pedido debe estar en estado RECOGIDO");
        }

        if (pedido.getArchivoEvidencia() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "El pedido ya tiene una evidencia");
        }

        if (foto.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Selecciona una foto");
        }

        Path carpeta = Path.of("uploads", "evidencias");
        Path destino = null;

        try (InputStream entrada = foto.getInputStream()) {
            byte[] cabecera = entrada.readNBytes(8);
            String extension;

            if (cabecera.length >= 3
                    && (cabecera[0] & 0xFF) == 0xFF
                    && (cabecera[1] & 0xFF) == 0xD8
                    && (cabecera[2] & 0xFF) == 0xFF) {
                extension = ".jpg";
            } else if (Arrays.equals(cabecera, new byte[] {
                    (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
            })) {
                extension = ".png";
            } else {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "La foto debe ser JPEG o PNG");
            }

            String nombre = "pedido-" + id + "-" + UUID.randomUUID() + extension;
            Files.createDirectories(carpeta);
            destino = carpeta.resolve(nombre);

            try (var salida = Files.newOutputStream(destino, StandardOpenOption.CREATE_NEW)) {
                salida.write(cabecera);
                entrada.transferTo(salida);
            }

            pedido.setArchivoEvidencia(nombre);
            pedidoRepository.save(pedido);
        } catch (IOException | RuntimeException error) {
            if (destino != null) {
                try {
                    Files.deleteIfExists(destino);
                } catch (IOException errorLimpieza) {
                    error.addSuppressed(errorLimpieza);
                }
            }

            if (error instanceof RuntimeException errorAplicacion) {
                throw errorAplicacion;
            }

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar la foto", error);
        }
    }

    public void eliminar(Long id) {
        pedidoRepository.delete(buscarPedido(id));
    }

    private Pedido buscarPedido(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoExcepcion(
                        "Pedido no encontrado con ID: " + id));
    }

    private Repartidor buscarRepartidor(Long id) {
        return repartidorRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoExcepcion(
                        "Repartidor no encontrado con ID: " + id));
    }

    private boolean tieneRol(Authentication autenticacion, String rol) {
        return autenticacion != null
                && autenticacion.isAuthenticated()
                && autenticacion.getAuthorities().stream()
                        .anyMatch(autoridad -> rol.equals(autoridad.getAuthority()));
    }

    private PedidoResponseDTO convertirAResponseDTO(Pedido pedido) {
        DireccionDTO direccionDTO = null;

        if (pedido.getDestino() != null) {
            direccionDTO = direccionService.convertirADTO(pedido.getDestino());
        }

        RepartidorDTO repartidorDTO = null;
        Repartidor repartidor = pedido.getRepartidor();

        if (repartidor != null) {
            repartidorDTO = new RepartidorDTO(
                    repartidor.getId(),
                    repartidor.getNombre(),
                    repartidor.getTelefono(),
                    repartidor.getVehiculo());
        }

        return new PedidoResponseDTO(
                pedido.getId(),
                pedido.getDescripcion(),
                pedido.getEstado(),
                direccionDTO,
                repartidorDTO);
    }
}