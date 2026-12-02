package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.entity.Atividade;
import br.edu.ifce.eventif.model.entity.Evento;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AtividadeService {

    private final AtividadeRepository atividadeRepository;
    private final InscricaoRepository inscricaoRepository;
    private final EventoService eventoService;

    @Transactional(readOnly = true)
    public List<Atividade> listarPorEventoPublico(Long eventoId) {
        return atividadeRepository.findByEventoIdOrderByInicioAsc(eventoId);
    }

    @Transactional(readOnly = true)
    public List<Atividade> listarPorEvento(Long eventoId, String emailOrganizador) {
        eventoService.buscarPorIdParaOrganizador(eventoId, emailOrganizador);
        return atividadeRepository.findByEventoIdOrderByInicioAsc(eventoId);
    }

    @Transactional(readOnly = true)
    public Atividade buscarPorIdParaOrganizador(Long atividadeId, String emailOrganizador) {
        Atividade atividade = atividadeRepository.findById(atividadeId)
                .orElseThrow(() -> new RegraNegocioException("Atividade não encontrada."));
        eventoService.validarDono(atividade.getEvento(), emailOrganizador);
        return atividade;
    }

    @Transactional(readOnly = true)
    public Atividade buscarPorIdParaEventoEOrganizador(Long eventoId, Long atividadeId, String emailOrganizador) {
        eventoService.buscarPorIdParaOrganizador(eventoId, emailOrganizador);
        Atividade atividade = buscarPorIdParaOrganizador(atividadeId, emailOrganizador);
        if (!atividade.getEvento().getId().equals(eventoId)) {
            throw new RegraNegocioException("A atividade informada não pertence a este evento.");
        }
        return atividade;
    }

    @Transactional
    public Atividade criar(Long eventoId, Atividade atividade, String emailOrganizador) {
        Evento evento = eventoService.buscarPorIdParaOrganizador(eventoId, emailOrganizador);
        validarHorarioAtividade(atividade, evento);

        atividade.setTitulo(atividade.getTitulo().trim());
        atividade.setMinistrante(atividade.getMinistrante().trim());
        atividade.setEvento(evento);

        return atividadeRepository.save(atividade);
    }

    @Transactional
    public Atividade atualizar(Long atividadeId, Atividade dadosAtualizados, String emailOrganizador) {
        Atividade existente = buscarPorIdParaOrganizador(atividadeId, emailOrganizador);
        validarHorarioAtividade(dadosAtualizados, existente.getEvento());

        long totalInscritos = inscricaoRepository.countByAtividadeId(atividadeId);
        if (dadosAtualizados.getVagas() < totalInscritos) {
            throw new RegraNegocioException(
                    "O número de vagas não pode ser inferior ao total de participantes já inscritos ("
                            + totalInscritos + ").");
        }

        existente.setTitulo(dadosAtualizados.getTitulo().trim());
        existente.setTipo(dadosAtualizados.getTipo());
        existente.setMinistrante(dadosAtualizados.getMinistrante().trim());
        existente.setInicio(dadosAtualizados.getInicio());
        existente.setFim(dadosAtualizados.getFim());
        existente.setCargaHoraria(dadosAtualizados.getCargaHoraria());
        existente.setVagas(dadosAtualizados.getVagas());

        return atividadeRepository.save(existente);
    }

    @Transactional
    public Long excluir(Long atividadeId, String emailOrganizador) {
        Atividade existente = buscarPorIdParaOrganizador(atividadeId, emailOrganizador);
        Long eventoId = existente.getEvento().getId();
        atividadeRepository.delete(existente);
        return eventoId;
    }

    private void validarHorarioAtividade(Atividade atividade, Evento evento) {
        if (atividade.getInicio() == null || atividade.getFim() == null) {
            throw new RegraNegocioException("Os horários de início e término da atividade são obrigatórios.");
        }
        if (!atividade.getFim().isAfter(atividade.getInicio())) {
            throw new RegraNegocioException("O horário de término da atividade deve ser posterior ao horário de início.");
        }
        if (atividade.getInicio().isBefore(evento.getDataInicio())
                || atividade.getFim().isAfter(evento.getDataFim())) {
            throw new RegraNegocioException("O horário da atividade deve estar dentro do período do evento.");
        }
    }
}
