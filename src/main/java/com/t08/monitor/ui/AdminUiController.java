package com.t08.monitor.ui;

import com.t08.monitor.contract.CollectMode;
import com.t08.monitor.contract.ServerDetail;
import com.t08.monitor.query.QueryController;
import com.t08.monitor.target.DuplicateUrlException;
import com.t08.monitor.target.ServerAdminController;
import com.t08.monitor.target.ServerValidationException;
import com.t08.monitor.target.StaleServerException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 운영자 화면(Thymeleaf, 5초 자동 새로고침). HTTP를 받는 유일한 @Controller 계층(계획서 3.2).
 * ServerAdminController(대상·설정)와 QueryController(조회)만 호출한다.
 */
@Controller
@RequestMapping("/")
public class AdminUiController {

    private final ServerAdminController admin;
    private final QueryController query;

    public AdminUiController(ServerAdminController admin, QueryController query) {
        this.admin = admin;
        this.query = query;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("items", query.listServers());
        return "servers/list";
    }

    @GetMapping("servers/{id}")
    public String detail(@PathVariable long id, Model model) {
        ServerDetail detail = query.getServerDetail(id);
        model.addAttribute("detail", detail);
        return "servers/detail";
    }

    @GetMapping("servers/new")
    public String newForm(Model model) {
        model.addAttribute("form", new ServerForm());
        model.addAttribute("collectModes", CollectMode.values());
        model.addAttribute("mode", "new");
        return "servers/form";
    }

    @PostMapping("servers")
    public String register(@ModelAttribute("form") ServerForm form, Model model) {
        try {
            var summary = admin.registerServer(form.getName(), form.getUrl(), form.toOptions());
            return "redirect:/servers/" + summary.id();
        } catch (ServerValidationException | DuplicateUrlException e) {
            return backToForm(model, "new", null, errorsOf(e));
        }
    }

    @GetMapping("servers/{id}/edit")
    public String editForm(@PathVariable long id, Model model) {
        var summary = query.getServerDetail(id).server();
        ServerForm form = new ServerForm();
        form.setName(summary.name());
        form.setUrl(summary.url());
        form.setPeriodMs(summary.periodMs());
        form.setCollectMode(summary.collectMode());
        model.addAttribute("form", form);
        model.addAttribute("collectModes", CollectMode.values());
        model.addAttribute("mode", "edit");
        model.addAttribute("serverId", id);
        return "servers/form";
    }

    @PostMapping("servers/{id}")
    public String update(@PathVariable long id, @ModelAttribute("form") ServerForm form, Model model) {
        try {
            admin.updateServer(id, form.toOptions());
            return "redirect:/servers/" + id;
        } catch (ServerValidationException | DuplicateUrlException | StaleServerException e) {
            return backToForm(model, "edit", id, errorsOf(e));
        }
    }

    @PostMapping("servers/{id}/delete")
    public String delete(@PathVariable long id) {
        admin.deleteServer(id);
        return "redirect:/";
    }

    private String backToForm(Model model, String mode, Long serverId, List<String> errors) {
        model.addAttribute("collectModes", CollectMode.values());
        model.addAttribute("mode", mode);
        model.addAttribute("errors", errors);
        if (serverId != null) model.addAttribute("serverId", serverId);
        return "servers/form";
    }

    private static List<String> errorsOf(RuntimeException e) {
        if (e instanceof ServerValidationException v) return v.errors();
        return List.of(e.getMessage());
    }
}
