package org.se.lab;

import java.util.LinkedHashMap;

import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class UserController
{
    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    private final HmacService hmacService;

    public UserController(HmacService hmacService)
    {
        this.hmacService = hmacService;
    }

    /*
     * The form is rendered by the server, so that the server can add the
     * HMAC over the hidden fields.
     */
    @GetMapping({"/", "/index.html"})
    public String showForm(Model model)
    {
        // Data which is passed via the client (hidden fields)
        String data = "28a76cd5ef9031c0";
        String role = "user";

        model.addAttribute("data", data);
        model.addAttribute("role", role);
        model.addAttribute("hmac", hmacService.calculate(hiddenFields(data, role)));
        return "index";
    }

    @PostMapping("/controller")
    public String addUser(@RequestParam(name="id") int id,
                          @RequestParam(name="username") String username,
                          @RequestParam(name="password") String password,
                          @RequestParam(name="data") String data,
                          @RequestParam(name="role") String role,
                          @RequestParam(name="hmac") String hmac,
                          Model model, HttpServletResponse response)
    {
        // Verify the integrity of the hidden fields BEFORE using them
        if(!hmacService.verify(hiddenFields(data, role), hmac))
        {
            logger.warn("Invalid HMAC: hidden fields have been manipulated!");
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return "invalid";
        }

        // TODO: Input Validation (id, username, password)

        model.addAttribute("id", id);
        model.addAttribute("username", username);
        model.addAttribute("password", password);
        model.addAttribute("data", data);
        model.addAttribute("role", role);

        return "display";
    }

    /*
     * The same fields in the same order must be used for calculating and
     * verifying the HMAC.
     */
    private static LinkedHashMap<String, String> hiddenFields(String data, String role)
    {
        LinkedHashMap<String, String> fields = new LinkedHashMap<>();
        fields.put("data", data);
        fields.put("role", role);
        return fields;
    }
}
