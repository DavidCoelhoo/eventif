package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.entity.Categoria;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;

    @Transactional(readOnly = true)
    public List<Categoria> listarTodas() {
        return categoriaRepository.findAll(Sort.by(Sort.Direction.ASC, "nome"));
    }

    @Transactional(readOnly = true)
    public Categoria buscarPorId(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Categoria não encontrada."));
    }

    @Transactional
    public Categoria criar(Categoria categoria) {
        String nomeNormalizado = categoria.getNome().trim();
        if (categoriaRepository.existsByNomeIgnoreCase(nomeNormalizado)) {
            throw new RegraNegocioException("Já existe uma categoria cadastrada com este nome.");
        }
        categoria.setNome(nomeNormalizado);
        return categoriaRepository.save(categoria);
    }

    @Transactional
    public Categoria atualizar(Long id, Categoria dados) {
        Categoria existente = buscarPorId(id);
        String nomeNormalizado = dados.getNome().trim();

        if (!existente.getNome().equalsIgnoreCase(nomeNormalizado)
                && categoriaRepository.existsByNomeIgnoreCase(nomeNormalizado)) {
            throw new RegraNegocioException("Já existe uma categoria cadastrada com este nome.");
        }

        existente.setNome(nomeNormalizado);
        return categoriaRepository.save(existente);
    }

    @Transactional
    public void excluir(Long id) {
        Categoria existente = buscarPorId(id);

        if (eventoRepository.existsByCategoriaId(id)) {
            throw new RegraNegocioException(
                    "Não é possível excluir a categoria \"" + existente.getNome() + "\" pois existem eventos vinculados a ela.");
        }

        try {
            categoriaRepository.delete(existente);
            categoriaRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new RegraNegocioException(
                    "Não é possível excluir a categoria \"" + existente.getNome() + "\" pois ela está em uso.", ex);
        }
    }
}
