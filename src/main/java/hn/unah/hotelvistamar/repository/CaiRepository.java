package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Cai;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CaiRepository extends JpaRepository<Cai, Integer> {

    java.util.Optional<Cai> findByNumeroCai(String numeroCai);

    java.util.List<Cai> findAllByOrderByFechaLimiteDesc();

    java.util.List<Cai> findByActivoTrue();

    java.util.List<Cai> findByPrefijoAndActivoTrue(String prefijo);


    /** CAI en uso, bloqueado hasta terminar la transacción para que dos facturas no tomen el mismo número. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cai c WHERE c.activo = TRUE ORDER BY c.fechaLimite, c.id")
    java.util.List<Cai> activoParaFacturar();
}
