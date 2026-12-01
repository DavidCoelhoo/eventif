package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.model.entity.Atividade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {

    List<Atividade> findByEventoIdOrderByInicioAsc(Long eventoId);
}
