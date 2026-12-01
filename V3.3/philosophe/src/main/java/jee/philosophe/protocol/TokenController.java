package jee.philosophe.protocol;

import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/philosopher")
public class TokenController {

    private final TokenService tokenService;

    public TokenController(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @PostMapping("/request")
    public void receiveRequest(@RequestBody Request request) {
        tokenService.receiveRequest(request);
    }

    @PostMapping("/done")
    public void receiveDone(@RequestBody Request request) {
        tokenService.receiveDone(request);
    }

    @PostMapping("/token")
    public void receiveToken(@RequestBody Token token) {
        tokenService.receiveToken(token);
    }

    @GetMapping("/state")
    public Map<String, Object> getState() {
        return tokenService.getState();
    }
}
