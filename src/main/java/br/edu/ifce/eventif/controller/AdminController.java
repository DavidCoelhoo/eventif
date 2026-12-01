package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.entity.Categoria;
import br.edu.ifce.eventif.model.entity.Perfil;
import br.edu.ifce.eventif.model.entity.Usuario;
import br.edu.ifce.eventif.service.CategoriaService;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final CategoriaService categoriaService;
    private final UsuarioService usuarioService;

    @GetMapping("/categorias")
    public String listarCategorias(Model model) {
        model.addAttribute("categorias", categoriaService.listarTodas());
        if (!model.containsAttribute("categoria")) {
            model.addAttribute("categoria", new Categoria());
        }
        return "admin/categorias";
    }

    @PostMapping("/categorias")
    public String criarCategoria(
            @Valid @ModelAttribute("categoria") Categoria categoria,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            model.addAttribute("categorias", categoriaService.listarTodas());
            return "admin/categorias";
        }

        try {
            categoriaService.criar(categoria);
            redirectAttributes.addFlashAttribute("sucesso", "Categoria criada com sucesso!");
            return "redirect:/admin/categorias";
        } catch (RegraNegocioException ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("categorias", categoriaService.listarTodas());
            return "admin/categorias";
        }
    }

    @GetMapping("/categorias/{id}/editar")
    public String editarCategoria(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        try {
            model.addAttribute("categoria", categoriaService.buscarPorId(id));
            model.addAttribute("categorias", categoriaService.listarTodas());
            return "admin/categorias";
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/admin/categorias";
        }
    }

    @PostMapping("/categorias/{id}")
    public String atualizarCategoria(
            @PathVariable Long id,
            @Valid @ModelAttribute("categoria") Categoria categoria,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {

        categoria.setId(id);

        if (result.hasErrors()) {
            model.addAttribute("categorias", categoriaService.listarTodas());
            return "admin/categorias";
        }

        try {
            categoriaService.atualizar(id, categoria);
            redirectAttributes.addFlashAttribute("sucesso", "Categoria atualizada com sucesso!");
            return "redirect:/admin/categorias";
        } catch (RegraNegocioException ex) {
            model.addAttribute("erro", ex.getMessage());
            model.addAttribute("categorias", categoriaService.listarTodas());
            return "admin/categorias";
        }
    }

    @PostMapping("/categorias/{id}/excluir")
    public String excluirCategoria(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            categoriaService.excluir(id);
            redirectAttributes.addFlashAttribute("sucesso", "Categoria excluída com sucesso.");
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/admin/categorias";
    }

    @GetMapping("/usuarios")
    public String listarUsuarios(Model model) {
        model.addAttribute("usuarios", usuarioService.listarTodos());
        return "admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/alternar-organizador")
    public String alternarOrganizador(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Usuario usuario = usuarioService.alternarPerfilOrganizador(id);
            boolean agoraOrganizador = usuario.getPerfis().stream()
                    .anyMatch(p -> Perfil.ROLE_ORGANIZADOR.equals(p.getNome()));
            String mensagem = agoraOrganizador
                    ? "Perfil de Organizador concedido a " + usuario.getNome() + "."
                    : "Perfil de Organizador removido de " + usuario.getNome() + ".";
            redirectAttributes.addFlashAttribute("sucesso", mensagem);
        } catch (RegraNegocioException ex) {
            redirectAttributes.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/admin/usuarios";
    }
}
