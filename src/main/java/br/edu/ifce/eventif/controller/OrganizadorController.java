package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.entity.Atividade;
import br.edu.ifce.eventif.model.entity.Evento;
import br.edu.ifce.eventif.model.entity.Inscricao;
import br.edu.ifce.eventif.model.entity.Usuario;
import br.edu.ifce.eventif.model.enums.TipoAtividade;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;
import br.edu.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/organizador")
@RequiredArgsConstructor
public class OrganizadorController {

    private final EventoService eventoService;
    private final AtividadeService atividadeService;
    private final InscricaoService inscricaoService;
    private final UsuarioService usuarioService;
    private final CategoriaService categoriaService;

    @GetMapping("/eventos")
    public String meusEventos(Principal principal, Model model) {
        Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
        model.addAttribute("eventos", eventoService.listarPorOrganizador(organizador));
        return "organizador/meus-eventos";
    }

    @GetMapping("/eventos/novo")
    public String novoEvento(Model model) {
        model.addAttribute("evento", new Evento());
        carregarCategorias(model);
        return "organizador/evento-form";
    }

    @PostMapping("/eventos")
    public String criarEvento(
            @Valid @ModelAttribute("evento") Evento evento,
            BindingResult result,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            carregarCategorias(model);
            return "organizador/evento-form";
        }

