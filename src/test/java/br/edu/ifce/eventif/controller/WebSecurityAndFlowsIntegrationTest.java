package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.model.entity.Atividade;
import br.edu.ifce.eventif.model.entity.Categoria;
import br.edu.ifce.eventif.model.entity.Evento;
import br.edu.ifce.eventif.model.entity.Inscricao;
import br.edu.ifce.eventif.model.entity.Usuario;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import br.edu.ifce.eventif.model.enums.TipoAtividade;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;
import br.edu.ifce.eventif.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WebSecurityAndFlowsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventoRepository eventoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EventoService eventoService;

    @Autowired
    private AtividadeService atividadeService;

    @Autowired
    private InscricaoService inscricaoService;

    @Autowired
    private UsuarioService usuarioService;

    private Usuario organizador;
    private Usuario participante;
    private Categoria categoria;
    private Evento eventoPublicado;

    @BeforeEach
    void setUp() {
        organizador = usuarioRepository.findByEmail("org@eventif.edu.br").orElseThrow();
        participante = usuarioRepository.findByEmail("aluno@eventif.edu.br").orElseThrow();
        categoria = categoriaRepository.findAll().getFirst();
        eventoPublicado = eventoRepository.findAll().stream()
                .filter(e -> e.getStatus() == StatusEvento.PUBLICADO)
                .findFirst()
                .orElseThrow();
    }

    @Test
    @DisplayName("Telas 1, 2 e 3: Rotas públicas acessíveis sem login e evento em RASCUNHO oculto")
    void devePermitirRotasPublicasEOcultarRascunho() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("EventIF")));

        mockMvc.perform(get("/eventos/" + eventoPublicado.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(eventoPublicado.getTitulo())));

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Acesso ao EventIF")));

        mockMvc.perform(get("/cadastro"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Criar Conta no EventIF")));

        Evento rascunho = eventoService.criar(Evento.builder()
                .titulo("Evento Secreto Rascunho")
                .descricao("Ainda não publicado")
                .local("Sala Restrita")
                .dataInicio(LocalDateTime.now().plusDays(10))
                .dataFim(LocalDateTime.now().plusDays(11))
                .categoria(categoria)
                .build(), organizador);

        mockMvc.perform(get("/eventos/" + rascunho.getId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attributeExists("erro"));
    }

    @Test
    @DisplayName("RS04: Matriz de acesso por URL (anônimo -> login, perfil indevido -> 403)")
    void deveAplicarMatrizDeAcessoPorUrl() throws Exception {
        // Anônimo é redirecionado ao login
        mockMvc.perform(get("/participante/inscricoes"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mockMvc.perform(get("/organizador/eventos"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mockMvc.perform(get("/admin/categorias"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        // Participante não acessa Organizador nem Admin
        mockMvc.perform(get("/organizador/eventos").with(user("aluno@eventif.edu.br").roles("PARTICIPANTE")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/categorias").with(user("aluno@eventif.edu.br").roles("PARTICIPANTE")))
                .andExpect(status().isForbidden());

        // Organizador não acessa Participante nem Admin
        mockMvc.perform(get("/participante/inscricoes").with(user("org@eventif.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/usuarios").with(user("org@eventif.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isForbidden());

        // Admin não acessa Organizador nem Participante
        mockMvc.perform(get("/organizador/eventos").with(user("admin@eventif.edu.br").roles("ADMIN")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/participante/inscricoes").with(user("admin@eventif.edu.br").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("RS05 e RS06: Trocar ID na URL para recurso de outro usuário deve retornar HTTP 403")
    void deveRetornar403AoTentarAlterarRecursoDeOutroUsuario() throws Exception {
        Usuario outroOrg = usuarioService.cadastrarParticipante(Usuario.builder()
                .nome("Outro Organizador")
                .email("org2@eventif.edu.br")
                .senha("123456")
                .build());
        usuarioService.alternarPerfilOrganizador(outroOrg.getId());

        // RS05: Outro organizador tentando editar, atualizar (mesmo com payload inválido), publicar e gerenciar atividades/chamada
        mockMvc.perform(get("/organizador/eventos/" + eventoPublicado.getId() + "/editar")
                        .with(user("org2@eventif.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/organizador/eventos/" + eventoPublicado.getId())
                        .with(user("org2@eventif.edu.br").roles("ORGANIZADOR"))
                        .with(csrf())
                        .param("titulo", ""))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/organizador/eventos/" + eventoPublicado.getId() + "/publicar")
                        .with(user("org2@eventif.edu.br").roles("ORGANIZADOR"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        Atividade atividade = atividadeService.listarPorEventoPublico(eventoPublicado.getId()).getFirst();
        mockMvc.perform(get("/organizador/atividades/" + atividade.getId() + "/inscritos")
                        .with(user("org2@eventif.edu.br").roles("ORGANIZADOR")))
                .andExpect(status().isForbidden());

        // RS06: Outro participante tentando cancelar inscrição alheia
        Inscricao inscricao = inscricaoService.inscrever(atividade.getId(), participante);
        usuarioService.cadastrarParticipante(Usuario.builder()
                .nome("Outro Aluno")
                .email("aluno2@eventif.edu.br")
                .senha("123456")
                .build());

        mockMvc.perform(post("/participante/inscricoes/" + inscricao.getId() + "/cancelar")
                        .with(user("aluno2@eventif.edu.br").roles("PARTICIPANTE"))
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Telas 4 a 10 e RI02: Renderização das telas autenticadas, selected na edição e recarga de listas em erro @Valid")
    @WithMockUser(username = "org@eventif.edu.br", roles = "ORGANIZADOR")
    void deveRenderizarTelasAutenticadasEValidacoesCorretamente() throws Exception {
        // Tela 6: Meus Eventos
        mockMvc.perform(get("/organizador/eventos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Meus Eventos")));

        // Tela 7: Edição de Evento deve pré-selecionar a categoria do evento
        mockMvc.perform(get("/organizador/eventos/" + eventoPublicado.getId() + "/editar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("selected=\"selected\"")));

        // RI02: POST inválido em /organizador/eventos retorna o formulário com categorias recarregadas
        mockMvc.perform(post("/organizador/eventos")
                        .with(csrf())
                        .param("titulo", "")
                        .param("descricao", "")
                        .param("local", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(categoria.getNome())));

        // Tela 8: Atividades do Evento
        mockMvc.perform(get("/organizador/eventos/" + eventoPublicado.getId() + "/atividades"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Atividades Cadastradas")));

        // Tela 9: Inscritos e Presença
        Atividade atividade = atividadeService.listarPorEventoPublico(eventoPublicado.getId()).getFirst();
        Inscricao inscricao = inscricaoService.inscrever(atividade.getId(), participante);

        mockMvc.perform(get("/organizador/atividades/" + atividade.getId() + "/inscritos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(participante.getNome())));

        // Marcar presença e encerrar evento para validar Telas 4 e 5
        inscricaoService.registrarPresencas(atividade.getId(), List.of(inscricao.getId()), organizador.getEmail());
        eventoService.encerrar(eventoPublicado.getId(), organizador.getEmail());

        // Tela 4: Minhas Inscrições (Participante)
        mockMvc.perform(get("/participante/inscricoes")
                        .with(user("aluno@eventif.edu.br").roles("PARTICIPANTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Emitir Certificado")));

        // Tela 5: Certificado Imprimível (Participante)
        mockMvc.perform(get("/participante/eventos/" + eventoPublicado.getId() + "/certificado")
                        .with(user("aluno@eventif.edu.br").roles("PARTICIPANTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Certificado de Participação")))
                .andExpect(content().string(containsString(participante.getNome())));

        // Tela 10: Admin (Categorias e Usuários)
        mockMvc.perform(get("/admin/categorias")
                        .with(user("admin@eventif.edu.br").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gestão de Categorias")));

        mockMvc.perform(get("/admin/usuarios")
                        .with(user("admin@eventif.edu.br").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gestão de Usuários e Perfis")));
    }

    @Test
    @DisplayName("AtividadeService: Deve impedir redução de vagas abaixo do número de inscritos atuais")
    void deveImpedirReducaoDeVagasAbaixoDeInscritos() {
        LocalDateTime inicio = LocalDateTime.now().plusDays(15).withHour(10).withMinute(0);
        Evento evento = eventoService.criar(Evento.builder()
                .titulo("Evento Vagas")
                .descricao("Teste de vagas")
                .local("Sala 02")
                .dataInicio(inicio)
                .dataFim(inicio.plusHours(6))
                .categoria(categoria)
                .build(), organizador);
        eventoService.publicar(evento.getId(), organizador.getEmail());

        Atividade atv = atividadeService.criar(evento.getId(), Atividade.builder()
                .titulo("Oficina Teste")
                .tipo(TipoAtividade.OFICINA)
                .ministrante("Prof. X")
                .inicio(inicio)
                .fim(inicio.plusHours(2))
                .cargaHoraria(2)
                .vagas(2)
                .build(), organizador.getEmail());

        inscricaoService.inscrever(atv.getId(), participante);
        Usuario aluno2 = usuarioService.cadastrarParticipante(Usuario.builder()
                .nome("Segundo Aluno")
                .email("segundo.aluno@eventif.edu.br")
                .senha("123456")
                .build());
        inscricaoService.inscrever(atv.getId(), aluno2);

        Atividade atualizada = Atividade.builder()
                .titulo("Oficina Teste")
                .tipo(TipoAtividade.OFICINA)
                .ministrante("Prof. X")
                .inicio(inicio)
                .fim(inicio.plusHours(2))
                .cargaHoraria(2)
                .vagas(1)
                .build();

        org.junit.jupiter.api.Assertions.assertThrows(
                br.edu.ifce.eventif.exception.RegraNegocioException.class,
                () -> atividadeService.atualizar(atv.getId(), atualizada, organizador.getEmail()));
    }

    @Test
    @DisplayName("Logout e troca de usuário: POST /logout limpa JSESSIONID e novo login sempre vai para /")
    void deveFazerLogoutLimpandoSessaoERedirecionarLoginParaRaiz() throws Exception {
        mockMvc.perform(post("/logout")
                        .with(user("admin@eventif.edu.br").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(cookie().maxAge("JSESSIONID", 0));

        // Mesmo que o usuário tenha tentado /admin/categorias antes, defaultSuccessUrl("/", true) garante redirect para /
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "aluno@eventif.edu.br")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }
}
