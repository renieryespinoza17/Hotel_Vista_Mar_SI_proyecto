package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Pago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PagoRepository extends JpaRepository<Pago, Integer> {

    @Query("SELECT p FROM Pago p WHERE p.factura.id = :idFactura ORDER BY p.id")
    List<Pago> deFactura(@Param("idFactura") Integer idFactura);

    @Query("SELECT p FROM Pago p WHERE p.turno.id = :idTurno ORDER BY p.id")
    List<Pago> deTurno(@Param("idTurno") Integer idTurno);
}
