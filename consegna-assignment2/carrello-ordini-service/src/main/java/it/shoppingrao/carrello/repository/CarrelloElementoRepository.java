package it.shoppingrao.carrello.repository;

import it.shoppingrao.carrello.model.CarrelloElemento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CarrelloElementoRepository extends JpaRepository<CarrelloElemento, Long> {

    List<CarrelloElemento> findByUtenteIdOrderByIdAsc(Long utenteId);

    Optional<CarrelloElemento> findByUtenteIdAndIdProdotto(Long utenteId, Long idProdotto);

    void deleteByUtenteId(Long utenteId);
}
