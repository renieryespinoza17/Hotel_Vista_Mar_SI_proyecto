package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.TurnoCaja;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TurnoCajaRepository extends JpaRepository<TurnoCaja, Integer> {

    @Query("SELECT t FROM TurnoCaja t WHERE t.usuario.id = :idUsuario AND t.estado = 'Abierto'")
    Optional<TurnoCaja> abiertoDe(@Param("idUsuario") Integer idUsuario);

    @Query("SELECT t FROM TurnoCaja t ORDER BY t.id DESC")
    List<TurnoCaja> todosRecientes();

    @Query("SELECT t FROM TurnoCaja t WHERE t.usuario.id = :idUsuario ORDER BY t.id DESC")
    List<TurnoCaja> deUsuario(@Param("idUsuario") Integer idUsuario);
}
