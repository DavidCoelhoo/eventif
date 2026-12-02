package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.entity.Atividade;
import br.edu.ifce.eventif.model.entity.Categoria;
import br.edu.ifce.eventif.model.entity.Evento;
import br.edu.ifce.eventif.model.entity.Usuario;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EventoService {

    private final EventoRepository eventoRepository;
    private final CategoriaRepository categoriaRepository;

    @Transactional(readOnly = true)
    public Page<Evento> listarPublicados(Long categoriaId, Pageable pageable) {
        if (categoriaId != null) {
            return eventoRepository.findByStatusAndCategoriaId(StatusEvento.PUBLICADO, categoriaId, pageable);
        }
        return eventoRepository.findByStatus(StatusEvento.PUBLICADO, pageable);
    }

    @Transactional(readOnly = true)
    public Evento buscarDetalhesPublico(Long id) {
        Evento evento = eventoRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Evento não encontrado."));
        if (evento.getStatus() == StatusEvento.RASCUNHO) {
            throw new RegraNegocioException("Evento não encontrado ou ainda não publicado.");
        }
        return evento;
    }

    @Transactional(readOnly = true)
    public List<Evento> listarPorOrganizador(Usuario organizador) {
        return eventoRepository.findByOrganizadorIdOrderByDataInicioDesc(organizador.getId());
    }

    @Transactional(readOnly = true)
    public Evento buscarPorIdParaOrganizador(Long id, String emailOrganizador) {
        Evento evento = eventoRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Evento não encontrado."));
        validarDono(evento, emailOrganizador);
        return evento;
    }

    @Transactional
    public Evento criar(Evento evento, Usuario organizador) {
        validarDatasEvento(evento);
        Categoria categoria = resolverCategoria(evento.getCategoria());

        evento.setTitulo(evento.getTitulo().trim());
        evento.setDescricao(evento.getDescricao().trim());
        evento.setLocal(evento.getLocal().trim());
        evento.setCategoria(categoria);
        evento.setOrganizador(organizador);
        evento.setStatus(StatusEvento.RASCUNHO);

        return eventoRepository.save(evento);
    }

    @Transactional
    public Evento atualizar(Long id, Evento dadosAtualizados, String emailOrganizador) {
        Evento existente = buscarPorIdParaOrganizador(id, emailOrganizador);
        validarDatasEvento(dadosAtualizados);

        for (Atividade atividade : existente.getAtividades()) {
            if (atividade.getInicio().isBefore(dadosAtualizados.getDataInicio())
                    || atividade.getFim().isAfter(dadosAtualizados.getDataFim())) {
                throw new RegraNegocioException(
                        "O novo período do evento não abrange todas as atividades já cadastradas (ex.: \""
                                + atividade.getTitulo() + "\").");
            }
        }

        Categoria categoria = resolverCategoria(dadosAtualizados.getCategoria());

        existente.setTitulo(dadosAtualizados.getTitulo().trim());
        existente.setDescricao(dadosAtualizados.getDescricao().trim());
        existente.setLocal(dadosAtualizados.getLocal().trim());
        existente.setDataInicio(dadosAtualizados.getDataInicio());
        existente.setDataFim(dadosAtualizados.getDataFim());
        existente.setCategoria(categoria);

        return eventoRepository.save(existente);
    }

    @Transactional
    public void excluir(Long id, String emailOrganizador) {
        Evento existente = buscarPorIdParaOrganizador(id, emailOrganizador);
        eventoRepository.delete(existente);
    }

    @Transactional
    public Evento publicar(Long id, String emailOrganizador) {
        Evento evento = buscarPorIdParaOrganizador(id, emailOrganizador);
        if (evento.getStatus() == StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("Não é possível publicar um evento que já foi encerrado.");
        }
        evento.setStatus(StatusEvento.PUBLICADO);
        return eventoRepository.save(evento);
    }

    @Transactional
    public Evento encerrar(Long id, String emailOrganizador) {
        Evento evento = buscarPorIdParaOrganizador(id, emailOrganizador);
        evento.setStatus(StatusEvento.ENCERRADO);
        return eventoRepository.save(evento);
    }

    public void validarDono(Evento evento, String emailOrganizador) {
        if (evento.getOrganizador() == null
                || emailOrganizador == null
                || !evento.getOrganizador().getEmail().equalsIgnoreCase(emailOrganizador.trim())) {
            throw new AccessDeniedException("Você não tem permissão para acessar ou gerenciar este evento.");
        }
    }

    private void validarDatasEvento(Evento evento) {
        if (evento.getDataInicio() == null || evento.getDataFim() == null) {
            throw new RegraNegocioException("As datas de início e término do evento são obrigatórias.");
        }
        if (evento.getDataFim().isBefore(evento.getDataInicio())) {
            throw new RegraNegocioException("A data/hora de término deve ser igual ou posterior à data/hora de início.");
        }
    }

    private Categoria resolverCategoria(Categoria categoria) {
        if (categoria == null || categoria.getId() == null) {
            throw new RegraNegocioException("Selecione uma categoria válida.");
        }
        return categoriaRepository.findById(categoria.getId())
                .orElseThrow(() -> new RegraNegocioException("Categoria não encontrada."));
    }
}
