package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.entity.Atividade;
import br.edu.ifce.eventif.model.entity.Evento;
import br.edu.ifce.eventif.model.entity.Usuario;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequiredArgsConstructor
public class PublicoController {

    private final EventoRepository eventoRepository;
    private final CategoriaRepository categoriaRepository;
    private final AtividadeRepository atividadeRepository;
    private final UsuarioService usuarioService;

    @GetMapping("/")
    public String listarEventos(
            @RequestParam(required = false) Long categoriaId,
            @PageableDefault(size = 6, sort = "dataInicio", direction = Sort.Direction.ASC) Pageable pageable,
            Model model) {

        Page<Evento> eventos = (categoriaId != null)
                ? eventoRepository.findByStatusAndCategoriaId(StatusEvento.PUBLICADO, categoriaId, pageable)
                : eventoRepository.findByStatus(StatusEvento.PUBLICADO, pageable);

        model.addAttribute("eventos", eventos);
        model.addAttribute("categorias", categoriaRepository.findAll(Sort.by(Sort.Direction.ASC, "nome")));
        model.addAttribute("categoriaId", categoriaId);

        return "index";
    }

    @GetMapping("/eventos/{id}")
    public String detalharEvento(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Evento> eventoOpt = eventoRepository.findById(id);

        if (eventoOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("erro", "Evento não encontrado.");
            return "redirect:/";
        }

        Evento evento = eventoOpt.get();
        List<Atividade> atividades = atividadeRepository.findByEventoIdOrderByInicioAsc(evento.getId());

        model.addAttribute("evento", evento);
        model.addAttribute("atividades", atividades);

        return "evento-detalhes";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/cadastro")
    public String exibirCadastro(Model model) {
        if (!model.containsAttribute("usuario")) {
            model.addAttribute("usuario", new Usuario());
        }
        return "cadastro";
    }

    @PostMapping("/cadastro")
    public String cadastrar(
            @Valid @ModelAttribute("usuario") Usuario usuario,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            return "cadastro";
        }

        try {
            usuarioService.cadastrarParticipante(usuario);
            redirectAttributes.addFlashAttribute("sucesso", "Cadastro realizado com sucesso! Faça login para acessar o EventIF.");
            return "redirect:/login";
        } catch (RegraNegocioException ex) {
            result.rejectValue("email", "email.duplicado", ex.getMessage());
            model.addAttribute("erro", ex.getMessage());
            return "cadastro";
        }
    }
}
