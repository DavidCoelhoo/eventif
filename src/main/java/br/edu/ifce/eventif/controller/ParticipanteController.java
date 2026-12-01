package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.entity.Inscricao;
import br.edu.ifce.eventif.model.entity.Usuario;
import br.edu.ifce.eventif.service.DadosCertificado;
import br.edu.ifce.eventif.service.InscricaoService;
import br.edu.ifce.eventif.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/participante")
@RequiredArgsConstructor
public class ParticipanteController {

    private final InscricaoService inscricaoService;
    private final UsuarioService usuarioService;

    @PostMapping("/atividades/{id}/inscrever")
    public String inscrever(
            @PathVariable Long id,
            @RequestParam(required = false) Long eventoId,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        Usuario participante = usuarioService.buscarPorEmail(principal.getName());

        try {
            inscricaoService.inscrever(id, participante);
            redirectAttributes.addFlashAttribute("sucesso", "Inscrição realizada com sucesso!");
            return "redirect:/participante/inscricoes";
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            if (eventoId != null) {
                return "redirect:/eventos/" + eventoId;
            }
            return "redirect:/participante/inscricoes";
        }
    }

    @GetMapping("/inscricoes")
    public String minhasInscricoes(Principal principal, Model model) {
        Usuario participante = usuarioService.buscarPorEmail(principal.getName());
        List<Inscricao> inscricoes = inscricaoService.listarInscricoesDoParticipante(participante);

        model.addAttribute("inscricoes", inscricoes);
        model.addAttribute("agora", LocalDateTime.now());

        return "participante/minhas-inscricoes";
    }

    @PostMapping("/inscricoes/{id}/cancelar")
    public String cancelar(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        Usuario participante = usuarioService.buscarPorEmail(principal.getName());

        try {
            inscricaoService.cancelar(id, participante);
            redirectAttributes.addFlashAttribute("sucesso", "Inscrição cancelada com sucesso.");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }

        return "redirect:/participante/inscricoes";
    }

    @GetMapping("/eventos/{eventoId}/certificado")
    public String emitirCertificado(
            @PathVariable Long eventoId,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        Usuario participante = usuarioService.buscarPorEmail(principal.getName());

        try {
            DadosCertificado certificado = inscricaoService.gerarDadosCertificado(eventoId, participante);
            model.addAttribute("certificado", certificado);
            return "participante/certificado";
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/participante/inscricoes";
        }
    }
}
