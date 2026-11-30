package com.proyecto.entregas.services;

import com.lowagie.text.Document;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.proyecto.entregas.dtos.PedidoResponseDTO;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.List;

@Service
public class ReportePedidosService {

    private final PedidoService pedidoService;

    public ReportePedidosService(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    public byte[] generarPdf() {
        List<PedidoResponseDTO> pedidos = pedidoService.obtenerTodos();

        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4);

        try {
            PdfWriter.getInstance(documento, salida);
            documento.open();

            documento.add(new Paragraph("Hanami Entregas | Reporte de pedidos"));
            documento.add(new Paragraph("Total de pedidos: " + pedidos.size()));

            if (pedidos.isEmpty()) {
                documento.add(new Paragraph("No hay pedidos registrados."));
            } else {
                documento.add(crearTabla(pedidos));
            }
        } finally {
            documento.close();
        }

        return salida.toByteArray();
    }

    private PdfPTable crearTabla(List<PedidoResponseDTO> pedidos) {
        PdfPTable tabla = new PdfPTable(new float[] {1, 3.4f, 1.8f, 2.1f, 2.2f});
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(12);

        tabla.addCell("ID");
        tabla.addCell("Descripción");
        tabla.addCell("Estado");
        tabla.addCell("Ciudad destino");
        tabla.addCell("Repartidor");
        tabla.setHeaderRows(1);

        for (PedidoResponseDTO pedido : pedidos) {
            String estado = pedido.getEstado() == null
                    ? "Sin estado" : pedido.getEstado().name();
            String ciudad = pedido.getDestino() == null
                    ? "Sin destino" : pedido.getDestino().getCiudad();
            String repartidor = pedido.getRepartidor() == null
                    ? "Sin asignar" : pedido.getRepartidor().getNombre();

            tabla.addCell(pedido.getId().toString());
            tabla.addCell(pedido.getDescripcion());
            tabla.addCell(estado);
            tabla.addCell(ciudad);
            tabla.addCell(repartidor);
        }

        return tabla;
    }
}