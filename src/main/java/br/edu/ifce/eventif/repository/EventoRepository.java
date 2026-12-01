package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.model.entity.Evento;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    Page<Evento> findByStatus(StatusEvento status, Pageable pageable);

    Page<Evento> findByStatusAndCategoriaId(StatusEvento status, Long categoriaId, Pageable pageable);

    List<Evento> findByOrganizadorIdOrderByDataInicioDesc(Long organizadorId);

    boolean existsByCategoriaId(Long categoriaId);
}
