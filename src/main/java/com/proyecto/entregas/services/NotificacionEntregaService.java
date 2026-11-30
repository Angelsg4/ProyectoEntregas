package com.proyecto.entregas.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class NotificacionEntregaService {

    private static final Logger log =
            LoggerFactory.getLogger(NotificacionEntregaService.class);

    private final JavaMailSender mailSender;
    private final String remitente;

    public NotificacionEntregaService(
            JavaMailSender mailSender,
            @Value("${spring.mail.username:}") String remitente) {
        this.mailSender = mailSender;
        this.remitente = remitente;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void notificarEntrega(PedidoEntregado evento) {
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(evento.correoCliente());
        mensaje.setSubject("Entregas360 | Pedido #" + evento.pedidoId() + " entregado");
        mensaje.setText("Hola,\n\nTu pedido #" + evento.pedidoId()
                + " fue entregado.\n\nGracias por usar Entregas360.");

        try {
            mailSender.send(mensaje);
        } catch (MailException error) {
            log.error("No se pudo enviar el aviso del pedido {}", evento.pedidoId(), error);
        }
    }
}