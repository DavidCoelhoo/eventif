package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.entity.Atividade;
import br.edu.ifce.eventif.model.entity.Evento;
import br.edu.ifce.eventif.model.entity.Usuario;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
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

@Controller
@RequiredArgsConstructor
public class PublicoController {

    private final EventoService eventoService;
    private final CategoriaService categoriaService;
    private final AtividadeService atividadeService;
    private final UsuarioService usuarioService;

    @GetMapping("/")
    public String listarEventos(
            @RequestParam(required = false) Long categoriaId,
            @PageableDefault(size = 6, sort = "dataInicio", direction = Sort.Direction.ASC) Pageable pageable,
            Model model) {

        Page<Evento> eventos = eventoService.listarPublicados(categoriaId, pageable);

        model.addAttribute("eventos", eventos);
        model.addAttribute("categorias", categoriaService.listarTodas());
        model.addAttribute("categoriaId", categoriaId);

        return "index";
    }

    @GetMapping("/eventos/{id}")
    public String detalharEvento(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        try {
            Evento evento = eventoService.buscarDetalhesPublico(id);
            List<Atividade> atividades = atividadeService.listarPorEventoPublico(evento.getId());

            model.addAttribute("evento", evento);
            model.addAttribute("atividades", atividades);

            return "evento-detalhes";
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/";
        }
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
