package ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.mapper;

import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.AUDITOR_PUBLIC_ID;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.CODIGO_SLOT;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.CENTRO_DESTINO_NOMBRE;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.PATENTE;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.SERVICIO_DESTINO_NOMBRE;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoEnvioReparacion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoEnvioReparacionDTO;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoStock;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoStockDTO;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.auditor;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoAsignacion;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoCompra;
import static ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.TestDataFactory.eventoDesasignacion;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.common.auditoria.AuditorDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.dto.EventoNeumaticoDTO;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoAsignacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoCompra;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoDesasignacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoEnvioReparacion;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoNeumatico;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.EventoStock;
import ar.edu.utn.frsf.pfc.niclemeichtry.gestion_neumaticos.trazabilidad.domain.entity.TipoEventoNeumatico;

class EventoNeumaticoMapperTest {

    private final EventoNeumaticoMapper mapper = new EventoNeumaticoMapperImpl();
    private final Map<UUID, AuditorDTO> auditores = Map.of(AUDITOR_PUBLIC_ID, auditor());

    @Test
    @DisplayName("compra: lleva el proveedor y no los datos de montaje")
    void compra() {
        EventoNeumaticoDTO dto = mapper.toDTO((EventoNeumatico) eventoCompra(), auditores);

        assertThat(dto.tipo()).isEqualTo(TipoEventoNeumatico.COMPRA);
        assertThat(dto.proveedor()).isEqualTo("Neumáticos del Litoral S.A.");
        assertThat(dto.comentario()).isEqualTo("Compra inicial");
        assertThat(dto.unidad()).isNull();
        assertThat(dto.posicion()).isNull();
        assertThat(dto.conductor()).isNull();
        assertThat(dto.registradoPor()).isEqualTo(auditor());
    }

    @Test
    @DisplayName("asignación: lleva unidad, posición y conductor")
    void asignacion() {
        EventoNeumaticoDTO dto = mapper.toDTO((EventoNeumatico) eventoAsignacion(), auditores);

        assertThat(dto.tipo()).isEqualTo(TipoEventoNeumatico.ASIGNACION);
        assertThat(dto.unidad()).isEqualTo(PATENTE);
        assertThat(dto.posicion()).isEqualTo(CODIGO_SLOT);
        assertThat(dto.conductor()).isEqualTo("Juan Pérez");
        assertThat(dto.proveedor()).isNull();
    }

    @Test
    @DisplayName("asignación sin conductor: el conductor queda nulo")
    void asignacionSinConductor() {
        var evento = eventoAsignacion();
        evento.setConductorId(null);
        evento.setNombreConductor(null);

        assertThat(mapper.toDTO(evento, auditores).conductor()).isNull();
    }

    @Test
    @DisplayName("desasignación: lleva unidad y posición, sin conductor")
    void desasignacion() {
        EventoNeumaticoDTO dto = mapper.toDTO((EventoNeumatico) eventoDesasignacion(), auditores);

        assertThat(dto.tipo()).isEqualTo(TipoEventoNeumatico.DESASIGNACION);
        assertThat(dto.unidad()).isEqualTo(PATENTE);
        assertThat(dto.posicion()).isEqualTo(CODIGO_SLOT);
        assertThat(dto.conductor()).isNull();
    }

    @Test
    @DisplayName("ingreso a stock: lleva el centro de almacenamiento y ningún dato de compra ni de montaje")
    void stock() {
        EventoNeumaticoDTO dto = mapper.toDTO((EventoNeumatico) eventoStock(), auditores);

        assertThat(dto).isEqualTo(eventoStockDTO());
        assertThat(dto.centroAlmacenamiento()).isEqualTo(CENTRO_DESTINO_NOMBRE);
    }

    @Test
    @DisplayName("envío a reparación: lleva el servicio, el tipo pedido y el comentario, sin otros datos")
    void envioReparacion() {
        EventoNeumaticoDTO dto = mapper.toDTO((EventoNeumatico) eventoEnvioReparacion(), auditores);

        assertThat(dto).isEqualTo(eventoEnvioReparacionDTO());
        assertThat(dto.servicioReparacion()).isEqualTo(SERVICIO_DESTINO_NOMBRE);
        assertThat(dto.centroAlmacenamiento()).isNull();
    }

    @Test
    @DisplayName("un subtipo sin método propio se mapea con los datos comunes")
    void subtipoSinMapeoPropio() {
        EventoNeumatico generico = new EventoNeumatico() {
            @Override
            public TipoEventoNeumatico getTipo() {
                return TipoEventoNeumatico.OTROS;
            }
        };
        generico.setFecha(eventoCompra().getFecha());
        generico.setUsuario(AUDITOR_PUBLIC_ID.toString());
        generico.setComentario("Algo");

        EventoNeumaticoDTO dto = mapper.toDTO(generico, auditores);

        assertThat(dto.tipo()).isEqualTo(TipoEventoNeumatico.OTROS);
        assertThat(dto.comentario()).isEqualTo("Algo");
        assertThat(dto.proveedor()).isNull();
        assertThat(dto.registradoPor()).isEqualTo(auditor());
    }

    @Test
    @DisplayName("un firmante que ya no se resuelve trae solo el id")
    void firmanteDesconocido() {
        assertThat(mapper.toDTO(eventoCompra(), Map.of()).registradoPor())
                .isEqualTo(AuditorDTO.desconocido(AUDITOR_PUBLIC_ID));
    }

    @Test
    @DisplayName("un usuario guardado que no es un UUID no tiene firmante")
    void usuarioNoUuid() {
        EventoCompra evento = eventoCompra();
        evento.setUsuario("sistema");
        assertThat(mapper.toDTO(evento, auditores).registradoPor()).isNull();
        evento.setUsuario(null);
        assertThat(mapper.toDTO(evento, auditores).registradoPor()).isNull();
    }

    @Test
    @DisplayName("fuente nula: resultado nulo")
    void fuenteNula() {
        assertThat(mapper.toDTO((EventoNeumatico) null, auditores)).isNull();
        assertThat(mapper.toDTO((EventoCompra) null, auditores)).isNull();
        assertThat(mapper.toDTO((EventoAsignacion) null, auditores)).isNull();
        assertThat(mapper.toDTO((EventoDesasignacion) null, auditores)).isNull();
        assertThat(mapper.toDTO((EventoStock) null, auditores)).isNull();
        assertThat(mapper.toDTO((EventoEnvioReparacion) null, auditores)).isNull();
    }

    @Test
    @DisplayName("campos nulos: el resultado conserva los nulos")
    void camposNulos() {
        assertThat(mapper.toDTO((EventoNeumatico) new EventoCompra(), auditores).proveedor()).isNull();
        assertThat(mapper.toDTO(new EventoCompra(), auditores).tipo()).isEqualTo(TipoEventoNeumatico.COMPRA);
        assertThat(mapper.toDTO(new EventoAsignacion(), auditores).unidad()).isNull();
        assertThat(mapper.toDTO(new EventoDesasignacion(), auditores).posicion()).isNull();
        assertThat(mapper.toDTO(new EventoStock(), auditores).centroAlmacenamiento()).isNull();
        assertThat(mapper.toDTO(new EventoEnvioReparacion(), auditores).servicioReparacion()).isNull();
        assertThat(mapper.toDTO(new EventoEnvioReparacion(), auditores).tipoReparacion()).isNull();
    }
}
