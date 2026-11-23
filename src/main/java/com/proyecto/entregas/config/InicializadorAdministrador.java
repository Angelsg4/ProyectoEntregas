package com.proyecto.entregas.config;

import com.proyecto.entregas.models.Usuario;
import com.proyecto.entregas.enums.Rol;
import com.proyecto.entregas.repositories.RepositorioUsuario;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class InicializadorAdministrador {

    @Bean
    @ConditionalOnProperty(
        name = "app.admin.bootstrap.enabled",
        havingValue = "true"
    )
    public ApplicationRunner crearAdministradorInicial(
            RepositorioUsuario repositorioUsuario,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.email}") String correo,
            @Value("${app.admin.password}") String contrasena) {

        return args -> {

            // Comprobar si ya existe el usuario
            if (repositorioUsuario.existsByCorreo(correo)) {
                System.out.println(
                    "Ya existe una cuenta con el correo indicado."
                );
                return;
            }

            // Crear el administrador inicial
            Usuario administrador = new Usuario();

            administrador.setNombre("Administrador");
            administrador.setCorreo(correo);
            administrador.setContrasena(
                passwordEncoder.encode(contrasena)
            );
            administrador.setRol(Rol.ADMINISTRADOR);

            repositorioUsuario.save(administrador);

            System.out.println(
                "Administrador inicial creado correctamente."
            );
        };
    }
}