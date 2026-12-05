package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Cai;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CaiRepository extends JpaRepository<Cai, Integer> {

    java.util.Optional<Cai> findByNumeroCai(String numeroCai);

    java.util.List<Cai> findAllByOrderByFechaLimiteDesc();

    java.util.List<Cai> findByActivoTrue();

}
