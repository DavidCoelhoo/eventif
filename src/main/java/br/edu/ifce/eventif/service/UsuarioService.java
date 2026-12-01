package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.entity.Perfil;
import br.edu.ifce.eventif.model.entity.Usuario;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Usuario cadastrarParticipante(Usuario usuario) {
        String emailNormalizado = usuario.getEmail().trim().toLowerCase();

        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new RegraNegocioException("Já existe um usuário cadastrado com o e-mail informado.");
        }

        Perfil perfilParticipante = perfilRepository.findByNome(Perfil.ROLE_PARTICIPANTE)
                .orElseThrow(() -> new RegraNegocioException("Perfil padrão ROLE_PARTICIPANTE não encontrado."));

        usuario.setNome(usuario.getNome().trim());
        usuario.setEmail(emailNormalizado);
        usuario.setSenha(passwordEncoder.encode(usuario.getSenha()));
        usuario.setAtivo(true);
        usuario.setPerfis(new HashSet<>(Set.of(perfilParticipante)));

        return usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new RegraNegocioException("Usuário não encontrado."));
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarTodos() {
        return usuarioRepository.findAll(Sort.by(Sort.Direction.ASC, "nome"));
    }

    @Transactional
    public Usuario alternarPerfilOrganizador(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Usuário não encontrado."));

        Perfil perfilOrganizador = perfilRepository.findByNome(Perfil.ROLE_ORGANIZADOR)
                .orElseThrow(() -> new RegraNegocioException("Perfil ROLE_ORGANIZADOR não encontrado."));

        boolean possuiOrganizador = usuario.getPerfis().stream()
                .anyMatch(perfil -> Perfil.ROLE_ORGANIZADOR.equals(perfil.getNome()));

        if (possuiOrganizador) {
            usuario.getPerfis().removeIf(perfil -> Perfil.ROLE_ORGANIZADOR.equals(perfil.getNome()));
        } else {
            usuario.getPerfis().add(perfilOrganizador);
        }

        return usuarioRepository.save(usuario);
    }
}
