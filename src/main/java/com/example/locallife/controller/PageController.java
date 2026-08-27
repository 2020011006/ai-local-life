package com.example.locallife.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @GetMapping({"/admin", "/admin/"})
    String adminPage() {
        return "forward:/admin/index.html";
    }
}
