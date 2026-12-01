package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.model.entity.Atividade;
import br.edu.ifce.eventif.model.entity.Evento;
import br.edu.ifce.eventif.model.entity.Usuario;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@AllArgsConstructor
@Builder
public class DadosCertificado {

    private final Usuario participante;
    private final Evento evento;
    private final List<Atividade> atividades;
    private final int cargaHorariaTotal;
    private final LocalDateTime dataEmissao;
}
