package com.cyzest.cyrello.controller;

import com.cyzest.cyrello.config.CookieAuthentications;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.session.MapSession;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;

@Slf4j
@Controller
@AllArgsConstructor
public class WebController {

    private final SessionRepository<MapSession> sessionRepository;

    @GetMapping("/")
    public String index(HttpServletRequest request) {
        return isAuthenticated(request) ? "boards" : "index";
    }

    @GetMapping("/boards/{boardId}")
    public String board(@PathVariable long boardId, HttpServletRequest request, Model model) {
        if (!isAuthenticated(request)) {
            return "redirect:/";
        }
        model.addAttribute("boardId", boardId);
        return "board";
    }

    @GetMapping("/tasks")
    public String tasks(HttpServletRequest request) {
        return isAuthenticated(request) ? "tasks" : "redirect:/";
    }

    private boolean isAuthenticated(HttpServletRequest request) {
        Cookie cookie = CookieAuthentications.getCookie(request);
        if (cookie != null) {
            Session session = sessionRepository.findById(cookie.getValue());
            return session != null;
        }
        return false;
    }

}
