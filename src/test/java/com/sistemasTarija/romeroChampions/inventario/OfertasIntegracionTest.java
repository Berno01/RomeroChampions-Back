package com.sistemasTarija.romeroChampions.inventario;

import com.sistemasTarija.romeroChampions.inventario.application.dto.oferta.AplicarOfertaRequest;
import com.sistemasTarija.romeroChampions.inventario.application.dto.oferta.OfertaActivaDTO;
import com.sistemasTarija.romeroChampions.inventario.application.dto.oferta.ResultadoOfertaDTO;
import com.sistemasTarija.romeroChampions.inventario.application.port.in.GestionarOfertaUseCase;
import com.sistemasTarija.romeroChampions.inventario.application.port.in.ConsultarInventarioUseCase;
import com.sistemasTarija.romeroChampions.venta.application.port.in.FindCatalogoUseCase;
import com.sistemasTarija.romeroChampions.venta.application.service.InventarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ofertas;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
/**
 * Flujo de ofertas sobre H2 (modo MySQL): aplicar/quitar, POS, matriz de inventario y la
 * regla "hasta agotar stock" (stock global en 0 desactiva la oferta; volver a tener stock no la reactiva).
 */
@ActiveProfiles("test")
class OfertasIntegracionTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired GestionarOfertaUseCase ofertas;
    @Autowired InventarioService inventarioVenta;
    @Autowired FindCatalogoUseCase catalogoPos;
    @Autowired ConsultarInventarioUseCase inventario;

    Double po(int idVariante) {
        return jdbc.queryForObject("SELECT precio_oferta FROM variante WHERE id_variante=?", Double.class, idVariante);
    }

    @Test
    void ofertaHastaAgotarStock_catalogoPosEInventario() {
        jdbc.update("INSERT INTO usuario(id_usuario,username,password,rol,id_sucursal,nombre_completo) VALUES (1,'adm','x','ADMIN',null,'A'),(2,'ven','x','VENDEDOR',1,'V')");
        jdbc.update("INSERT INTO sucursal(id_sucursal,nombre_sucursal,estado_sucursal) VALUES (1,'Central',true),(2,'Cbba',true)");
        jdbc.update("INSERT INTO marca(id_marca,nombre_marca,estado) VALUES (1,'M',true)");
        jdbc.update("INSERT INTO categoria(id_categoria,nombre_categoria,estado) VALUES (1,'Ropa',true)");
        jdbc.update("INSERT INTO estilo(id_estilo,nombre_estilo,estado) VALUES (1,'Slim',true)");
        jdbc.update("INSERT INTO color(id_color,nombre_color,codigo_hex_color,estado) VALUES (1,'Negro','#000',true)");
        jdbc.update("INSERT INTO talla(id_talla,nombre_talla,estado) VALUES (1,'S',true),(2,'M',true)");
        jdbc.update("INSERT INTO modelo(id_modelo,nombre_modelo,precio,costo_actual,id_marca,id_categoria,id_estilo,estado) VALUES (1,'Polera',200,80,1,1,1,true)");
        jdbc.update("INSERT INTO modelo_color(id_modelo_color,codigo,foto_url,precio,costo_actual,id_modelo,id_color) VALUES (1,'P-N',null,null,null,1,1)");
        jdbc.update("INSERT INTO variante(id_variante,id_modelo_color,id_talla) VALUES (10,1,1),(11,1,2)");
        // S: 1 en Central + 1 en Cbba ; M: 0 en todas
        jdbc.update("INSERT INTO inventario(id_inventario,id_variante,id_sucursal,stock_inventario,estado_inventario) VALUES (1,10,1,1,true),(2,10,2,1,true),(3,11,1,0,true)");

        // Vendedor no puede
        assertThrows(RuntimeException.class, () -> ofertas.listar(2));

        AplicarOfertaRequest req = new AplicarOfertaRequest();
        req.setIdVariantes(List.of(10, 11, 999));
        req.setTipo("PORCENTAJE");
        req.setValor(25.0);
        ResultadoOfertaDTO r = ofertas.aplicar(req, 1);
        assertEquals(1, r.getAplicadas());
        assertEquals(2, r.getOmitidas().size()); // 11 sin stock, 999 no existe
        assertEquals(150.0, po(10));
        assertNull(po(11));

        // Precio fijo >= base se rechaza
        req.setIdVariantes(List.of(10)); req.setTipo("PRECIO"); req.setValor(200.0);
        assertEquals(0, ofertas.aplicar(req, 1).getAplicadas());
        assertEquals(150.0, po(10));

        List<OfertaActivaDTO> lista = ofertas.listar(1);
        assertEquals(1, lista.size());
        assertEquals(25, lista.get(0).getPorcentaje());
        assertEquals(2, lista.get(0).getStockGlobal());
        assertTrue(lista.get(0).getVigente());
        assertEquals("Negro", lista.get(0).getNombreColor());

        // POS: detalle trae precio oferta en la talla; listado marca enOferta
        var det = catalogoPos.getDetalleModelo(1, 1);
        var tallaS = det.getColores().get(0).getTallas().stream().filter(t -> t.getIdVariante() == 10).findFirst().orElseThrow();
        assertEquals(150.0, tallaS.getPrecioOferta());
        assertTrue(catalogoPos.getListadoGeneral(1).get(0).getEnOferta());

        // Matriz de inventario trae precios
        var cel = inventario.obtenerDetalleModelo(1).getSucursales().get(0).getMatrizColorTalla().get("Negro").get("S");
        assertEquals(150.0, cel.getPrecioOferta());
        assertEquals(200.0, cel.getPrecioBase());
        assertEquals(80.0, cel.getCosto());

        // Baja stock en Central a 0: queda 1 en Cbba -> oferta sigue
        inventarioVenta.revertirIngreso(10, 1, 1);
        assertEquals(150.0, po(10));
        // Baja el ultimo en Cbba -> agotado -> oferta se desactiva
        inventarioVenta.revertirIngreso(10, 2, 1);
        assertNull(po(10));
        // Vuelve stock (devolucion / drop) -> NO se reactiva
        inventarioVenta.registrarIngreso(10, 1, 3);
        assertNull(po(10));

        // Quitar
        req.setIdVariantes(List.of(10)); req.setTipo("PRECIO"); req.setValor(120.0);
        assertEquals(1, ofertas.aplicar(req, 1).getAplicadas());
        assertEquals(1, ofertas.quitar(List.of(10), 1));
        assertNull(po(10));
    }
}
