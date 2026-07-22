package portfolio.ticketplay.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String welcome() {
        return "redirect:/index.do";
    }

    @GetMapping("/index.do")
    public String index() {
        return "index";
    }


}

