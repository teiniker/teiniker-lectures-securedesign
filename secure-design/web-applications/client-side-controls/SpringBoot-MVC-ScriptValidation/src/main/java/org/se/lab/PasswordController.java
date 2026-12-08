package org.se.lab;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PasswordController
{
    @PostMapping("/password")
    public String setPassword(@RequestParam(name="password") String password,
                              Model model)
    {
        model.addAttribute("password", password);
        return "display";
    }
}
