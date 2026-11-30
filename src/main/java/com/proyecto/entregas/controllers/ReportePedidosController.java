package com.proyecto.entregas.controllers;

import com.proyecto.entregas.services.ReportePedidosService;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportePedidosController {

    private final ReportePedidosService reportePedidosService;

    public ReportePedidosController(ReportePedidosService reportePedidosService) {
        this.reportePedidosService = reportePedidosService;
    }

    @GetMapping(value = "/api/pedidos/reporte/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> descargar() {
        byte[] pdf = reportePedidosService.generarPdf();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("reporte-pedidos.pdf")
                        .build()
                        .toString())
                .body(pdf);
    }
}