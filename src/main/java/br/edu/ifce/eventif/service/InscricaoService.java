package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.entity.Atividade;
import br.edu.ifce.eventif.model.entity.Evento;
import br.edu.ifce.eventif.model.entity.Inscricao;
import br.edu.ifce.eventif.model.entity.Usuario;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class InscricaoService {

    private final InscricaoRepository inscricaoRepository;
    private final AtividadeRepository atividadeRepository;
    private final EventoRepository eventoRepository;

    @Transactional
    public Inscricao inscrever(Long atividadeId, Usuario participante) {
        Atividade atividade = atividadeRepository.findById(atividadeId)
                .orElseThrow(() -> new RegraNegocioException("Atividade não encontrada."));

        Evento evento = atividade.getEvento();

        // RN03: Evento deve estar PUBLICADO
        if (evento.getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("Inscrições só são permitidas para eventos publicados.");
        }

        // RN04: Impedir inscrição duplicada na mesma atividade
        if (inscricaoRepository.existsByUsuarioIdAndAtividadeId(participante.getId(), atividadeId)) {
            throw new RegraNegocioException("Você já está inscrito nesta atividade.");
        }

        // RN05: Impedir inscrição quando não há vagas disponíveis
        long totalInscritos = inscricaoRepository.countByAtividadeId(atividadeId);
        if (totalInscritos >= atividade.getVagas()) {
            throw new RegraNegocioException("As vagas para esta atividade estão esgotadas.");
        }

        // EX02: Impedir choque de horário [inicio, fim) com outras inscrições do participante
        List<Inscricao> inscricoesAtuais = inscricaoRepository.findByUsuarioIdOrderByDataHoraDesc(participante.getId());
        for (Inscricao existente : inscricoesAtuais) {
            Atividade outraAtividade = existente.getAtividade();
            if (haSobreposicaoHorario(atividade, outraAtividade)) {
                throw new RegraNegocioException(
                        "Conflito de horário: você já está inscrito na atividade \""
                                + outraAtividade.getTitulo() + "\" neste mesmo período.");
            }
        }

        Inscricao novaInscricao = Inscricao.builder()
                .usuario(participante)
                .atividade(atividade)
                .dataHora(LocalDateTime.now())
                .presente(false)
                .build();

        return inscricaoRepository.save(novaInscricao);
    }

    @Transactional
    public void cancelar(Long inscricaoId, Usuario participante) {
        Inscricao inscricao = inscricaoRepository.findById(inscricaoId)
                .orElseThrow(() -> new RegraNegocioException("Inscrição não encontrada."));

        // RS06: Validar que a inscrição pertence ao participante autenticado
        if (!inscricao.getUsuario().getId().equals(participante.getId())) {
            throw new AccessDeniedException("Você não tem permissão para cancelar a inscrição de outro participante.");
        }

        // RN06: Cancelamento permitido apenas antes do início da atividade
        if (!LocalDateTime.now().isBefore(inscricao.getAtividade().getInicio())) {
            throw new RegraNegocioException("Não é possível cancelar a inscrição após o início da atividade.");
        }

        inscricaoRepository.delete(inscricao);
    }

    @Transactional(readOnly = true)
    public List<Inscricao> listarInscricoesDoParticipante(Usuario participante) {
        return inscricaoRepository.findByUsuarioIdOrderByDataHoraDesc(participante.getId());
    }

    @Transactional(readOnly = true)
    public DadosCertificado gerarDadosCertificado(Long eventoId, Usuario participante) {
        Evento evento = eventoRepository.findById(eventoId)
                .orElseThrow(() -> new RegraNegocioException("Evento não encontrado."));

        // RN07: Evento deve estar ENCERRADO
        if (evento.getStatus() != StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("O certificado só está disponível após o encerramento do evento.");
        }

        // RN07: Participante deve possuir presença confirmada em pelo menos uma atividade do evento
        List<Inscricao> inscricoesPresentes = inscricaoRepository
                .findByUsuarioIdAndAtividadeEventoIdAndPresenteTrue(participante.getId(), eventoId);

        if (inscricoesPresentes.isEmpty()) {
            throw new RegraNegocioException(
                    "Certificado indisponível: não há presença confirmada em atividades deste evento.");
        }

        List<Atividade> atividadesPresentes = inscricoesPresentes.stream()
                .map(Inscricao::getAtividade)
                .sorted(Comparator.comparing(Atividade::getInicio))
                .toList();

        int cargaHorariaTotal = atividadesPresentes.stream()
                .mapToInt(Atividade::getCargaHoraria)
                .sum();

        return DadosCertificado.builder()
                .participante(participante)
                .evento(evento)
                .atividades(atividadesPresentes)
                .cargaHorariaTotal(cargaHorariaTotal)
                .dataEmissao(LocalDateTime.now())
                .build();
    }

    @Transactional(readOnly = true)
    public List<Inscricao> listarInscritosDaAtividade(Long atividadeId, String emailOrganizador) {
        Atividade atividade = atividadeRepository.findById(atividadeId)
                .orElseThrow(() -> new RegraNegocioException("Atividade não encontrada."));
        validarDonoAtividade(atividade, emailOrganizador);
        return inscricaoRepository.findByAtividadeIdOrderByUsuarioNomeAsc(atividadeId);
    }

    @Transactional
    public void registrarPresencas(Long atividadeId, List<Long> inscricoesPresentesIds, String emailOrganizador) {
        Atividade atividade = atividadeRepository.findById(atividadeId)
                .orElseThrow(() -> new RegraNegocioException("Atividade não encontrada."));
        validarDonoAtividade(atividade, emailOrganizador);

        Set<Long> presentesSet = (inscricoesPresentesIds != null)
                ? new HashSet<>(inscricoesPresentesIds)
                : Collections.emptySet();

        List<Inscricao> inscricoes = inscricaoRepository.findByAtividadeIdOrderByUsuarioNomeAsc(atividadeId);
        for (Inscricao inscricao : inscricoes) {
            inscricao.setPresente(presentesSet.contains(inscricao.getId()));
        }
        inscricaoRepository.saveAll(inscricoes);
    }

    private void validarDonoAtividade(Atividade atividade, String emailOrganizador) {
        if (atividade.getEvento() == null
                || atividade.getEvento().getOrganizador() == null
                || emailOrganizador == null
                || !atividade.getEvento().getOrganizador().getEmail().equalsIgnoreCase(emailOrganizador.trim())) {
            throw new AccessDeniedException("Você não tem permissão para gerenciar a chamada desta atividade.");
        }
    }

    private boolean haSobreposicaoHorario(Atividade a, Atividade b) {
        return a.getInicio().isBefore(b.getFim()) && b.getInicio().isBefore(a.getFim());
    }
}
