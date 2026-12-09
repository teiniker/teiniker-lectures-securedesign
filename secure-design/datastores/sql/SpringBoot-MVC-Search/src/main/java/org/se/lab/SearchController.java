package org.se.lab;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class SearchController
{
    private final UserRepository userRepository;

    public SearchController(UserRepository userRepository)
    {
        this.userRepository = userRepository;
    }

    @GetMapping({"/", "/index.html"})
    public String showSearch()
    {
        return "search";
    }

    @PostMapping("/")
    public String search(@RequestParam(name="username") String username, Model model)
    {
        List<User> users = userRepository.findByUsername(username);

        model.addAttribute("username", username);
        model.addAttribute("users", users);
        model.addAttribute("searched", true);
        return "search";
    }
}
