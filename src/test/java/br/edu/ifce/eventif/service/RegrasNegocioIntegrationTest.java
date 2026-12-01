package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.entity.Atividade;
import br.edu.ifce.eventif.model.entity.Categoria;
import br.edu.ifce.eventif.model.entity.Evento;
import br.edu.ifce.eventif.model.entity.Inscricao;
import br.edu.ifce.eventif.model.entity.Perfil;
import br.edu.ifce.eventif.model.entity.Usuario;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import br.edu.ifce.eventif.model.enums.TipoAtividade;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class RegrasNegocioIntegrationTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private EventoService eventoService;

    @Autowired
    private AtividadeService atividadeService;

    @Autowired
    private InscricaoService inscricaoService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private EventoRepository eventoRepository;

    @Autowired
    private AtividadeRepository atividadeRepository;

    @Autowired
    private InscricaoRepository inscricaoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Usuario organizador;
    private Usuario participante;
    private Categoria categoria;

    @BeforeEach
    void setUp() {
        organizador = usuarioRepository.findByEmail("org@eventif.edu.br").orElseThrow();
        participante = usuarioRepository.findByEmail("aluno@eventif.edu.br").orElseThrow();
        categoria = categoriaRepository.findAll().getFirst();
    }

    @Test
    @DisplayName("RN01: Deve impedir cadastro com e-mail duplicado e criptografar senha em cadastro válido")
    void deveValidarEmailUnicoNoCadastro() {
        Usuario novo = Usuario.builder()
                .nome("Maria Estudante")
                .email("maria.teste@eventif.edu.br")
                .senha("segredo123")
                .build();

        Usuario salvo = usuarioService.cadastrarParticipante(novo);
        assertNotNull(salvo.getId());
        assertNotEquals("segredo123", salvo.getSenha());
        assertTrue(passwordEncoder.matches("segredo123", salvo.getSenha()));
        assertTrue(salvo.getPerfis().stream().anyMatch(p -> Perfil.ROLE_PARTICIPANTE.equals(p.getNome())));

        Usuario duplicado = Usuario.builder()
                .nome("Outra Maria")
                .email("MARIA.TESTE@EVENTIF.EDU.BR")
                .senha("outraSenha")
                .build();

        assertThrows(RegraNegocioException.class, () -> usuarioService.cadastrarParticipante(duplicado));
    }

    @Test
    @DisplayName("RN02: Deve rejeitar evento com dataFim anterior a dataInicio e atividade fora do período do evento")
    void deveValidarDatasDoEventoEDaAtividade() {
        LocalDateTime inicioEvento = LocalDateTime.now().plusDays(10).withHour(8).withMinute(0);
        LocalDateTime fimEventoInvalido = inicioEvento.minusHours(2);

        Evento eventoInvalido = Evento.builder()
                .titulo("Evento Inválido")
                .descricao("Descrição")
                .local("Auditório")
                .dataInicio(inicioEvento)
                .dataFim(fimEventoInvalido)
                .categoria(categoria)
                .build();

        assertThrows(RegraNegocioException.class, () -> eventoService.criar(eventoInvalido, organizador));

        Evento eventoValido = eventoService.criar(Evento.builder()
                .titulo("Evento Válido")
                .descricao("Descrição")
                .local("Auditório")
                .dataInicio(inicioEvento)
                .dataFim(inicioEvento.plusDays(1).withHour(18))
                .categoria(categoria)
                .build(), organizador);

        assertEquals(StatusEvento.RASCUNHO, eventoValido.getStatus());

        // Atividade com fim <= inicio
        Atividade horarioInvertido = Atividade.builder()
                .titulo("Palestra Invertida")
                .tipo(TipoAtividade.PALESTRA)
                .ministrante("Prof. Teste")
                .inicio(inicioEvento.plusHours(4))
                .fim(inicioEvento.plusHours(4))
                .cargaHoraria(2)
                .vagas(20)
                .build();
        assertThrows(RegraNegocioException.class,
                () -> atividadeService.criar(eventoValido.getId(), horarioInvertido, organizador.getEmail()));

        // Atividade fora do período do evento
        Atividade foraDoPeriodo = Atividade.builder()
                .titulo("Palestra Fora do Período")
                .tipo(TipoAtividade.PALESTRA)
                .ministrante("Prof. Teste")
                .inicio(inicioEvento.plusDays(5))
                .fim(inicioEvento.plusDays(5).plusHours(2))
                .cargaHoraria(2)
                .vagas(20)
                .build();
        assertThrows(RegraNegocioException.class,
                () -> atividadeService.criar(eventoValido.getId(), foraDoPeriodo, organizador.getEmail()));
    }

    @Test
    @DisplayName("RN03, RN04, RN05 e EX02: Deve validar evento publicado, duplicidade, vagas esgotadas e choque de horário")
    void deveValidarRegrasDeInscricaoEChoqueDeHorario() {
        LocalDateTime inicio = LocalDateTime.now().plusDays(20).withHour(9).withMinute(0);

        Evento evento = eventoService.criar(Evento.builder()
                .titulo("Simpósio IFCE")
                .descricao("Simpósio acadêmico")
                .local("Bloco Central")
                .dataInicio(inicio)
                .dataFim(inicio.plusHours(10))
                .categoria(categoria)
                .build(), organizador);

        Atividade atv1 = atividadeService.criar(evento.getId(), Atividade.builder()
                .titulo("Minicurso A")
                .tipo(TipoAtividade.MINICURSO)
                .ministrante("Prof. A")
                .inicio(inicio)
                .fim(inicio.plusHours(2))
                .cargaHoraria(2)
                .vagas(1)
                .build(), organizador.getEmail());

        Atividade atvConflitante = atividadeService.criar(evento.getId(), Atividade.builder()
                .titulo("Oficina Conflitante")
                .tipo(TipoAtividade.OFICINA)
                .ministrante("Prof. B")
                .inicio(inicio.plusHours(1))
                .fim(inicio.plusHours(3))
                .cargaHoraria(2)
                .vagas(10)
                .build(), organizador.getEmail());

        Atividade atvAdjacente = atividadeService.criar(evento.getId(), Atividade.builder()
                .titulo("Palestra Adjacente")
                .tipo(TipoAtividade.PALESTRA)
                .ministrante("Prof. C")
                .inicio(inicio.plusHours(2))
                .fim(inicio.plusHours(4))
                .cargaHoraria(2)
                .vagas(10)
                .build(), organizador.getEmail());

        // RN03: Evento ainda em RASCUNHO
        assertThrows(RegraNegocioException.class, () -> inscricaoService.inscrever(atv1.getId(), participante));

        eventoService.publicar(evento.getId(), organizador.getEmail());

        // Inscrição válida
        Inscricao inscricao = inscricaoService.inscrever(atv1.getId(), participante);
        assertNotNull(inscricao.getId());

        // RN04: Duplicidade na mesma atividade
        assertThrows(RegraNegocioException.class, () -> inscricaoService.inscrever(atv1.getId(), participante));

        // EX02: Choque de horário [inicio, fim)
        assertThrows(RegraNegocioException.class, () -> inscricaoService.inscrever(atvConflitante.getId(), participante));

        // EX02: Horário adjacente (término de uma == início de outra) deve ser permitido
        Inscricao inscricaoAdjacente = inscricaoService.inscrever(atvAdjacente.getId(), participante);
        assertNotNull(inscricaoAdjacente.getId());

        // RN05: Vagas esgotadas (atv1 tem 1 vaga, já ocupada por participante)
        Usuario outroParticipante = usuarioService.cadastrarParticipante(Usuario.builder()
                .nome("Outro Aluno")
                .email("outro.aluno@eventif.edu.br")
                .senha("123456")
                .build());
        assertThrows(RegraNegocioException.class, () -> inscricaoService.inscrever(atv1.getId(), outroParticipante));
    }

    @Test
    @DisplayName("RN06 e RS06: Deve impedir cancelamento após início da atividade e por outro usuário")
    void deveValidarCancelamentoPorPrazoETitularidade() {
        LocalDateTime passado = LocalDateTime.now().minusHours(2);
        LocalDateTime futuro = LocalDateTime.now().plusDays(5);

        Evento evento = eventoRepository.save(Evento.builder()
                .titulo("Evento Cancelamento")
                .descricao("Teste de cancelamento")
                .local("Sala 01")
                .dataInicio(passado.minusHours(1))
                .dataFim(futuro.plusHours(4))
                .status(StatusEvento.PUBLICADO)
                .categoria(categoria)
                .organizador(organizador)
                .build());

        Atividade atvJaIniciada = atividadeRepository.save(Atividade.builder()
                .titulo("Atividade Já Iniciada")
                .tipo(TipoAtividade.PALESTRA)
                .ministrante("Prof. Passado")
                .inicio(passado)
                .fim(passado.plusHours(1))
                .cargaHoraria(1)
                .vagas(20)
                .evento(evento)
                .build());

        Atividade atvFutura = atividadeRepository.save(Atividade.builder()
                .titulo("Atividade Futura")
                .tipo(TipoAtividade.OFICINA)
                .ministrante("Prof. Futuro")
                .inicio(futuro)
                .fim(futuro.plusHours(2))
                .cargaHoraria(2)
                .vagas(20)
                .evento(evento)
                .build());

        Inscricao inscricaoPassada = inscricaoRepository.save(Inscricao.builder()
                .usuario(participante)
                .atividade(atvJaIniciada)
                .dataHora(passado.minusDays(1))
                .presente(false)
                .build());

        Inscricao inscricaoFutura = inscricaoService.inscrever(atvFutura.getId(), participante);

        // RN06: Cancelamento após início da atividade deve falhar
        assertThrows(RegraNegocioException.class,
                () -> inscricaoService.cancelar(inscricaoPassada.getId(), participante));

        // RS06: Outro usuário não pode cancelar inscrição alheia
        Usuario outroUsuario = usuarioService.cadastrarParticipante(Usuario.builder()
                .nome("Intruso")
                .email("intruso@eventif.edu.br")
                .senha("123456")
                .build());
        assertThrows(AccessDeniedException.class,
                () -> inscricaoService.cancelar(inscricaoFutura.getId(), outroUsuario));

        // Cancelamento válido antes do início
        inscricaoService.cancelar(inscricaoFutura.getId(), participante);
        assertFalse(inscricaoRepository.existsById(inscricaoFutura.getId()));
    }

    @Test
    @DisplayName("RN07 e RS05: Deve exigir evento ENCERRADO com presença para certificado e bloquear acesso de outro organizador")
    void deveValidarCertificadoEProtecaoDeDono() {
        LocalDateTime inicio = LocalDateTime.now().plusDays(12).withHour(8).withMinute(0);

        Evento evento = eventoService.criar(Evento.builder()
                .titulo("Congresso IFCE")
                .descricao("Congresso de tecnologia")
                .local("Auditório")
                .dataInicio(inicio)
                .dataFim(inicio.plusDays(1).withHour(18))
                .categoria(categoria)
                .build(), organizador);

        // RS05: Outro usuário tentando publicar o evento deve receber AccessDeniedException
        assertThrows(AccessDeniedException.class,
                () -> eventoService.publicar(evento.getId(), "outro.org@eventif.edu.br"));

        eventoService.publicar(evento.getId(), organizador.getEmail());

        Atividade atv1 = atividadeService.criar(evento.getId(), Atividade.builder()
                .titulo("Palestra 1")
                .tipo(TipoAtividade.PALESTRA)
                .ministrante("Prof. 1")
                .inicio(inicio.plusHours(1))
                .fim(inicio.plusHours(3))
                .cargaHoraria(2)
                .vagas(50)
                .build(), organizador.getEmail());

        Atividade atv2 = atividadeService.criar(evento.getId(), Atividade.builder()
                .titulo("Minicurso 2")
                .tipo(TipoAtividade.MINICURSO)
                .ministrante("Prof. 2")
                .inicio(inicio.plusHours(4))
                .fim(inicio.plusHours(8))
                .cargaHoraria(4)
                .vagas(30)
                .build(), organizador.getEmail());

        Inscricao insc1 = inscricaoService.inscrever(atv1.getId(), participante);
        Inscricao insc2 = inscricaoService.inscrever(atv2.getId(), participante);

        // RN07: Evento ainda não encerrado
        assertThrows(RegraNegocioException.class,
                () -> inscricaoService.gerarDadosCertificado(evento.getId(), participante));

        eventoService.encerrar(evento.getId(), organizador.getEmail());

        // RN07: Evento encerrado, mas sem presença confirmada
        assertThrows(RegraNegocioException.class,
                () -> inscricaoService.gerarDadosCertificado(evento.getId(), participante));

        // RS05: Outro organizador tentando registrar presença
        assertThrows(AccessDeniedException.class,
                () -> inscricaoService.registrarPresencas(atv1.getId(), List.of(insc1.getId()), "outro.org@eventif.edu.br"));

        // Organizador dono registra presença nas duas atividades
        inscricaoService.registrarPresencas(atv1.getId(), List.of(insc1.getId()), organizador.getEmail());
        inscricaoService.registrarPresencas(atv2.getId(), List.of(insc2.getId()), organizador.getEmail());

        // RN07: Certificado gerado com as 2 atividades e soma da carga horária (2 + 4 = 6h)
        DadosCertificado certificado = inscricaoService.gerarDadosCertificado(evento.getId(), participante);
        assertEquals(2, certificado.getAtividades().size());
        assertEquals(6, certificado.getCargaHorariaTotal());
        assertEquals(participante.getEmail(), certificado.getParticipante().getEmail());
    }
}