        try {
            Usuario organizador = usuarioService.buscarPorEmail(principal.getName());
            eventoService.criar(evento, organizador);
            redirectAttributes.addFlashAttribute("sucesso", "Evento criado como rascunho com sucesso!");
            return "redirect:/organizador/eventos";
        } catch (RegraNegocioException ex) {
            model.addAttribute("erro", ex.getMessage());
            carregarCategorias(model);
            return "organizador/evento-form";
        }
    }

    @GetMapping("/eventos/{id}/editar")
    public String editarEvento(
            @PathVariable Long id,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Evento evento = eventoService.buscarPorIdParaOrganizador(id, principal.getName());
            model.addAttribute("evento", evento);
            carregarCategorias(model);
            return "organizador/evento-form";
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/organizador/eventos";
        }
    }

    @PostMapping("/eventos/{id}")
    public String atualizarEvento(
            @PathVariable Long id,
            @Valid @ModelAttribute("evento") Evento evento,
            BindingResult result,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        evento.setId(id);
        try {
            eventoService.buscarPorIdParaOrganizador(id, principal.getName());
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/organizador/eventos";
        }

        if (result.hasErrors()) {
            carregarCategorias(model);
            return "organizador/evento-form";
        }

        try {
            eventoService.atualizar(id, evento, principal.getName());
            redirectAttributes.addFlashAttribute("sucesso", "Evento atualizado com sucesso!");
            return "redirect:/organizador/eventos";
        } catch (RegraNegocioException ex) {
            model.addAttribute("erro", ex.getMessage());
            carregarCategorias(model);
            return "organizador/evento-form";
        }
    }

    @PostMapping("/eventos/{id}/excluir")
    public String excluirEvento(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            eventoService.excluir(id, principal.getName());
            redirectAttributes.addFlashAttribute("sucesso", "Evento excluído com sucesso.");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/eventos/{id}/publicar")
    public String publicarEvento(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            eventoService.publicar(id, principal.getName());
            redirectAttributes.addFlashAttribute("sucesso", "Evento publicado! Agora está visível para inscrições.");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/eventos/{id}/encerrar")
    public String encerrarEvento(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            eventoService.encerrar(id, principal.getName());
            redirectAttributes.addFlashAttribute("sucesso", "Evento encerrado. Participantes presentes já podem emitir certificados.");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/organizador/eventos";
    }

    @GetMapping("/eventos/{eventoId}/atividades")
    public String gerenciarAtividades(
            @PathVariable Long eventoId,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            carregarDadosAtividades(eventoId, principal.getName(), model);
            model.addAttribute("atividade", new Atividade());
            return "organizador/atividades";
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/organizador/eventos";
        }
    }

    @PostMapping("/eventos/{eventoId}/atividades")
    public String criarAtividade(
            @PathVariable Long eventoId,
            @Valid @ModelAttribute("atividade") Atividade atividade,
            BindingResult result,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            carregarDadosAtividades(eventoId, principal.getName(), model);
            return "organizador/atividades";
        }

        try {
            atividadeService.criar(eventoId, atividade, principal.getName());
            redirectAttributes.addFlashAttribute("sucesso", "Atividade cadastrada com sucesso!");
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        } catch (RegraNegocioException ex) {
            model.addAttribute("erro", ex.getMessage());
            carregarDadosAtividades(eventoId, principal.getName(), model);
            return "organizador/atividades";
        }
    }

    @GetMapping("/eventos/{eventoId}/atividades/{atividadeId}/editar")
    public String editarAtividade(
            @PathVariable Long eventoId,
            @PathVariable Long atividadeId,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Atividade atividade = atividadeService.buscarPorIdParaEventoEOrganizador(eventoId, atividadeId, principal.getName());
            carregarDadosAtividades(eventoId, principal.getName(), model);
            model.addAttribute("atividade", atividade);
            return "organizador/atividades";
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        }
    }

    @PostMapping("/eventos/{eventoId}/atividades/{atividadeId}")
    public String atualizarAtividade(
            @PathVariable Long eventoId,
            @PathVariable Long atividadeId,
            @Valid @ModelAttribute("atividade") Atividade atividade,
            BindingResult result,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        atividade.setId(atividadeId);
        try {
            atividadeService.buscarPorIdParaEventoEOrganizador(eventoId, atividadeId, principal.getName());
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        }

        if (result.hasErrors()) {
            carregarDadosAtividades(eventoId, principal.getName(), model);
            return "organizador/atividades";
        }

        try {
            atividadeService.atualizar(atividadeId, atividade, principal.getName());
            redirectAttributes.addFlashAttribute("sucesso", "Atividade atualizada com sucesso!");
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        } catch (RegraNegocioException ex) {
            model.addAttribute("erro", ex.getMessage());
            carregarDadosAtividades(eventoId, principal.getName(), model);
            return "organizador/atividades";
        }
    }

    @PostMapping("/atividades/{atividadeId}/excluir")
    public String excluirAtividade(
            @PathVariable Long atividadeId,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            Long eventoId = atividadeService.excluir(atividadeId, principal.getName());
            redirectAttributes.addFlashAttribute("sucesso", "Atividade excluída com sucesso.");
            return "redirect:/organizador/eventos/" + eventoId + "/atividades";
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/organizador/eventos";
        }
    }

    @GetMapping("/atividades/{atividadeId}/inscritos")
    public String listarInscritos(
            @PathVariable Long atividadeId,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Atividade atividade = atividadeService.buscarPorIdParaOrganizador(atividadeId, principal.getName());
            List<Inscricao> inscricoes = inscricaoService.listarInscritosDaAtividade(atividadeId, principal.getName());

            model.addAttribute("atividade", atividade);
            model.addAttribute("evento", atividade.getEvento());
            model.addAttribute("inscricoes", inscricoes);
            return "organizador/inscritos-presenca";
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/organizador/eventos";
        }
    }

    @PostMapping("/atividades/{atividadeId}/presencas")
    public String registrarPresencas(
            @PathVariable Long atividadeId,
            @RequestParam(name = "presentesIds", required = false) List<Long> presentesIds,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            inscricaoService.registrarPresencas(atividadeId, presentesIds, principal.getName());
            redirectAttributes.addFlashAttribute("sucesso", "Lista de presenças salva com sucesso!");
            return "redirect:/organizador/atividades/" + atividadeId + "/inscritos";
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/organizador/eventos";
        }
    }

    private void carregarCategorias(Model model) {
        model.addAttribute("categorias", categoriaService.listarTodas());
    }

    private void carregarDadosAtividades(Long eventoId, String emailOrganizador, Model model) {
        Evento evento = eventoService.buscarPorIdParaOrganizador(eventoId, emailOrganizador);
        model.addAttribute("evento", evento);
        model.addAttribute("atividades", atividadeService.listarPorEvento(eventoId, emailOrganizador));
        model.addAttribute("tipos", TipoAtividade.values());
    }
}
