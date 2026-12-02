package com.proyecto.entregas.repositories;

import com.proyecto.entregas.models.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RepositorioPedido extends JpaRepository<Pedido, Long> {

    List<Pedido> findAllByCliente_Correo(String correo);

    Optional<Pedido> findByIdAndCliente_Correo(Long id, String correo);

    List<Pedido> findAllByRepartidor_Usuario_Correo(String correo);

    Optional<Pedido> findByIdAndRepartidor_Usuario_Correo(Long id, String correo);
}