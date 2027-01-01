package it.shoppingrao.carrello.repository;

import it.shoppingrao.carrello.dto.OrdineRiepilogoDto;
import it.shoppingrao.carrello.model.Ordine;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrdineRepository extends JpaRepository<Ordine, Long> {

    /**
     * Proiezione JPQL snella: carica solo le testate degli ordini e il conteggio righe
     * con una singola query GROUP BY (nessun N+1 e nessun caricamento anticipato dei dettagli).
     */
    @Query("""
            SELECT new it.shoppingrao.carrello.dto.OrdineRiepilogoDto(
                o.id, o.dataOrdine, o.stato, o.totaleComplessivo, COUNT(e.id)
            )
            FROM Ordine o
            LEFT JOIN o.elementi e
            WHERE o.utente.id = :utenteId
            GROUP BY o.id, o.dataOrdine, o.stato, o.totaleComplessivo
            ORDER BY o.dataOrdine DESC
            """)
    List<OrdineRiepilogoDto> findRiepiloghiByUtenteId(@Param("utenteId") Long utenteId);

    // Carica testata e righe dell'ordine in una sola query evitando problemi di lazy loading
    @EntityGraph(attributePaths = "elementi")
    Optional<Ordine> findByIdAndUtenteId(Long id, Long utenteId);

    List<Ordine> findByUtenteId(Long utenteId);
}
