package it.shoppingrao.carrello.repository;

import it.shoppingrao.carrello.model.Ordine;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrdineRepository extends JpaRepository<Ordine, Long> {

    @EntityGraph(attributePaths = "elementi")
    List<Ordine> findByUtenteIdOrderByDataOrdineDesc(Long utenteId);

    @EntityGraph(attributePaths = "elementi")
    Optional<Ordine> findByIdAndUtenteId(Long id, Long utenteId);
}
