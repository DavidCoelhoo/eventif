package br.edu.ifce.eventif.config;

import br.edu.ifce.eventif.model.entity.Atividade;
import br.edu.ifce.eventif.model.entity.Categoria;
import br.edu.ifce.eventif.model.entity.Evento;
import br.edu.ifce.eventif.model.entity.Perfil;
import br.edu.ifce.eventif.model.entity.Usuario;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import br.edu.ifce.eventif.model.enums.TipoAtividade;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final PerfilRepository perfilRepository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (perfilRepository.count() > 0) {
            return;
        }

        Perfil roleAdmin = perfilRepository.save(Perfil.builder().nome(Perfil.ROLE_ADMIN).build());
        Perfil roleOrganizador = perfilRepository.save(Perfil.builder().nome(Perfil.ROLE_ORGANIZADOR).build());
        Perfil roleParticipante = perfilRepository.save(Perfil.builder().nome(Perfil.ROLE_PARTICIPANTE).build());

        String senhaPadrao = passwordEncoder.encode("123456");

        usuarioRepository.save(Usuario.builder()
                .nome("Administrador EventIF")
                .email("admin@eventif.edu.br")
                .senha(senhaPadrao)
                .ativo(true)
                .perfis(new HashSet<>(Set.of(roleAdmin)))
                .build());

        Usuario organizador = usuarioRepository.save(Usuario.builder()
                .nome("Organizador IFCE")
                .email("org@eventif.edu.br")
                .senha(senhaPadrao)
                .ativo(true)
                .perfis(new HashSet<>(Set.of(roleOrganizador)))
                .build());

        usuarioRepository.save(Usuario.builder()
                .nome("Aluno Participante")
                .email("aluno@eventif.edu.br")
                .senha(senhaPadrao)
                .ativo(true)
                .perfis(new HashSet<>(Set.of(roleParticipante)))
                .build());

        Categoria tecnologia = categoriaRepository.save(Categoria.builder()
                .nome("Tecnologia e Inovação")
                .build());

        Categoria pesquisa = categoriaRepository.save(Categoria.builder()
                .nome("Pesquisa e Extensão")
                .build());

        LocalDateTime base = LocalDateTime.now().plusDays(15).withMinute(0).withSecond(0).withNano(0);

        Evento semanaComputacao = Evento.builder()
                .titulo("Semana da Computação do IFCE")
                .descricao("Evento anual dedicado à computação, engenharia de software, inteligência artificial e inovação tecnológica no IFCE, reunindo docentes, estudantes e profissionais do mercado.")
                .local("Auditório Central - IFCE Campus Fortaleza")
                .dataInicio(base.withHour(8))
                .dataFim(base.plusDays(2).withHour(18))
                .status(StatusEvento.PUBLICADO)
                .categoria(tecnologia)
                .organizador(organizador)
                .build();

        semanaComputacao.getAtividades().add(Atividade.builder()
                .titulo("Abertura: Inteligência Artificial Aplicada à Educação")
                .tipo(TipoAtividade.PALESTRA)
                .ministrante("Prof. Dr. Carlos Eduardo Mendes")
                .inicio(base.withHour(9))
                .fim(base.withHour(11))
                .cargaHoraria(2)
                .vagas(100)
                .evento(semanaComputacao)
                .build());

        semanaComputacao.getAtividades().add(Atividade.builder()
                .titulo("Minicurso de Spring Boot 3 e Thymeleaf na Prática")
                .tipo(TipoAtividade.MINICURSO)
                .ministrante("Profa. Ana Paula Lima")
                .inicio(base.plusDays(1).withHour(14))
                .fim(base.plusDays(1).withHour(18))
                .cargaHoraria(4)
                .vagas(30)
                .evento(semanaComputacao)
                .build());

        semanaComputacao.getAtividades().add(Atividade.builder()
                .titulo("Oficina de Containers com Docker e PostgreSQL")
                .tipo(TipoAtividade.OFICINA)
                .ministrante("Eng. Rafael Nogueira")
                .inicio(base.plusDays(2).withHour(9))
                .fim(base.plusDays(2).withHour(12))
                .cargaHoraria(3)
                .vagas(25)
                .evento(semanaComputacao)
                .build());

        eventoRepository.save(semanaComputacao);

        LocalDateTime baseEnppi = LocalDateTime.now().plusDays(30).withMinute(0).withSecond(0).withNano(0);

        Evento enppi = Evento.builder()
                .titulo("Encontro de Pesquisa, Pós-Graduação e Inovação (ENPPI)")
                .descricao("Espaço acadêmico para socialização de projetos de iniciação científica, extensão tecnológica e pesquisa aplicada desenvolvidos pelos campi do IFCE.")
                .local("Bloco Didático II - IFCE Campus Fortaleza")
                .dataInicio(baseEnppi.withHour(9))
                .dataFim(baseEnppi.plusDays(1).withHour(17))
                .status(StatusEvento.PUBLICADO)
                .categoria(pesquisa)
                .organizador(organizador)
                .build();

        enppi.getAtividades().add(Atividade.builder()
                .titulo("Metodologia Científica e Publicação em Periódicos")
                .tipo(TipoAtividade.PALESTRA)
                .ministrante("Profa. Dra. Mariana Costa")
                .inicio(baseEnppi.withHour(10))
                .fim(baseEnppi.withHour(12))
                .cargaHoraria(2)
                .vagas(80)
                .evento(enppi)
                .build());

        enppi.getAtividades().add(Atividade.builder()
                .titulo("Oficina de Elaboração de Projetos de Extensão")
                .tipo(TipoAtividade.OFICINA)
                .ministrante("Prof. João Victor Silva")
                .inicio(baseEnppi.plusDays(1).withHour(13))
                .fim(baseEnppi.plusDays(1).withHour(17))
                .cargaHoraria(4)
                .vagas(40)
                .evento(enppi)
                .build());

        eventoRepository.save(enppi);
    }
}
